package com.example.engine

import com.example.engine.match.PitchPoint
import com.example.engine.match.TrajectoryAnalyzer
import com.example.model.MatchEventRecord
import com.example.model.Position

enum class ShotResult { GOAL, SAVE, WIDE }

/** The minute simulation chooses the result once. Playback and skip share the same clock. */
data class BroadcastChance(
    val home: Boolean,
    val passerId: String,
    val shooter: PitchPlayerNode,
    val result: ShotResult,
    val lane: Float,
    val aim: Float,
    val strikeDepth: Float,
    val buildDepth: Float,
    val passLane: Float,
    val markerId: String?,
    val tick: Int = 0
) {
    val stage: String get() = when {
        tick < PASS -> "ATAK"
        tick < STRIKE -> when {
            kotlin.math.abs(passLane) > 23f -> "ORTA"
            buildDepth > strikeDepth -> "GERİ PAS"
            else -> "ARA PASI"
        }
        tick < CONTACT -> "ŞUT"
        result == ShotResult.GOAL -> "GOL"
        result == ShotResult.SAVE -> "KURTARIŞ"
        else -> "AUT"
    }

    fun frame(state: LiveMatchUiState): LiveMatchUiState {
        val team = if (home) state.homeClub else state.awayClub
        fun x(progress: Float) = if (home) progress else 100f - progress
        val side = if (aim < 50f) -1f else 1f
        val from = PitchPoint(x(buildDepth), 50f + passLane)
        val strike = PitchPoint(x(strikeDepth), 50f + lane)
        val contact = PitchPoint(x(if (result == ShotResult.SAVE) 96f else 100f), aim)
        val t = tick
        val run = (t.toFloat() / STRIKE).coerceAtMost(1f)
        val dive = ((t - STRIKE - 4) / (CONTACT - STRIKE - 4f)).coerceIn(0f, 1f)
        val nodes = state.players.map { p ->
            val point = when {
                p.id == passerId -> from
                p.id == shooter.id -> PitchPoint(x(strikeDepth - 9f * (1f-run)), strike.y + lane * (1f - run))
                p.id == markerId -> PitchPoint(x(strikeDepth + 2f - 6f * (1f-run)),strike.y - side*(3f+8f*(1f-run)))
                p.position == Position.GK && p.isHome != home -> {
                    val reach = if (result == ShotResult.SAVE) aim - 50f else (aim - 50f) * 0.56f
                    PitchPoint(x(96f), 50f + reach * dive)
                }
                else -> PitchPoint(p.x + (p.targetX - p.x) * 0.12f, p.y + (p.targetY - p.y) * 0.12f)
            }
            val diving = p.position == Position.GK && p.isHome != home && dive > 0f
            p.copy(x = point.x, y = point.y, isDivingOrSliding = diving,
                hasBall = (p.id == passerId && t < PASS) || (p.id == shooter.id && t == STRIKE),
                diveDirectionY = if (diving) side else 0f,
                roleTag = if (p.id == shooter.id && t < CONTACT) "ŞUT" else "")
        }
        val (a, b, progress) = when {
            t < STRIKE -> Triple(from, strike, ((t - PASS) / (STRIKE - PASS).toFloat()).coerceAtLeast(0f))
            t > CONTACT && result == ShotResult.SAVE ->
                Triple(contact, PitchPoint(x(100f), 50f + side * 24f), ((t - CONTACT) / 9f).coerceAtMost(1f))
            else -> Triple(strike, contact, ((t - STRIKE) / (CONTACT - STRIKE).toFloat()).coerceAtMost(1f))
        }
        val (bx, by) = TrajectoryAnalyzer.evaluateBezier(progress, a.x, a.y,
            (a.x + b.x) / 2f, (a.y + b.y) / 2f - side * 4f, b.x, b.y)
        val z = 4f * progress * (1f - progress) * when {
            t >= STRIKE -> 21f
            kotlin.math.abs(passLane) > 23f -> 54f
            else -> 3f
        }
        val trace = if (t == 0 || t == STRIKE) emptyList() else state.ball.trailPoints
        val done = t >= END
        val goal = result == ShotResult.GOAL
        val ball = if (done && goal) PitchBallState() else PitchBallState(
            x = bx, y = by, z = z, targetX = bx, targetY = by,
            isShotInFlight = progress > 0f && progress < 1f,
            trailPoints = if (done) emptyList() else (trace + PitchPoint(bx, by, z)).takeLast(9)
        )
        val next = state.copy(
            broadcastChance = if (done) null else this,
            players = if (done) nodes.map { it.copy(isDivingOrSliding = false, hasBall = false) } else nodes,
            ball = ball,
            latestBannerText = when {
                t < STRIKE -> "${state.minute}' — ${team.shortName} savunmanın arkasına sarkıyor…"
                t < CONTACT -> "${state.minute}' — ${shooter.name} vuruyor!"
                else -> state.latestBannerText
            }
        )
        if (t != CONTACT) return next
        val homeScore = state.homeScore + if (home && goal) 1 else 0
        val awayScore = state.awayScore + if (!home && goal) 1 else 0
        val message = "${state.minute}' — ${shooter.name} (${team.shortName}) " + when (result) {
            ShotResult.GOAL -> "ağları havalandırdı! $homeScore-$awayScore"
            ShotResult.SAVE -> "sert vurdu, kaleci kornere çeldi!"
            ShotResult.WIDE -> "direğin yanından auta vurdu."
        }
        val event = MatchEventRecord(minute = state.minute, type = stage, teamId = team.id,
            playerName = shooter.name, description = message, involvesUser = false)
        return next.copy(homeScore = homeScore, awayScore = awayScore,
            homeShotsOnTarget = state.homeShotsOnTarget + if (home && result != ShotResult.WIDE) 1 else 0,
            awayShotsOnTarget = state.awayShotsOnTarget + if (!home && result != ShotResult.WIDE) 1 else 0,
            homeCorners = state.homeCorners + if (home && result == ShotResult.SAVE) 1 else 0,
            awayCorners = state.awayCorners + if (!home && result == ShotResult.SAVE) 1 else 0,
            commentaryFeed = listOf(event) + state.commentaryFeed, latestBannerText = message)
    }

    companion object {
        private const val PASS = 9
        private const val STRIKE = 29
        private const val CONTACT = 45
        private const val END = 68
    }
}
