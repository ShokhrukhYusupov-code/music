package com.shokhrukhyusupov.music.core.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost

private const val FADE_OUT_MS = 140
private const val FADE_IN_MS = 180
private val fadeEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

// The outgoing screen fully fades before the incoming one appears.
private fun enter() = fadeIn(tween(FADE_IN_MS, delayMillis = FADE_OUT_MS, easing = fadeEasing))
internal val contentFadeOut = tween<Float>(FADE_OUT_MS, easing = fadeEasing)
internal val contentFadeIn = tween<Float>(FADE_IN_MS, easing = fadeEasing)
private fun exit() = fadeOut(contentFadeOut)

@Composable
internal fun transitionBackdrop() =
    if (MaterialTheme.colorScheme.background.luminance() < .5f) Color.Black else Color.White

@Composable
fun MusicNavHost(
    navController: NavHostController,
    startDestination: Any,
    modifier: Modifier = Modifier,
    builder: NavGraphBuilder.() -> Unit,
) {
    val backdrop = transitionBackdrop()
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier.background(backdrop),
        enterTransition = { enter() },
        exitTransition = { exit() },
        popEnterTransition = { enter() },
        popExitTransition = { exit() },
        predictivePopEnterTransition = { enter() },
        predictivePopExitTransition = { exit() },
        sizeTransform = null,
        builder = builder,
    )
}
