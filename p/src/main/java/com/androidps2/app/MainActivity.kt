package com.androidps2.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.androidps2.app.data.SettingsRepository
import com.androidps2.app.ui.game.GameScreen
import com.androidps2.app.ui.library.LibraryScreen
import com.androidps2.app.ui.onboarding.OnboardingWizard
import com.androidps2.app.ui.settings.SettingsScreen
import com.androidps2.app.ui.theme.PS2Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = SettingsRepository(applicationContext)
        val onboarded = runBlocking { repo.hasCompletedOnboarding.first() }

        setContent {
            PS2Theme {
                Surface(Modifier.fillMaxSize()) {
                    val nav = rememberNavController()
                    NavHost(
                        nav,
                        startDestination = if (onboarded) "library" else "onboarding"
                    ) {
                        composable("onboarding") {
                            OnboardingWizard(repo) { nav.navigate("library") }
                        }
                        composable("library") {
                            LibraryScreen(
                                repo = repo,
                                onOpenSettings = { nav.navigate("settings") },
                                onLaunch = { serial, path ->
                                    val encoded = Uri.encode(path)
                                    nav.navigate("game/$serial?path=$encoded")
                                }
                            )
                        }
                        composable("game/{serial}?path={path}") { back ->
                            val serial = back.arguments?.getString("serial") ?: ""
                            val path = back.arguments?.getString("path") ?: ""
                            GameScreen(repo, serial, path) { nav.popBackStack() }
                        }
                        composable("settings") {
                            SettingsScreen(repo) { nav.popBackStack() }
                        }
                    }
                }
            }
        }
    }
}
