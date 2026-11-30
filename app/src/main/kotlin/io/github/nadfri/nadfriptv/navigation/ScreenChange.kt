package io.github.nadfri.nadfriptv.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene

/**
 * Screens change at once. Navigation 3 crossfades them by default for 700 ms, drawing both full
 * screens (images, scrims) together: on a TV box's weak GPU every section change stuttered.
 */
internal object ScreenChange {
    private val None: ContentTransform = EnterTransition.None togetherWith ExitTransition.None

    fun <T : Any> forward(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = { None }

    fun <T : Any> back(): AnimatedContentTransitionScope<Scene<T>>.(Int) -> ContentTransform = { None }
}
