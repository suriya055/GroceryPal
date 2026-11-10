package com.grocerypal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.grocerypal.data.preferences.UserPreferencesRepository
import com.grocerypal.ui.navigation.GroceryPalNavHost
import com.grocerypal.ui.splash.InAppSplashScreen
import com.grocerypal.ui.theme.GroceryPalTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    companion object {
        /** Test hook: allow automated tests to explicitly bypass or force splash */
        var bypassSplashForTesting: Boolean = false
        var forceSplashForTesting: Boolean = false
        const val EXTRA_BYPASS_SPLASH = "com.grocerypal.EXTRA_BYPASS_SPLASH"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install AndroidX Core SplashScreen (Android 12+ and backported system splash)
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.remove()
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isRunningInTest = runCatching {
            Class.forName("androidx.test.platform.app.InstrumentationRegistry")
            true
        }.getOrDefault(false)

        val isBypassed = bypassSplashForTesting ||
            intent?.getBooleanExtra(EXTRA_BYPASS_SPLASH, false) == true ||
            (isRunningInTest && !forceSplashForTesting)

        setContent {
            GroceryPalTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val userPrefs by preferencesRepository.userPreferencesFlow.collectAsStateWithLifecycle(initialValue = null)
                    val isFirstLaunch = userPrefs?.let { !it.firstLaunchCompleted } ?: false

                    var showInAppSplash by rememberSaveable {
                        mutableStateOf(!isBypassed && savedInstanceState == null)
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        GroceryPalNavHost()

                        if (showInAppSplash) {
                            InAppSplashScreen(
                                isFirstLaunch = isFirstLaunch,
                                onDismiss = {
                                    if (isFirstLaunch) {
                                        lifecycleScope.launch {
                                            preferencesRepository.setFirstLaunchCompleted(true)
                                        }
                                    }
                                    showInAppSplash = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
