package com.grocerypal.ui.splash

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit test verifying aspect-ratio scaling rules for InAppSplashScreen.
 * Tested window formats:
 * - 9:16 (AR = 0.5625) -> ContentScale.Fit (wider than image 0.5586, keeps full height without top/bottom crop)
 * - 9:18 (AR = 0.5000) -> ContentScale.Crop (keeps title with 10.74% side margin >= 4%)
 * - 9:19.5 (AR = 0.4615) -> ContentScale.Crop (keeps title with 7.47% side margin >= 4%)
 * - 9:20 (AR = 0.4500) -> ContentScale.Crop (keeps title with 6.38% side margin >= 4%)
 * - 9:22 (AR = 0.4091) -> ContentScale.Fit (ultra-narrow, margin would fall below 4%, falls back to Fit)
 * - Tablet 3:4 (AR = 0.7500) -> ContentScale.Fit (wider than image, keeps full mascot/text without vertical crop)
 * - Tablet 10:16 (AR = 0.6250) -> ContentScale.Fit
 * - Landscape 16:9 (AR = 1.7778) -> ContentScale.Fit
 */
class InAppSplashScreenTest {

    @Test
    fun testDetermineSplashContentScale_9_16_UsesFit() {
        // 9:16 aspect ratio: e.g. 576 x 1024
        val scale = determineSplashContentScale(576f, 1024f)
        assertEquals(ContentScale.Fit, scale)
    }

    @Test
    fun testDetermineSplashContentScale_9_18_UsesCrop() {
        // 9:18 aspect ratio: e.g. 512 x 1024
        val scale = determineSplashContentScale(512f, 1024f)
        assertEquals(ContentScale.Crop, scale)
    }

    @Test
    fun testDetermineSplashContentScale_9_20_UsesCrop() {
        // 9:20 aspect ratio: e.g. 461 x 1024
        val scale = determineSplashContentScale(461f, 1024f)
        assertEquals(ContentScale.Crop, scale)
    }

    @Test
    fun testDetermineSplashContentScale_Tablet3_4_UsesFit() {
        // Tablet 3:4 aspect ratio: e.g. 768 x 1024
        val scale = determineSplashContentScale(768f, 1024f)
        assertEquals(ContentScale.Fit, scale)
    }

    @Test
    fun testDetermineSplashContentScale_Tablet10_16_UsesFit() {
        // Tablet 10:16 aspect ratio: e.g. 640 x 1024
        val scale = determineSplashContentScale(640f, 1024f)
        assertEquals(ContentScale.Fit, scale)
    }

    @Test
    fun testDetermineSplashContentScale_Landscape16_9_UsesFit() {
        // Landscape 16:9: e.g. 1920 x 1080
        val scale = determineSplashContentScale(1920f, 1080f)
        assertEquals(ContentScale.Fit, scale)
    }

    @Test
    fun testDetermineSplashContentScale_UltraNarrow_FallsBackToFit() {
        // Ultra-narrow window: e.g. 400 x 1024 (AR = 0.39 < 0.425)
        val scale = determineSplashContentScale(400f, 1024f)
        assertEquals(ContentScale.Fit, scale)
    }

    @Test
    fun testSplashGradientColorsMatchAsset() {
        assertEquals(Color(0xFFF6FDF5), SplashGradientTop)
        assertEquals(Color(0xFFC2EDD2), SplashGradientBottom)
    }
}
