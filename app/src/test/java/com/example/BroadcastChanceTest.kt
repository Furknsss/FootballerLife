package com.example

import com.example.engine.*
import com.example.engine.match.PitchPoint
import com.example.engine.match.MatchMovement
import com.example.engine.match.GestureActionKind
import com.example.engine.match.TrajectoryAnalyzer
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class BroadcastChanceTest {
    private val player = PlayerProfile("user", "Test", "Player", "2004", 22, "TR", "Ankara",
        "TR", "TEST", 9, Position.ST, emptyList(), PreferredFoot.RIGHT, 180, 75,
        PlayerAppearance(), PlayerAttributes(), 90)
    private fun club(id: String) = Club(id, id, id, "TR", "Ankara", "L", "Lig", 1,
        "#123456", "#654321", 1000, 3, 70, "Test", "Test", "Test", 10000,
        keySquadMembers = List(11) { SquadMemberInfo("$id$it", "$id$it", Position.ST, it + 1, 70, 22) })

    @Test
    fun highShotPreviewAndFlightReachTheSameCornerFromEitherSide() {
        for (home in listOf(true, false)) {
            val start = if (home) 79f else 21f
            val end = if (home) 99f else 1f
            val aim = PitchPoint(end, 44f, 44f)
            val shot = requireNotNull(TrajectoryAnalyzer.analyzeDrawnPath(
                listOf(PitchPoint(start, 50f), aim), start, 50f, 210, 640f,
                home, false, emptyList(), home))
            val corner = shot.pitchPoints.last()
            assertEquals(if (home) 100f else 0f, corner.x, 0.001f)
            assertEquals(aim.y, corner.y, 0.001f)
            assertEquals(aim.z, corner.z, 0.001f)
            assertTrue(shot.pitchPoints.drop(1).all { it.z > 0f })
        }
    }

    @Test
    fun passingLaneClosesWithTimeButFastBallBeatsTheMarker() {
        val path = (0..20).map { PitchPoint(60f+it,50f) }
        val marker = PitchPlayerNode("d",4,"Alp",Position.CB,false,false,70f,55f,70f,55f,70f,55f)
        assertNull(MatchMovement.challenge(path,listOf(marker),21))
        val pressure = requireNotNull(MatchMovement.challenge(path,listOf(marker),60))
        assertTrue(pressure.point.x in 66f..74f)
        assertNull(MatchMovement.challenge(path.map { it.copy(z=54f) },listOf(marker),60))
    }

    @Test
    fun unmarkedRunnerReturnsPassAndKeepsFormation() {
        val fixture = LeagueFixture("game", "L", 1, 1, "1", "20:00", "H", "H", "A", "A", "Test")
        val engine = MatchSimulationEngine(72)
        val initial = engine.createInitialMatchState(fixture,club("H"),club("A"),player,"H",StartingStatus.STARTER)
        val match = engine.skipToNextPlayableMoment(engine.startKickOff(initial),player)
        val runner = PitchPlayerNode("a",7,"Can",Position.WG,true,false,72f,36f,72f,36f,72f,36f,
            runTargetX = 77f,runTargetY = 36f,isMakingRun = true)
        val user = match.players.first { it.isUser }.copy(x=65f,y=50f,targetX=65f,targetY=50f)
        val setup = match.copy(players=listOf(user,runner),ball=PitchBallState(x=65f,y=50f),
            activeDecision=requireNotNull(match.activeDecision).copy(ballX=65f,ballY=50f,scenarioType="EDGE_OF_BOX_FINESSE"))
        val input = requireNotNull(TrajectoryAnalyzer.analyzeDrawnPath(
            listOf(PitchPoint(65f,50f),PitchPoint(77f,36f)),65f,50f,320,540f,true,false,setup.players,true))
        assertEquals(GestureActionKind.THROUGH_PASS,input.inferredKind)
        var s = engine.resolveGestureTrajectory(setup,input,player)
        var ticks = 0
        var received = false
        while (s.phase == MatchPhase.ACTION_RESOLUTION) {
            assertTrue(ticks++ < 200)
            val previous = s
            s = engine.stepAnimationFrame(s,player)
            if (previous.ball.secondStageTargetX != null && s.ball.secondStageTargetX == null) {
                received = true
                assertEquals(77f,s.ball.x,0.01f)
                assertEquals(s.ball.x,s.players.last().x,0.1f)
            }
            for ((start,end) in previous.players.zip(s.players)) {
                assertTrue(MatchMovement.distance(start.x,start.y,end.x,end.y) < 0.3f)
            }
        }
        assertTrue(received)
        assertEquals(MatchPhase.CRITICAL_DECISION,s.phase)
        assertEquals(2,s.activeDecision?.chainStep)
        assertEquals(0,s.homeShots)
    }

    @Test
    fun openPlayVariesAndDoesNotRepeatBackToBack() {
        val fixture = LeagueFixture("game","L",1,1,"1","20:00","H","H","A","A","Test")
        val starts = mutableMapOf<String,MutableSet<Float>>()
        val minutes = mutableSetOf<Int>()
        for (seed in 1L..36L) {
            val engine = MatchSimulationEngine(seed)
            val initial = engine.createInitialMatchState(fixture,club("H"),club("A"),player,"H",StartingStatus.STARTER)
            val first = engine.skipToNextPlayableMoment(engine.startKickOff(initial),player)
            minutes += first.minute
            val type = requireNotNull(first.activeDecision).scenarioType
            starts.getOrPut(type) { mutableSetOf() } += first.ball.x
            val second = engine.skipToNextPlayableMoment(first.copy(phase=MatchPhase.LIVE_PLAY,activeDecision=null),player)
            assertTrue(second.minute - first.minute >= 6)
            assertNotEquals(type,second.activeDecision?.scenarioType)
            if (type == "WING_CROSS_OR_CUT_IN") {
                var moving = first
                repeat(20) { moving = engine.stepAnimationFrame(moving,player) }
                assertTrue(first.players.zip(moving.players).any { (a,b) -> !a.isHome && a.x != b.x })
                assertTrue(first.players.zip(moving.players).any { (a,b) -> a.isHome && a.x != b.x })
            }
        }
        assertTrue(minutes.size >= 5)
        assertTrue(starts.values.count { it.size > 1 } >= 3)
    }

    @Test
    fun shotContactAndReboundFollowTheDrawnTarget() {
        val fixture = LeagueFixture("game", "L", 1, 1, "1", "20:00", "H", "H", "A", "A", "Test")
        val engine = MatchSimulationEngine(42)
        val initial = engine.createInitialMatchState(fixture, club("H"), club("A"), player, "H", StartingStatus.STARTER)
        val match = engine.skipToNextPlayableMoment(engine.startKickOff(initial), player)
        val spot = PitchPoint(86f,50f)
        val decision = requireNotNull(match.activeDecision).copy(
            scenarioType = "ONE_ON_ONE", ballX = spot.x, ballY = spot.y)
        val setup = match.copy(activeDecision = decision, ball = PitchBallState(x = spot.x,y = spot.y),
            players = match.players.filter { it.isUser || (!it.isHome && it.position == Position.GK) }
                .map { if (it.isUser) it.copy(x = spot.x,y = spot.y) else it.copy(x = 98f,y = 50f,targetX = 98f,targetY = 50f) })
        fun play(y: Float, z: Float, expected: String) {
            val input = requireNotNull(TrajectoryAnalyzer.analyzeDrawnPath(
                listOf(spot, PitchPoint(99f,y,z)),spot.x,spot.y,165,730f,true,false,setup.players,true))
            var state = engine.resolveGestureTrajectory(setup, input, player)
            assertEquals(expected,state.resolutionOutcomeType)
            assertTrue(state.approachTicks > 0)
            val start = state.ball
            while (state.approachTicks > 0) {
                state = engine.stepAnimationFrame(state,player)
                assertEquals(start,state.ball)
            }
            var rebound = false
            var ticks = 0
            while (state.phase == MatchPhase.ACTION_RESOLUTION) {
                assertTrue(ticks++ < 100)
                state = engine.stepAnimationFrame(state,player)
                if (state.ball.reboundHeight > 0f) rebound = true
                assertTrue(state.ball.z >= 0f)
            }
            assertEquals(expected == "HIT_POST" || expected == "SAVED_BY_GK",rebound)
            assertEquals(if (expected == "GOAL_USER") 1 else 0,state.homeScore - setup.homeScore)
        }
        play(50f,20f,"SAVED_BY_GK")
        play(43.4f,42f,"GOAL_USER")
        play(42.5f,22f,"HIT_POST")
        play(44f,75f,"SHOT_WIDE")
    }

    @Test
    fun highlightsResolveOnceAndSkippingPreservesResult() {
        val fixture = LeagueFixture("game", "L", 1, 1, "1", "20:00", "H", "H", "A", "A", "Test")
        val seen = mutableSetOf<Pair<Boolean, ShotResult>>()
        for (seed in 1L..50L) {
            val engine = MatchSimulationEngine(seed)
            val initial = engine.createInitialMatchState(fixture, club("H"), club("A"), player, "H", StartingStatus.OUT_OF_SQUAD)
            var state = engine.startKickOff(initial)
            while (state.phase == MatchPhase.LIVE_PLAY) {
                state = engine.advanceMatchMinute(state, player)
                val chance = state.broadcastChance ?: continue
                seen += chance.home to chance.result
                val before = state
                val stages = mutableSetOf<String>()
                while (state.broadcastChance != null) {
                    val current = requireNotNull(state.broadcastChance)
                    assertTrue(current.tick < 100)
                    stages += current.stage
                    if (current.stage == "ŞUT") assertEquals(before.commentaryFeed, state.commentaryFeed)
                    state = engine.stepAnimationFrame(state, player)
                    assertEquals(before.minute, state.minute)
                }
                assertTrue("ŞUT" in stages && stages.any { it in setOf("ARA PASI","ORTA","GERİ PAS") })
                assertEquals(before.commentaryFeed.size + 1, state.commentaryFeed.size)
                val goals = if (chance.result == ShotResult.GOAL) 1 else 0
                assertEquals(before.homeScore + before.awayScore + goals, state.homeScore + state.awayScore)
                assertEquals(engine.advanceMatchMinute(state, player), engine.advanceMatchMinute(before, player))
            }
        }
        assertEquals(6, seen.size)
    }
}
