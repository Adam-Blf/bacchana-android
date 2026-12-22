package com.beloucif.bacchana.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/*
 * Shared motion vocabulary, mirrors src/components/ui/Mouvement.tsx on the web.
 *
 * Two rules:
 * - Nothing loops. Every animation here answers one event and stops.
 * - Phase changes use entrances only, never a cross-fade: Le Pilori and Le Tableau d'Honneur
 *   show a secret on one phase, and an exit animation would keep it on screen while the phone
 *   is already changing hands.
 *
 * "Remove animations" in the system settings needs no code: Compose scales every duration by
 * the system animator scale, so at 0 these all land on their final state at once.
 */

private const val ENTRANCE_MS = 260
private const val STAGGER_MS = 50
private const val MAX_STAGGER = 6

/** Rises into place each time [key] changes. [index] staggers the rows of a list. */
@Composable
fun Modifier.entrance(key: Any?, index: Int = 0): Modifier {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(progress) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = ENTRANCE_MS,
                delayMillis = index.coerceIn(0, MAX_STAGGER) * STAGGER_MS,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 20.dp.toPx()
    }
}

/** Slams onto the table like a rubber stamp: verdicts and outcomes. */
@Composable
fun Modifier.stamp(key: Any?): Modifier {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }
    return graphicsLayer {
        // The spring overshoots 1 on purpose, but alpha must stay in range.
        alpha = (progress.value * 2f).coerceIn(0f, 1f)
        val scale = 1.5f - 0.5f * progress.value
        scaleX = scale
        scaleY = scale
        rotationZ = (1f - progress.value) * -6f
    }
}

/** [clickable] that gives way under the finger. */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(
        interactionSource = interaction,
        indication = LocalIndication.current,
        enabled = enabled,
        onClick = onClick,
    )
}

/** Rolls to the new number, upwards when it grows and downwards when it shrinks. */
@Composable
fun RollingNumber(value: Int, modifier: Modifier = Modifier, content: @Composable (Int) -> Unit) {
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(tween(180)) { it * direction / 2 } + fadeIn(tween(180)))
                .togetherWith(slideOutVertically(tween(180)) { -it * direction / 2 } + fadeOut(tween(120)))
                .using(SizeTransform(clip = false))
        },
        label = "number",
    ) { content(it) }
}
