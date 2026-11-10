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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.grocerypal.R
import kotlinx.coroutines.delay

/**
 * Full-screen in-app splash screen showing the branded startup artwork.
 * Uses ContentScale.Fit so the image is never distorted or awkwardly cropped across
 * tall, short, or wide tablet screens, with the exact extracted brand color (#FFD0E7CB)
 * filling any background margins.
 *
 * Dismisses deterministically once the initial warm-up period completes (minimum 800 ms
 * to prevent flickering), and is immediately skippable via user tap.
 */
@Composable
fun InAppSplashScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        delay(800L)
        onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFD0E7CB))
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
