package com.simran.tallys

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.simran.tallys.theme.Palette
import com.simran.tallys.ui.screens.LaunchScreen
import com.simran.tallys.ui.screens.TallysRootScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repo = (application as TallysApp).repository

        setContent {
            val scheme = lightColorScheme(
                primary = Palette.Ink,
                onPrimary = Palette.Butter,
                background = Palette.Canvas,
                onBackground = Palette.Ink,
                surface = Palette.Canvas,
                onSurface = Palette.Ink,
                secondary = Palette.SlateDeep,
                error = Palette.DeleteRed
            )

            MaterialTheme(colorScheme = scheme) {
                var showLaunch by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(1150L)
                    showLaunch = false
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Palette.Canvas)
                ) {
                    TallysRootScreen(repository = repo)

                    AnimatedVisibility(
                        visible = showLaunch,
                        exit = fadeOut(animationSpec = tween(350))
                    ) {
                        LaunchScreen()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as TallysApp).repository.processDueRecurringPayments()
    }
}
