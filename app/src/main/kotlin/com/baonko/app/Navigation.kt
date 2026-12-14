package com.baonko.app

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.baonko.app.ui.home.HomeScreen
import com.baonko.app.ui.settings.SettingsScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)

    val popBackSafely = {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = popBackSafely,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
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
                    onBackClick = popBackSafely
                )
            }
        }
    )
}
