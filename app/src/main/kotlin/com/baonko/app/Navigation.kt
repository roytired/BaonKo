package com.baonko.app

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.baonko.app.ui.home.HomeScreen
import com.baonko.app.ui.settings.SettingsScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Main> {
                HomeScreen(
                    onSettingsClick = {
                        if (backStack.lastOrNull() != Settings) {
                            backStack.add(Settings)
                        }
                    }
                )
            }
            entry<Settings> {
                SettingsScreen(
                    onBackClick = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}
