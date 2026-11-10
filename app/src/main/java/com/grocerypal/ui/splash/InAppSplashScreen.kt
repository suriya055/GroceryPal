package com.grocerypal.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.grocerypal.R
import kotlinx.coroutines.delay

/**
 * Full-screen in-app splash screen showing the branded startup artwork.
 * Uses a vertical gradient background sampled directly from the artwork's top-center (#F5FAF4)
 * and bottom-center (#DAF8E7) edges, eliminating visible seams.
 *
 * Dismisses deterministically once the initial warm-up period completes (minimum 800 ms
 * to prevent flickering), and is immediately skippable via user tap.
 */
val SplashGradientTop = Color(0xFFF5FAF4)
val SplashGradientBottom = Color(0xFFDAF8E7)

@Composable
fun InAppSplashScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        delay(800L)
        onDismiss()
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(SplashGradientTop, SplashGradientBottom)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradientBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.in_app_splash),
            contentDescription = "GroceryPal Splash",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}
