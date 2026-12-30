package com.simran.tallys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.data.SettingsDestination
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.ui.components.CircleArrowBadge
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeCloseButton
import com.simran.tallys.util.MoneyFormat

@Composable
fun SettingsDrawer(
    state: TallysUiState,
    width: Dp,
    onClose: () -> Unit,
    onSelect: (SettingsDestination) -> Unit
) {
    val currencyOpt = MoneyFormat.option(state.defaultCurrency)
    val activeRecurring = state.recurringPayments.count { it.isActive && !it.isEnded }

    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(Palette.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MicroLabel("SETTINGS", color = Palette.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
            NativeCloseButton(tint = Palette.Ink, onClick = onClose)
        }

        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            DrawerBand(
                eyebrow = if (state.isSignedIn) "PROFILE" else "PROFILE · GUEST",
                title = if (state.isSignedIn) state.fullName.ifBlank { "Signed in" } else "Sign in",
                subtitle = if (state.isSignedIn) "${state.countryCode} ${state.phone}" else "Login with phone number",
                background = Palette.Butter,
                ink = Palette.Ink,
                muted = Palette.Ink.copy(alpha = 0.62f),
                onClick = { onSelect(SettingsDestination.PROFILE) }
            )

            DrawerBand(
                eyebrow = "CATEGORIES",
                title = "${state.topLevelCategories.size} Active",
                subtitle = "Add, rename & customize",
                background = Palette.SlateDeep,
                ink = Palette.LightInk,
                muted = Palette.LightInkMuted,
                onClick = { onSelect(SettingsDestination.CATEGORIES) }
            )

            DrawerBand(
                eyebrow = "CURRENCY",
                title = currencyOpt?.let { "${it.code} · ${it.trimmedSymbol}" } ?: state.defaultCurrency,
                subtitle = currencyOpt?.name ?: "All world currencies",
                background = Palette.SlateMid,
                ink = Palette.LightInk,
                muted = Palette.LightInkMuted,
                onClick = { onSelect(SettingsDestination.CURRENCY) }
            )

            DrawerBand(
                eyebrow = "AUTO PAYMENTS",
                title = "Loans & Bills",
                subtitle = when (activeRecurring) {
                    0 -> "Schedule monthly entries"
                    1 -> "1 active schedule"
                    else -> "$activeRecurring active schedules"
                },
                background = Palette.Plum,
                ink = Palette.LightInk,
                muted = Palette.LightInkMuted,
                onClick = { onSelect(SettingsDestination.RECURRING) }
            )
        }
    }
}

@Composable
private fun DrawerBand(
    eyebrow: String,
    title: String,
    subtitle: String,
    background: Color,
    ink: Color,
    muted: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MicroLabel(eyebrow, color = muted, fontWeight = FontWeight.SemiBold)
            CircleArrowBadge(color = ink, size = 30.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
