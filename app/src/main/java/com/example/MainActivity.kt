package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.model.AssetKind
import com.example.model.ScreenOrientationPref
import com.example.ui.CommunityStoreScreen
import com.example.ui.GamePlayScreen
import com.example.ui.LanMultiplayerScreen
import com.example.ui.OptionsScreen
import com.example.ui.PaintCraftViewModel
import com.example.ui.PaintStudioScreen
import com.example.ui.ScratchProgrammerScreen
import com.example.ui.TitleScreen
import com.example.ui.WorldsScreen
import com.example.ui.theme.PaintCraftTheme

object Routes {
    const val TITLE = "title"
    const val WORLDS = "worlds"
    const val STUDIO = "studio"
    const val SKIN_STUDIO = "skin_studio"
    const val STORE = "store"
    const val SCRIPTS = "scripts"
    const val LAN = "lan"
    const val OPTIONS = "options"
    const val GAME = "game"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PaintCraftViewModel = viewModel()
            val opts by vm.optionsState.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            LaunchedEffect(opts.orientationPref) {
                requestedOrientation = when (opts.orientationPref) {
                    ScreenOrientationPref.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    ScreenOrientationPref.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    ScreenOrientationPref.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }

            PaintCraftTheme(darkTheme = opts.darkMenuTheme) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.TITLE,
                    enterTransition = {
                        fadeIn(animationSpec = tween(220)) + slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(220)
                        )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(200)) + slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(200)
                        )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(180))
                    }
                ) {
                    composable(Routes.TITLE) {
                        TitleScreen(
                            vm = vm,
                            onOpenWorlds = { navController.navigate(Routes.WORLDS) },
                            onOpenStudio = { navController.navigate(Routes.STUDIO) },
                            onOpenSkinStudio = { navController.navigate(Routes.SKIN_STUDIO) },
                            onOpenStore = { navController.navigate(Routes.STORE) },
                            onOpenScripts = { navController.navigate(Routes.SCRIPTS) },
                            onOpenLan = { navController.navigate(Routes.LAN) },
                            onOpenOptions = { navController.navigate(Routes.OPTIONS) }
                        )
                    }
                    composable(Routes.WORLDS) {
                        WorldsScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onEnterWorld = { navController.navigate(Routes.GAME) }
                        )
                    }
                    composable(Routes.STUDIO) {
                        PaintStudioScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            initialKind = AssetKind.BLOCK,
                            onOpenStore = { navController.navigate(Routes.STORE) }
                        )
                    }
                    composable(Routes.SKIN_STUDIO) {
                        PaintStudioScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            initialKind = AssetKind.SKIN,
                            onOpenStore = { navController.navigate(Routes.STORE) }
                        )
                    }
                    composable(Routes.STORE) {
                        CommunityStoreScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onOpenStudio = { navController.navigate(Routes.STUDIO) }
                        )
                    }
                    composable(Routes.SCRIPTS) {
                        ScratchProgrammerScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.LAN) {
                        LanMultiplayerScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onJoinedWorld = { navController.navigate(Routes.GAME) }
                        )
                    }
                    composable(Routes.OPTIONS) {
                        OptionsScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onOpenSkinStudio = { navController.navigate(Routes.SKIN_STUDIO) }
                        )
                    }
                    composable(Routes.GAME) {
                        GamePlayScreen(
                            vm = vm,
                            onOpenOptions = { navController.navigate(Routes.OPTIONS) },
                            onOpenStudio = { navController.navigate(Routes.STUDIO) },
                            onOpenScripts = { navController.navigate(Routes.SCRIPTS) },
                            onExitToWorlds = {
                                navController.popBackStack(Routes.WORLDS, inclusive = false)
                            }
                        )
                    }
                }
            }
        }
    }
}
