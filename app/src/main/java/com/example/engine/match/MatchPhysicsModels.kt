package com.example.engine.match

import com.example.engine.PitchPlayerNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Ortak kale ağzı sınırları - motor, çizim ve jest sınıflandırıcısı aynı değeri kullanır. */
const val GOAL_MOUTH_MIN_Y = 42.5f
const val GOAL_MOUTH_MAX_Y = 57.5f

/** Topun sahadaki 0..60 Yükseklik birimi ile gerçek metre karşılığı (2.44m üst direk). */
const val PITCH_Z_TO_METERS = 24f

/**
 * Rüzgâr sapmasını TEK noktadan hesaplar.
 * Hem parmak çizimi önizlemesi hem de gerçek uçuş bu fonksiyonu kullandığı için
 * "çizdiğin ile giden" artık birebir aynıdır.
 */
object WindModel {
    data class AdjustedTrajectory(
        val controlX: Float,
        val controlY: Float,
        val endX: Float,
        val endY: Float
    )

    fun applyWindDrift(
        controlX: Float,
        controlY: Float,
        endX: Float,
        endY: Float,
        windSpeedKmh: Int,
        windDirectionDeg: Float,
        loftHeight: Float,
        isShot: Boolean,
        goalX: Float
    ): AdjustedTrajectory {
        if (windSpeedKmh <= 0) {
            return AdjustedTrajectory(controlX, controlY, endX, endY)
        }
        val windRad = windDirectionDeg * (PI / 180.0)
        val windStrength = (windSpeedKmh / 14f) * (0.30f + loftHeight * 0.90f)
        val driftX = (cos(windRad).toFloat() * windStrength * 2.4f)
        val driftY = (sin(windRad).toFloat() * windStrength * 4.2f)

        val adjustedControlX = (controlX + driftX * 0.55f).coerceIn(1f, 99f)
        val adjustedControlY = (controlY + driftY * 0.55f).coerceIn(2f, 98f)
        val adjustedEndY = (endY + driftY).coerceIn(10f, 90f)

        // Şutlarda uç nokta kale çizgisine sabitlenir; rüzgâr sadece yatay yerleşimi kaydırır.
        val adjustedEndX: Float
        val finalEndY: Float
        if (isShot) {
            adjustedEndX = goalX
            finalEndY = adjustedEndY.coerceIn(18f, 82f)
        } else {
            adjustedEndX = (endX + driftX).coerceIn(2f, 98f)
            finalEndY = adjustedEndY
        }
        return AdjustedTrajectory(adjustedControlX, adjustedControlY, adjustedEndX, finalEndY)
    }
}

/**
 * 3D pitch coordinate where:
 * - [x] is 0..100 along pitch length (Home attacks 0 -> 100, Away attacks 100 -> 0)
 * - [y] is 0..100 across pitch width (0 = top touchline, 50 = center, 100 = bottom touchline)
 * - [z] is 0..100 ball loft height above the turf
 */
data class PitchPoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f
)

enum class GestureActionKind(
    val labelTr: String,
    val badgeColorHex: String,
    val legacyActionType: String
) {
    CURVED_FINESSE_SHOT("FALSOLU PLASE ŞUT", "#28F092", "FINESSE_SHOT"),
    DRIVEN_POWER_SHOT("SERT FÜZE ŞUT", "#FFBE3D", "POWER_SHOT"),
    CHIP_SHOT("AŞIRTMA VURUŞ", "#58C4FF", "FINESSE_SHOT"),
    THROUGH_PASS("ARA PAS", "#28F092", "THROUGH_PASS"),
    CROSS_PASS("CEZA SAHASINA ORTA", "#58C4FF", "CROSS"),
    SHORT_PASS("PAS & VER-KAÇ", "#20C773", "THROUGH_PASS"),
    DRIBBLE_RUN("ÇALIM & TOP SÜRME", "#E879F9", "DRIBBLE_KEEPER"),
    SLIDE_TACKLE("KAYARAK MÜDAHALE", "#FF6B6B", "TACKLE")
}

/**
 * Encapsulates a finger-drawn trajectory on the 2D/2.5D pitch in the style of
 * New Star Soccer (NSS) and Soccer Superstar.
 */
