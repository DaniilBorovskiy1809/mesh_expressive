package ru.mesh.expressive.feature.cdz

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Официальные пружинные токены Material Design 3 Expressive (§9.2):
 * - Spatial (перемещение, размер, скругления углов): dampingRatio 0.85..0.9 (мягкое затухание без дребезга)
 * - Effects (цвет, альфа): dampingRatio 1.0 (критическое затухание, 0 overshoot)
 */
internal object CdzMotion {
    fun spatialFastDp() = spring<Dp>(
        dampingRatio = 0.85f,
        stiffness = 1400f,
    )

    fun spatialDefaultDp() = spring<Dp>(
        dampingRatio = 0.9f,
        stiffness = 700f,
    )

    fun spatialDefaultFloat() = spring<Float>(
        dampingRatio = 0.9f,
        stiffness = 700f,
    )

    fun spatialDefaultIntOffset() = spring<IntOffset>(
        dampingRatio = 0.9f,
        stiffness = 700f,
    )

    fun effectsFastColor() = spring<Color>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1600f,
    )

    fun effectsFastFloat() = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 3800f,
    )
}

/**
 * Плавный морфинг скруглений элемента сегментированного списка M3 Expressive:
 * - Невыбранный элемент: крайние углы 20.dp (LargeIncreased), внутренние стыки 6.dp.
 * - Выбранный элемент: все 4 угла морфятся в 28.dp (ExtraLarge / визуальная пилюля).
 */
@Composable
internal fun rememberSegmentedItemShape(
    index: Int,
    count: Int,
    selected: Boolean,
    outerCorner: Dp = 20.dp,
    innerCorner: Dp = 6.dp,
    selectedCorner: Dp = 28.dp,
): Shape {
    val isFirst = index == 0
    val isLast = index == count - 1
    val targetTop = when {
        selected -> selectedCorner
        isFirst || count <= 1 -> outerCorner
        else -> innerCorner
    }
    val targetBottom = when {
        selected -> selectedCorner
        isLast || count <= 1 -> outerCorner
        else -> innerCorner
    }
    val top by animateDpAsState(
        targetValue = targetTop,
        animationSpec = CdzMotion.spatialFastDp(),
        label = "cdzSegTop",
    )
    val bottom by animateDpAsState(
        targetValue = targetBottom,
        animationSpec = CdzMotion.spatialFastDp(),
        label = "cdzSegBottom",
    )
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

/** Переход между заданиями по оси X (Shared Axis X на M3E пружинах). */
internal fun cdzTaskTransition(direction: Int): ContentTransform {
    val spatial = CdzMotion.spatialDefaultIntOffset()
    val fade = CdzMotion.effectsFastFloat()
    val forward = direction >= 0
    val enter = slideInHorizontally(animationSpec = spatial) { width ->
        if (forward) width / 4 else -width / 4
    } + fadeIn(animationSpec = fade)
    val exit = slideOutHorizontally(animationSpec = spatial) { width ->
        if (forward) -width / 4 else width / 4
    } + fadeOut(animationSpec = fade)
    return enter togetherWith exit
}

/** Переход между фазами экрана (Fade Through на M3E пружинах). */
internal fun cdzPhaseTransition(): ContentTransform {
    val spatial = CdzMotion.spatialDefaultFloat()
    val effects = CdzMotion.effectsFastFloat()
    val enter = fadeIn(animationSpec = effects) +
        scaleIn(animationSpec = spatial, initialScale = 0.94f)
    val exit = fadeOut(animationSpec = effects) +
        scaleOut(animationSpec = spatial, targetScale = 0.98f)
    return enter togetherWith exit
}

/** Горизонтальный свайп по телу задания: влево — следующее, вправо — предыдущее. */
internal fun Modifier.swipeCdzTasks(
    onPrev: () -> Unit,
    onNext: () -> Unit,
): Modifier = composed {
    val prev by rememberUpdatedState(onPrev)
    val next by rememberUpdatedState(onNext)
    pointerInput(Unit) {
        var total = 0f
        var fired = false
        val threshold = 56.dp.toPx()
        detectHorizontalDragGestures(
            onDragEnd = {
                total = 0f
                fired = false
            },
            onDragCancel = {
                total = 0f
                fired = false
            },
        ) { change, dragAmount ->
            change.consume()
            if (fired) return@detectHorizontalDragGestures
            total += dragAmount
            when {
                abs(total) < threshold -> Unit
                total < 0f -> {
                    fired = true
                    next()
                }
                else -> {
                    fired = true
                    prev()
                }
            }
        }
    }
}
