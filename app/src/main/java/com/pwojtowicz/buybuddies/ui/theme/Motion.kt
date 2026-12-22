package com.pwojtowicz.buybuddies.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/** Every animation in the app takes its timing from here. */
object Motion {
    const val SHORT = 150
    const val MEDIUM = 300

    fun <T> standard(durationMillis: Int = MEDIUM): FiniteAnimationSpec<T> =
        tween(durationMillis, easing = FastOutSlowInEasing)

    /** List rows moving to a new position. */
    val placement: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    // Switching between top-level screens
    val tabEnter: EnterTransition = fadeIn(tween(MEDIUM - SHORT, delayMillis = SHORT / 2))
    val tabExit: ExitTransition = fadeOut(tween(SHORT / 2))

    // Opening a list slides it in from the right; going back reverses it
    val detailEnter: EnterTransition = slideInHorizontally(standard()) { it } + fadeIn(standard())
    val detailExit: ExitTransition = slideOutHorizontally(standard()) { it } + fadeOut(standard())
    val parentEnter: EnterTransition = slideInHorizontally(standard()) { -it / 4 } + fadeIn(standard())
    val parentExit: ExitTransition = slideOutHorizontally(standard()) { -it / 4 } + fadeOut(standard())
}