data class GestureTrajectoryInput(
    val pitchPoints: List<PitchPoint>,
    val startX: Float,
    val startY: Float,
    val controlX: Float,
    val controlY: Float,
    val endX: Float,
    val endY: Float,
    val curveSpinDegrees: Float, // -45..+45 (Magnus effect lateral spin)
    val powerPct: Int, // 15..100
    val loftHeight: Float, // 0f..1f peak height factor
    val swipeVelocityPxPerSec: Float,
    val inferredKind: GestureActionKind,
    val targetTeammateId: String? = null,
    val targetTeammateName: String? = null,
    val blockedByDefenderWarning: Boolean = false,
    val targetCorner: String? = null, // "TOP_LEFT", "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT"
    val isAcrobaticAttempt: Boolean = false,
    val flightPeak: Float = (loftHeight * 52f).coerceIn(2f, 52f)
)

object TrajectoryAnalyzer {
    // Constant deceleration from air drag. Progress in time is separate from distance along the curve.
    fun distanceFraction(t: Float): Float = t + 0.16f * t * (1f - t)

    fun flightTicks(distance: Float, power: Int, kind: GestureActionKind? = null): Int {
        val metresPerSecond = when (kind) {
            GestureActionKind.SHORT_PASS -> 7f + power * 0.095f
            GestureActionKind.THROUGH_PASS, GestureActionKind.CROSS_PASS -> 9f + power * 0.12f
            GestureActionKind.DRIBBLE_RUN -> 6f + power*0.018f
            else -> 12f + power * 0.19f
        }
        val maxTicks = when (kind) {
            GestureActionKind.SHORT_PASS, GestureActionKind.THROUGH_PASS,
            GestureActionKind.CROSS_PASS, GestureActionKind.DRIBBLE_RUN -> 100
            else -> 58
        }
        return (distance / (metresPerSecond * 0.028f)).roundToInt().coerceIn(14, maxTicks)
    }

    /** Fraction of a monotone shot at which it crosses a defender's plane. */
    fun crossing(start: Float, control: Float, end: Float, plane: Float): Float {
        var low = 0f
        var high = 1f
        repeat(14) {
            val t = (low + high) * 0.5f
            val x = (1f-t)*(1f-t)*start + 2f*t*(1f-t)*control + t*t*end
            if ((x < plane) == (start < end)) low = t else high = t
        }
        return (low + high) * 0.5f
    }


    /**
     * Evaluates a quadratic Bezier point B(t) = (1-t)^2 * P0 + 2(1-t)t * P1 + t^2 * P2
     */
    fun evaluateBezier(
        t: Float,
        startX: Float,
        startY: Float,
        controlX: Float,
        controlY: Float,
        endX: Float,
        endY: Float
    ): Pair<Float, Float> {
        val u = (1f - t).coerceIn(0f, 1f)
        val tt = t.coerceIn(0f, 1f)
        val bx = u * u * startX + 2f * u * tt * controlX + tt * tt * endX
        val by = u * u * startY + 2f * u * tt * controlY + tt * tt * endY
        return bx to by
    }

    /**
     * Evaluates 3D ball height Z (0..65) along the flight progress [t] in 0..1.
     * Includes a secondary low bounce after landing for ground/driven trajectories.
     */
    fun flightHeight(t: Float, peak: Float, endHeight: Float): Float {
        if (endHeight <= 0f) return evaluateBallHeightZ(t, peak)
        val u = t.coerceIn(0f, 1f)
        return u * endHeight + 4f * u * (1f - u) * (peak - endHeight * 0.5f).coerceAtLeast(3f)
    }

    fun evaluateBallHeightZ(
        t: Float,
        peakHeightZ: Float
    ): Float {
        val clamped = t.coerceIn(0f, 1f)
        if (peakHeightZ <= 1f) return 0f
        return if (clamped <= 0.88f) {
            val norm = clamped / 0.88f
            val parabola = 4f * norm * (1f - norm)
            (peakHeightZ * parabola).coerceAtLeast(0f)
        } else {
            val bounceNorm = (clamped - 0.88f) / 0.12f
            val bounceParabola = 4f * bounceNorm * (1f - bounceNorm)
            (peakHeightZ * 0.22f * bounceParabola).coerceAtLeast(0f)
        }
    }

