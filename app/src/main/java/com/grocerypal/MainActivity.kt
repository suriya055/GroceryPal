package com.grocerypal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.grocerypal.ui.navigation.GroceryPalNavHost
import com.grocerypal.ui.theme.GroceryPalTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        /** Test hook: allow automated tests to maintain backwards compatibility */
        var bypassSplashForTesting: Boolean = false
        var forceSplashForTesting: Boolean = false
        const val EXTRA_BYPASS_SPLASH = "com.grocerypal.EXTRA_BYPASS_SPLASH"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GroceryPalTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GroceryPalNavHost()
                }
            }
        }
    }
}
