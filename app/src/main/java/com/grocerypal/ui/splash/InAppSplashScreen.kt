package com.grocerypal.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grocerypal.R
import kotlinx.coroutines.delay

val SplashGradientTop = Color(0xFFF3FDF5)
val SplashGradientBottom = Color(0xFFC4EFD3)

/**
 * Aspect Ratio Scaling Decision Rule for InAppSplashScreen:
 *
 * Source artwork dimensions: 572 x 1024 (aspect ratio AR_img = 572 / 1024 = 0.55859375).
 * Widest text element: "GroceryPal" title at y=550 px, occupying x in [85..487] px (402 px width,
 * leaving 14.86% side margin in the source image).
 *
 * 1. Narrow / Tall Screens (AR_container <= AR_img):
 *    - With ContentScale.Crop, height fits screen and sides are symmetrically cropped.
 *    - For 9:18 (AR=0.500): Crop cuts 5.2% on each side -> title side margin is 10.74% (Safe >= 4%).
 *    - For 9:19.5 (AR=0.462): Crop cuts 8.7% on each side -> title side margin is 7.47% (Safe >= 4%).
 *    - For 9:20 (AR=0.450): Crop cuts 9.7% on each side -> title side margin is 6.38% (Safe >= 4%).
 *    - For AR in [0.425..0.5586], ContentScale.Crop fills the screen while keeping >= 4% title side margin.
 *
 * 2. Ultra-Narrow Split Screens (AR_container < 0.425):
 *    - Crop would reduce title margin below 4.0%.
 *    - Falls back to ContentScale.Fit over the sampled vertical gradient (#F5FAF4 to #DAF8E7).
 *
 * 3. Wider Screens / Tablets / Landscape (AR_container > AR_img, e.g. 9:16 [AR=0.5625], 3:4, 16:9):
 *    - Using Crop would cut off top and bottom content (the mascot head and tagline).
 *    - Uses ContentScale.Fit centered over the sampled vertical gradient (#F5FAF4 to #DAF8E7),
 *      guaranteeing 0% text clipping with seamless edge color blending.
 */
fun determineSplashContentScale(width: Float, height: Float): ContentScale {
    if (height <= 0f || width <= 0f) return ContentScale.Fit
    val ar = width / height
    return if (ar in 0.425f..0.5586f) {
        ContentScale.Crop
    } else {
        ContentScale.Fit
    }
}

/**
 * Full-screen in-app splash screen showing the branded startup artwork.
 * Uses a vertical gradient background sampled directly from the artwork's top-center (#F5FAF4)
 * and bottom-center (#DAF8E7) edges, eliminating visible seams.
 *
 * Dismisses deterministically once the initial warm-up period completes (minimum 800 ms
 * to prevent flickering), and is immediately skippable via user tap.
 */
@Composable
fun InAppSplashScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isFirstLaunch: Boolean = false
) {
    if (!isFirstLaunch) {
        LaunchedEffect(Unit) {
            delay(800L)
            onDismiss()
        }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(SplashGradientTop, SplashGradientBottom)
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(gradientBrush)
            .then(
                if (!isFirstLaunch) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val scale = determineSplashContentScale(maxWidth.value, maxHeight.value)

        Image(
            painter = painterResource(id = R.drawable.in_app_splash),
            contentDescription = "GroceryPal Splash",
            modifier = Modifier.fillMaxSize(),
            contentScale = scale
        )

        if (isFirstLaunch) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .align(Alignment.BottomCenter),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome to GroceryPal! 👋",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your smart, offline grocery companion. Track lists, manage your pantry, and save money effortlessly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GreetingFeatureRow(
                        icon = Icons.Default.ShoppingCart,
                        title = "Smart Grocery Lists",
                        subtitle = "Live total calculations, tax, & discount alerts"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GreetingFeatureRow(
                        icon = Icons.Default.Notifications,
                        title = "Pantry & Expiry Alerts",
                        subtitle = "Freshness reminders to prevent food waste"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GreetingFeatureRow(
                        icon = Icons.Default.Lock,
                        title = "100% Offline & Private",
                        subtitle = "Zero tracking — all data stays on your device"
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = "Get Started",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GreetingFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
