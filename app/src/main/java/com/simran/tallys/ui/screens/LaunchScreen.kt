package com.simran.tallys.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.theme.Palette
import com.simran.tallys.ui.components.MicroLabel
import kotlinx.coroutines.delay

/** Minimalist animated launch screen matching iOS LaunchScreenView.swift down to the pixel. */
@Composable
fun LaunchScreen() {
    var barsSettled by remember { mutableStateOf(false) }
    var wordmarkVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        barsSettled = true
        delay(180L)
        wordmarkVisible = true
    }

    val barAlpha by animateFloatAsState(if (barsSettled) 1f else 0f, tween(380), label = "barAlpha")
    val topOffset by animateDpAsState(if (barsSettled) 0.dp else (-14).dp, spring(dampingRatio = 0.86f), label = "top")
    val midOffset by animateDpAsState(if (barsSettled) 0.dp else 14.dp, spring(dampingRatio = 0.86f), label = "mid")
    val botOffset by animateDpAsState(if (barsSettled) 0.dp else (-10).dp, spring(dampingRatio = 0.86f), label = "bot")
    val wordAlpha by animateFloatAsState(if (wordmarkVisible) 1f else 0f, tween(420), label = "wordAlpha")
    val lineWidth by animateDpAsState(if (wordmarkVisible) 64.dp else 0.dp, tween(420), label = "line")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Canvas)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(30.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        Modifier
                            .offset(x = topOffset)
                            .alpha(barAlpha)
                            .size(width = 58.dp, height = 14.dp)
                            .background(Palette.Terracotta)
                    )
                    Box(
                        Modifier
                            .offset(x = midOffset)
                            .alpha(barAlpha)
                            .size(width = 78.dp, height = 14.dp)
                            .background(Palette.Butter)
                    )
                    Box(
                        Modifier
                            .offset(x = botOffset)
                            .alpha(barAlpha)
                            .size(width = 66.dp, height = 14.dp)
                            .background(Palette.SlateDeep)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.alpha(wordAlpha)
                ) {
                    repeat(8) { index ->
                        val major = index % 2 == 0
                        Box(
                            Modifier
                                .size(width = if (major) 10.dp else 6.dp, height = 1.dp)
                                .background(Palette.Ink.copy(alpha = if (major) 0.34f else 0.16f))
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.alpha(wordAlpha)
            ) {
                Text(
                    text = "TALLYS",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 8.sp,
                    color = Palette.Ink,
                    modifier = Modifier.padding(start = 8.dp)
                )
                Box(
                    Modifier
                        .size(width = lineWidth, height = 1.dp)
                        .background(Palette.Hairline)
                )
            }
        }

        MicroLabel(
            text = "QUIETLY TRACKED",
            color = Palette.InkSecondary.copy(alpha = 0.75f),
            letterSpacing = 2.2.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .alpha(wordAlpha)
        )
    }
}
