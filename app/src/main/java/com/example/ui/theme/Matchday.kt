package com.example.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

val KitShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
private val coast = CubicBezierEasing(0.16f, 0.85f, 0.25f, 1f)

// Animate a single layer: never keep an outgoing match surface or its ticker alive.
@Composable
fun Modifier.matchEntry(key: Any, direction: Int = 0, delay: Int = 0, sweep: Boolean = false): Modifier {
    val lite = LocalLiteMotion.current
    val ink = MaterialTheme.colorScheme.primary
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(progress, lite) {
        progress.animateTo(1f, tween(if (lite) 110 else 360, if (lite) 0 else delay, coast))
    }
    return graphicsLayer {
        val left = 1f - progress.value
        alpha = 1f - left * 0.78f
        translationX = if (lite) 0f else direction * left * 32.dp.toPx()
        translationY = if (lite || direction != 0) 0f else left * 16.dp.toPx()
    }.drawWithContent {
        drawContent()
        if (sweep && !lite && progress.value < 1f) {
            val x = (size.width * 1.35f) * progress.value
            val bottom = Offset(x - size.width * 0.28f, size.height)
            drawLine(ink.copy(alpha = 0.09f), Offset(x, 0f), bottom, size.width * 0.12f)
            drawLine(ink.copy(alpha = 0.48f), Offset(x, 0f), bottom, 1.dp.toPx(), StrokeCap.Butt)
        }
    }
}

@Composable
fun Modifier.kitPress(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.967f else 1f,
        tween(if (pressed) 75 else 205, easing = coast), label = "touch")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
fun <T> ScoreRoll(value: T, content: @Composable (T) -> Unit) {
    if (LocalLiteMotion.current) content(value)
    else AnimatedContent(value, transitionSpec = {
        (slideInVertically(tween(280, easing = coast)) { it } + fadeIn(tween(160))) togetherWith
            (slideOutVertically(tween(170)) { -it } + fadeOut(tween(130)))
    }, label = "score") { content(it) }
}
