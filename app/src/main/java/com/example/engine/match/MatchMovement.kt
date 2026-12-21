package com.example.engine.match

import com.example.engine.LiveMatchUiState
import com.example.engine.PitchPlayerNode
import com.example.engine.PlayerVisualPose
import com.example.model.Position
import kotlin.math.hypot

/** Pitch length is 100 world units, width is 64. Speeds below are world units per second. */
object MatchMovement {
    const val LOOK_TICKS = 72

    fun distance(x: Float, y: Float, tx: Float, ty: Float) = hypot(tx - x, (ty - y) * 0.64f)

    fun move(p: PitchPlayerNode, tx: Float, ty: Float, step: Float): PitchPlayerNode {
        val d = distance(p.x, p.y, tx, ty)
        val f = (step / d.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
        return p.copy(x = p.x + (tx - p.x) * f, y = p.y + (ty - p.y) * f,
            targetX = tx, targetY = ty, isMakingRun = d > 0.1f)
    }

    /** Close the ball with one defender, track the two runners and cover the inside lane. */
    fun shape(s: LiveMatchUiState, seconds: Float): List<PitchPlayerNode> {
        if ((s.activeDecision?.scenarioType ?: s.recentScenarioTypes.lastOrNull()) == "PENALTY_KICK") return s.players
        val dir = if (s.userIsHome) 1f else -1f
        val bx = s.ball.x
        val by = s.ball.y
        val runners = s.players.filter { it.isHome == s.userIsHome && !it.isUser && it.isMakingRun }
        val markers = s.players.filter {
            it.isHome != s.userIsHome && it.position != Position.GK && !it.isDivingOrSliding &&
                it.visualPose == PlayerVisualPose.NORMAL
        }.sortedBy { distance(it.x,it.y,bx,by) }
        val jobs = mutableMapOf<String, PitchPoint>()
        val available = markers.toMutableList()
        if (available.isNotEmpty() && s.activeDecision?.scenarioType !in listOf("FREE_KICK_CURVE", "CORNER_KICK")) {
            val press = available.removeAt(0)
            jobs[press.id] = PitchPoint((bx + dir*1.45f).coerceIn(2f,98f), by + (50f-by)*0.06f)
        }
        for (runner in runners) {
            val marker = available.minByOrNull { distance(it.x,it.y,runner.x,runner.y) } ?: break
            available.remove(marker)
            jobs[marker.id] = PitchPoint((runner.x+dir*1.6f).coerceIn(3f,97f), runner.y+(by-runner.y)*0.12f)
        }
        available.take(3).forEachIndexed { i, p ->
            jobs[p.id] = PitchPoint((bx+dir*(6f+i*2f)).coerceIn(7f,93f),
                (by*0.45f+27.5f+(i-1)*10f).coerceIn(8f,92f))
        }
        return s.players.map { p ->
            val job = jobs[p.id]
            when {
                p.isUser || p.isDivingOrSliding -> p
                job != null -> move(p, job.x, job.y, seconds * 5.3f)
                p in runners -> move(p,p.runTargetX,p.runTargetY,seconds*6.4f)
                else -> p
            }
        }
    }

    data class Challenge(val defender: PitchPlayerNode, val point: PitchPoint, val fraction: Float)

    /** Sample the actual flight in time order. A player must physically get to the ball after reacting. */
    fun challenge(path: List<PitchPoint>, opponents: List<PitchPlayerNode>, ticks: Int): Challenge? {
        if (path.size < 3) return null
        for (i in 1 until path.lastIndex) {
            val point = path[i]
            val fraction = i.toFloat() / path.lastIndex
            val seconds = ticks * 0.028f * fraction / (1.16f - 0.16f * fraction)
            val reach = 0.68f + (seconds - 0.18f).coerceAtLeast(0f) * 4.7f
            var nearest: PitchPlayerNode? = null
            var best = Float.MAX_VALUE
            for (opp in opponents) {
                if (opp.position == Position.GK || opp.visualPose == PlayerVisualPose.DEFENSIVE_WALL) continue
                val d = distance(opp.x,opp.y,point.x,point.y)
                val height = if (d < 0.65f) 1.8f else 0.92f
                if (point.z <= height * PITCH_Z_TO_METERS && d <= reach && d < best) {
                    nearest = opp
                    best = d
                }
            }
            if (nearest != null) return Challenge(nearest,point,fraction)
        }
        return null
    }
}