    /**
     * Analyzes raw pitch points drawn by the user's finger and constructs a complete
     * [GestureTrajectoryInput] with curve spin, power, loft, target detection, and action classification.
     */
    fun analyzeDrawnPath(
        rawPoints: List<PitchPoint>,
        ballX: Float,
        ballY: Float,
        swipeDurationMs: Long,
        screenArcLengthPx: Float,
        attackingRight: Boolean,
        isDefensiveMoment: Boolean,
        players: List<PitchPlayerNode>,
        userIsHome: Boolean,
        windSpeedKmh: Int = 0,
        windDirectionDeg: Float = 0f
    ): GestureTrajectoryInput? {
        if (rawPoints.size < 2) return null

        // Anchor trajectory start at the ball position so the ball always launches cleanly from the player's feet
        val startX = ballX
        val startY = ballY
        val lastPt = rawPoints.last()
        val endX = lastPt.x.coerceIn(1f, 99f)
        val endY = lastPt.y.coerceIn(2f, 98f)

        val chordDx = endX - startX
        val chordDy = endY - startY
        val chordLen = hypot(chordDx, chordDy)
        if (chordLen < 3.2f) return null

        // Measure maximum signed perpendicular distance from the drawn points to the straight chord
        val ux = chordDx / chordLen
        val uy = chordDy / chordLen
        // Normal vector (-uy, ux)
        val nx = -uy
        val ny = ux

        var weightedBend = 0f
        var samples = 0f

        for (i in 1 until rawPoints.size - 1) {
            val pt = rawPoints[i]
            val vx = pt.x - startX
            val vy = pt.y - startY
            val projAlong = vx * ux + vy * uy
            if (projAlong in (chordLen * 0.10f)..(chordLen * 0.90f)) {
                val signedPerp = vx * nx + vy * ny
                val fraction = projAlong / chordLen
                val weight = 4f * fraction * (1f - fraction)
                weightedBend += signedPerp * weight
                samples += weight * weight
            }
        }

        // Fit the whole swipe rather than letting a single noisy touch decide spin.
        val maxSignedDeviation = weightedBend / samples.coerceAtLeast(0.75f)
        val midX = (startX + endX) * 0.5f
        val midY = (startY + endY) * 0.5f
        val limit = (chordLen * 0.36f).coerceAtMost(13f)
        val clampedDev = maxSignedDeviation.coerceIn(-limit, limit)
        val controlX = (midX + nx * clampedDev * 1.85f).coerceIn(0f, 100f)
        val controlY = (midY + ny * clampedDev * 1.85f).coerceIn(0f, 100f)

        // Convert lateral deviation ratio into spin degrees (-45..+45)
        val spinRatio = (clampedDev / chordLen.coerceAtLeast(10f)).coerceIn(-0.65f, 0.65f)
        val curveSpinDegrees = (spinRatio * 68f).coerceIn(-45f, 45f)

        // Calculate swipe velocity and power (15..100)
        val safeDurationSec = (swipeDurationMs.coerceIn(45L, 1400L)) / 1000f
        val velocityPxPerSec = (screenArcLengthPx / safeDurationSec).coerceIn(120f, 4200f)
        val distanceFactor = (16f + chordLen * 0.95f).coerceIn(18f, 48f)
        val speedFactor = (velocityPxPerSec * 0.027f).coerceIn(5f, 55f)
        val powerPct = (distanceFactor + speedFactor).roundToInt().coerceIn(18, 100)

        // Determine if aiming toward the opponent goalmouth
        val goalX = if (attackingRight) 100f else 0f
        val movingTowardGoal = if (attackingRight) endX > startX + 4f else endX < startX - 4f
        val distToGoalFromEnd = hypot(goalX - endX, 50f - endY)

        // Project whether the gesture ends near or crosses the goal line within goal Y range (24..76)
        val aimsAtGoalMouth = movingTowardGoal &&
            ((attackingRight && endX >= 85f) || (!attackingRight && endX <= 15f)) &&
            endY in 24f..76f

        // Check if aiming near a teammate (or slightly ahead of a teammate's run target)
        val teammates = players.filter { it.isHome == userIsHome && !it.isUser && it.position != com.example.model.Position.GK }
        var bestTeammate: PitchPlayerNode? = null
        var bestTeammateDist = Float.MAX_VALUE
        for (tm in teammates) {
            val dCurrent = MatchMovement.distance(tm.x,tm.y,endX,endY)
            val dRun = if (tm.isMakingRun) MatchMovement.distance(tm.runTargetX,tm.runTargetY,endX,endY) else dCurrent
            val minD = minOf(dCurrent, dRun + 0.8f)
            if (minD < bestTeammateDist) {
                bestTeammateDist = minD
                bestTeammate = tm
            }
        }

        val inferredKind: GestureActionKind
        var matchedTeammate: PitchPlayerNode? = null

        if (isDefensiveMoment) {
            inferredKind = GestureActionKind.SLIDE_TACKLE
        } else if (aimsAtGoalMouth && (bestTeammateDist > 4.5f || endX >= 98f || endX <= 2f || lastPt.z > 0f)) {
            inferredKind = when {
                abs(curveSpinDegrees) >= 11f -> GestureActionKind.CURVED_FINESSE_SHOT
                powerPct <= 54 && hypot(goalX - startX, 50f - startY) < 28f -> GestureActionKind.CHIP_SHOT
                else -> GestureActionKind.DRIVEN_POWER_SHOT
            }
        } else if (bestTeammate != null && bestTeammateDist <= 5.5f) {
            matchedTeammate = bestTeammate
            val isWideCross = (startY < 26f || startY > 74f) &&
                endY in 30f..70f &&
                ((attackingRight && endX >= 72f) || (!attackingRight && endX <= 28f))
            val isThroughBall = (attackingRight && endX > bestTeammate.x + 3.5f) ||
                (!attackingRight && endX < bestTeammate.x - 3.5f)
            inferredKind = when {
                isWideCross -> GestureActionKind.CROSS_PASS
                isThroughBall -> GestureActionKind.THROUGH_PASS
                else -> GestureActionKind.SHORT_PASS
            }
        } else if (chordLen <= 21f && !aimsAtGoalMouth) {
            inferredKind = GestureActionKind.DRIBBLE_RUN
        } else if (movingTowardGoal && distToGoalFromEnd <= 24f) {
            inferredKind = if (abs(curveSpinDegrees) >= 11f) {
                GestureActionKind.CURVED_FINESSE_SHOT
            } else {
                GestureActionKind.DRIVEN_POWER_SHOT
            }
        } else {
            // Open space pass / through ball
            if (bestTeammate != null && bestTeammateDist <= 22f) {
                matchedTeammate = bestTeammate
            }
            inferredKind = if (startY < 25f || startY > 75f) {
                GestureActionKind.CROSS_PASS
            } else {
                GestureActionKind.THROUGH_PASS
            }
        }

        // For shots, project the final Bezier path all the way to the goal line (goalX)
        // so preview, defender/wall intersection checks, and actual ball flight use the exact same curve.
        val isShot = inferredKind in listOf(
            GestureActionKind.CURVED_FINESSE_SHOT,
            GestureActionKind.DRIVEN_POWER_SHOT,
            GestureActionKind.CHIP_SHOT
        )
        var finalEndX: Float
        var finalEndY: Float
        var finalControlX: Float
        var finalControlY: Float
        if (isShot) {
            val targetGoalLineX = goalX
            val dx = endX - startX
            val needsExtension = if (attackingRight) endX < targetGoalLineX else endX > targetGoalLineX
            if (needsExtension && abs(dx) > 2f && endX in 1.01f..98.99f) {
                val scale = ((targetGoalLineX - startX) / dx).coerceIn(1.0f, 1.55f)
                finalEndX = targetGoalLineX
                finalEndY = (startY + (endY - startY) * scale).coerceIn(18f, 82f)
                finalControlX = (startX + (controlX - startX) * scale).coerceIn(0f, 100f)
                finalControlY = (startY + (controlY - startY) * scale).coerceIn(2f, 98f)
            } else {
                finalEndX = targetGoalLineX
                finalEndY = endY.coerceIn(18f, 82f)
                finalControlX = controlX
                finalControlY = controlY
            }
        } else {
            finalEndX = endX
            finalEndY = endY
            finalControlX = controlX
            finalControlY = controlY
        }

        val loftHeight = when (inferredKind) {
            GestureActionKind.CHIP_SHOT -> 0.85f
            GestureActionKind.CROSS_PASS -> 0.78f
            GestureActionKind.CURVED_FINESSE_SHOT -> (0.42f + (powerPct / 220f)).coerceIn(0.40f, 0.78f)
            GestureActionKind.DRIVEN_POWER_SHOT -> (0.30f + (powerPct / 200f)).coerceIn(0.28f, 0.72f)
            GestureActionKind.THROUGH_PASS -> if (chordLen > 28f) 0.45f else 0.07f
            GestureActionKind.SHORT_PASS -> 0.015f
            GestureActionKind.DRIBBLE_RUN, GestureActionKind.SLIDE_TACKLE -> 0.03f
        }

        // Rüzgâr sapması önizlemeye de uygulanır -> ekranda görünen eğri ile gerçek uçuş aynı olur.
        if (windSpeedKmh > 0 && inferredKind !in listOf(
                GestureActionKind.DRIBBLE_RUN,
                GestureActionKind.SLIDE_TACKLE
            )
        ) {
            val windAdjusted = WindModel.applyWindDrift(
                controlX = finalControlX,
                controlY = finalControlY,
                endX = finalEndX,
                endY = finalEndY,
                windSpeedKmh = windSpeedKmh,
                windDirectionDeg = windDirectionDeg,
                loftHeight = loftHeight,
                isShot = isShot,
                goalX = goalX
            )
            finalControlX = windAdjusted.controlX
            finalControlY = windAdjusted.controlY
            finalEndX = windAdjusted.endX
            finalEndY = windAdjusted.endY
        }

        // Check if any opponent outfield defender is standing directly on the low trajectory path
        val endHeight = if (isShot) lastPt.z.coerceIn(0f, 4.8f * PITCH_Z_TO_METERS) else 0f
        val peakZ = if (isShot) {
            val seconds = flightTicks(hypot(finalEndX - startX, (finalEndY - startY) * 0.64f), powerPct) * 0.028f
            val drop = 1.22625f * seconds * seconds * PITCH_Z_TO_METERS
            (endHeight * 0.5f + drop * if (inferredKind == GestureActionKind.CHIP_SHOT) 1.45f else 1f).coerceIn(3f, 88f)
        } else if (inferredKind == GestureActionKind.SHORT_PASS || inferredKind == GestureActionKind.DRIBBLE_RUN) 0f
        else (loftHeight * 52f).coerceIn(2f, 52f)
        val opponents = players.filter { it.isHome != userIsHome && it.position != com.example.model.Position.GK }
        // Sample smooth Bezier points for rendering
        val sampledBezier = (0..20).map { idx ->
            val t = idx / 20f
            val (bx, by) = evaluateBezier(t, startX, startY, finalControlX, finalControlY, finalEndX, finalEndY)
            val bz = flightHeight(t, peakZ, endHeight)
            PitchPoint(bx, by, bz)
        }

        val ticks = flightTicks(MatchMovement.distance(startX,startY,finalEndX,finalEndY),powerPct,inferredKind)
        val wallRisk = opponents.any { p -> p.visualPose == com.example.engine.PlayerVisualPose.DEFENSIVE_WALL &&
            sampledBezier.any { it.z < 51.42f && MatchMovement.distance(it.x,it.y,p.x,p.y) < 1.1f } }
        val defenderBlocking = wallRisk || MatchMovement.challenge(sampledBezier, opponents, ticks) != null

        val corner = if (isShot) {
            when {
                finalEndY in 34.5f..44.5f && loftHeight >= 0.42f -> "TOP_LEFT"
                finalEndY in 55.5f..65.5f && loftHeight >= 0.42f -> "TOP_RIGHT"
                finalEndY in 34.5f..44.5f -> "BOTTOM_LEFT"
                finalEndY in 55.5f..65.5f -> "BOTTOM_RIGHT"
                else -> null
            }
        } else {
            null
        }

        return GestureTrajectoryInput(
            pitchPoints = sampledBezier,
            startX = startX,
            startY = startY,
            controlX = finalControlX,
            controlY = finalControlY,
            endX = finalEndX,
            endY = finalEndY,
            curveSpinDegrees = curveSpinDegrees,
            powerPct = powerPct,
            loftHeight = loftHeight,
            swipeVelocityPxPerSec = velocityPxPerSec,
            inferredKind = inferredKind,
            targetTeammateId = matchedTeammate?.id,
            targetTeammateName = matchedTeammate?.let { "#${it.number} ${it.name}" },
            blockedByDefenderWarning = defenderBlocking,
            targetCorner = corner,
            isAcrobaticAttempt = isShot && velocityPxPerSec >= 1500f && loftHeight >= 0.50f,
            flightPeak = peakZ
        )
    }
}
