package com.baonko.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.baonko.app.ui.home.HomeScreen
import com.baonko.app.ui.settings.SettingsScreen
import com.baonko.app.ui.theme.LocalAnimationsEnabled

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)
    val animationsEnabled = LocalAnimationsEnabled.current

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
        transitionSpec = {
            if (animationsEnabled) {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        popTransitionSpec = {
            if (animationsEnabled) {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        predictivePopTransitionSpec = {
            if (animationsEnabled) {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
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
