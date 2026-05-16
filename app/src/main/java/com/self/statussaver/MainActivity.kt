package com.self.statussaver

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.self.statussaver.data.UserPreferences
import com.self.statussaver.ui.MainScreen
import com.self.statussaver.ui.OnboardingScreen
import com.self.statussaver.ui.theme.MyApplicationTheme
import com.self.statussaver.utils.AppOpenAdManager
import kotlinx.coroutines.launch

// ─── Application class — holds the App Open Ad manager globally ──────────────
class StatusSaverApplication : Application() {
    lateinit var appOpenAdManager: AppOpenAdManager
        private set

    override fun onCreate() {
        super.onCreate()
        // Initialize Google Mobile Ads SDK
        com.google.android.gms.ads.MobileAds.initialize(this) {}
        // Initialize App Open Ad manager and pre-load
        appOpenAdManager = AppOpenAdManager(this)
        appOpenAdManager.loadAd()
    }
}

// ─── Main Activity ────────────────────────────────────────────────────────────
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Show App Open Ad on cold start
        val app = application as? StatusSaverApplication
        app?.appOpenAdManager?.showAdIfAvailable(this)

        setContent {
            MyApplicationTheme {
                MainAppEntry()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Show App Open Ad when coming from background
        val app = application as? StatusSaverApplication
        app?.appOpenAdManager?.showAdIfAvailable(this)
    }
}

// ─── App Navigation Entry ─────────────────────────────────────────────────────
@Composable
fun MainAppEntry() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPreferences = remember { UserPreferences(context) }
    val isFirstLaunch by userPreferences.isFirstLaunch.collectAsState(initial = null)
    val navController = rememberNavController()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (isFirstLaunch == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val startDestination = if (isFirstLaunch == true) "onboarding" else "home"

            NavHost(navController = navController, startDestination = startDestination) {
                composable("onboarding") {
                    OnboardingScreen(
                        onFinish = {
                            scope.launch {
                                userPreferences.completeOnboarding()
                                navController.navigate("home") {
                                    popUpTo("onboarding") { inclusive = true }
                                }
                            }
                        }
                    )
                }
                composable("home") {
                    MainScreen()
                }
            }
        }
    }
}
