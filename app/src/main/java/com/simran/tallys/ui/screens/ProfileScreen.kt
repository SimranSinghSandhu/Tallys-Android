package com.simran.tallys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.data.PrefsStore
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeBackButton
import kotlinx.coroutines.delay

private enum class ProfileStep { PHONE, OTP, DETAILS }

@Composable
fun ProfileScreen(
    state: TallysUiState,
    showsBackButton: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (countryCode: String, phone: String, name: String, email: String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var step by remember { mutableStateOf(ProfileStep.PHONE) }
    var countryCode by remember(state.countryCode) { mutableStateOf(state.countryCode) }
    var phone by remember(state.phone) { mutableStateOf(state.phone) }
    var otp by remember { mutableStateOf("") }
    var name by remember(state.fullName) { mutableStateOf(state.fullName) }
    var email by remember(state.email) { mutableStateOf(state.email) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var savedFlash by remember { mutableStateOf(false) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var showDeleteAlert by remember { mutableStateOf(false) }

    LaunchedEffect(savedFlash) {
        if (savedFlash) {
            delay(1800L)
            savedFlash = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Palette.Canvas)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.Butter)
                .statusBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showsBackButton) NativeBackButton(tint = Palette.Ink, onClick = onBack) else Spacer(Modifier.size(34.dp))
                Box(Modifier.border(0.75.dp, Palette.Ink.copy(alpha = 0.28f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    MicroLabel(if (state.isSignedIn) "SIGNED IN" else "GUEST", color = Palette.Ink.copy(alpha = 0.75f), fontWeight = FontWeight.SemiBold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MicroLabel("PROFILE", color = Palette.Ink.copy(alpha = 0.62f))
                Text(
                    text = if (state.isSignedIn) state.fullName.ifBlank { "Your Account" }
                    else when (step) {
                        ProfileStep.PHONE -> "Sign in with Phone"
                        ProfileStep.OTP -> "Verify Number"
                        ProfileStep.DETAILS -> "Create Profile"
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Palette.Ink
                )
                if (state.isSignedIn) {
                    Text("${state.countryCode} ${state.phone}", fontSize = 14.sp, color = Palette.Ink.copy(alpha = 0.72f))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 26.dp)
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (state.isSignedIn) {
                UnderlineInput("FULL NAME", "Your name", name, { name = it }, KeyboardCapitalization.Words)
                UnderlineInput("EMAIL (OPTIONAL)", "you@example.com", email, { email = it }, KeyboardCapitalization.None, KeyboardType.Email)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MicroLabel("PHONE NUMBER", color = Palette.InkSecondary)
                    Text("${state.countryCode} ${state.phone}", fontSize = 18.sp, color = Palette.Ink.copy(alpha = 0.65f))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(if (savedFlash) Palette.SlateDeep else Palette.Ink)
                        .clickable {
                            onSaveProfile(state.countryCode, state.phone, name.trim(), email.trim())
                            savedFlash = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroLabel(if (savedFlash) "SAVED" else "SAVE PROFILE", color = Palette.Butter, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.3.sp)
                        if (savedFlash) Icon(Icons.Outlined.Check, null, tint = Palette.Butter, modifier = Modifier.size(15.dp))
                    }
                }

                Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))

                MicroLabel(
                    "SIGN OUT",
                    color = Palette.InkSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        onSignOut()
                        step = ProfileStep.PHONE
                        otp = ""
                    }.padding(vertical = 6.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDeleteAlert = true }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MicroLabel("DELETE ACCOUNT", color = Palette.DeleteRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Outlined.Delete, null, tint = Palette.DeleteRed, modifier = Modifier.size(16.dp))
                }
            } else {
                when (step) {
                    ProfileStep.PHONE -> {
                        Text(
                            "Create a local profile with your phone number. Cloud backup and push notifications will connect later.",
                            fontSize = 14.sp,
                            color = Palette.InkSecondary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MicroLabel("PHONE NUMBER", color = Palette.InkSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                                Box {
                                    Row(
                                        modifier = Modifier.clickable { showCountryMenu = true }.padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(countryCode, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Palette.Ink)
                                        Icon(Icons.Outlined.KeyboardArrowDown, null, tint = Palette.InkSecondary, modifier = Modifier.size(16.dp))
                                    }
                                    DropdownMenu(expanded = showCountryMenu, onDismissRequest = { showCountryMenu = false }) {
                                        PrefsStore.countryCodes.forEach { (cc, label) ->
                                            DropdownMenuItem(text = { Text(label) }, onClick = { countryCode = cc; showCountryMenu = false })
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                                        if (phone.isEmpty()) Text("9876543210", fontSize = 22.sp, color = Palette.Ink.copy(alpha = 0.3f))
                                        BasicTextField(
                                            value = phone,
                                            onValueChange = { phone = it.filter(Char::isDigit); errorMsg = null },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Palette.Ink),
                                            cursorBrush = SolidColor(Palette.Ink),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
                                }
                            }
                        }
                        errorMsg?.let { Text(it, fontSize = 13.sp, color = Palette.DeleteRed) }
                        val valid = phone.length >= 7
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(if (valid) Palette.Ink else Palette.CanvasSubtle)
                                .clickable(enabled = valid) { step = ProfileStep.OTP },
                            contentAlignment = Alignment.Center
                        ) {
                            MicroLabel("SEND OTP", color = if (valid) Palette.Butter else Palette.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.3.sp)
                        }
                        Text("Demo mode · Use OTP ${PrefsStore.DEMO_OTP} on the next screen.", fontSize = 12.sp, color = Palette.InkMuted)
                    }

                    ProfileStep.OTP -> {
                        Text("Enter the 6-digit code for $countryCode $phone.", fontSize = 14.sp, color = Palette.InkSecondary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MicroLabel("VERIFICATION CODE", color = Palette.InkSecondary)
                            BasicTextField(
                                value = otp,
                                onValueChange = { otp = it.filter(Char::isDigit).take(6); errorMsg = null },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Medium, letterSpacing = 8.sp, color = Palette.Ink),
                                cursorBrush = SolidColor(Palette.Ink),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                            )
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
                        }
                        Box(Modifier.background(Palette.Butter.copy(alpha = 0.65f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            MicroLabel("DEMO OTP: ${PrefsStore.DEMO_OTP}", color = Palette.Ink, fontWeight = FontWeight.SemiBold)
                        }
                        errorMsg?.let { Text(it, fontSize = 13.sp, color = Palette.DeleteRed) }
                        val ready = otp.length == 6
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(if (ready) Palette.Ink else Palette.CanvasSubtle)
                                .clickable(enabled = ready) {
                                    if (otp == PrefsStore.DEMO_OTP) { errorMsg = null; step = ProfileStep.DETAILS }
                                    else errorMsg = "Use demo OTP ${PrefsStore.DEMO_OTP}."
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            MicroLabel("VERIFY & CONTINUE", color = if (ready) Palette.Butter else Palette.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.3.sp)
                        }
                        MicroLabel("CHANGE PHONE NUMBER", color = Palette.InkSecondary, modifier = Modifier.clickable { step = ProfileStep.PHONE; otp = "" })
                    }

                    ProfileStep.DETAILS -> {
                        Text("Number verified. Add your details to finish creating your profile.", fontSize = 14.sp, color = Palette.InkSecondary)
                        UnderlineInput("FULL NAME", "Your name", name, { name = it }, KeyboardCapitalization.Words)
                        UnderlineInput("EMAIL (OPTIONAL)", "you@example.com", email, { email = it }, KeyboardCapitalization.None, KeyboardType.Email)
                        val canFinish = name.trim().isNotEmpty()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(if (canFinish) Palette.Ink else Palette.CanvasSubtle)
                                .clickable(enabled = canFinish) { onSaveProfile(countryCode, phone, name.trim(), email.trim()) },
                            contentAlignment = Alignment.Center
                        ) {
                            MicroLabel("CREATE PROFILE", color = if (canFinish) Palette.Butter else Palette.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.3.sp)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteAlert) {
        AlertDialog(
            onDismissRequest = { showDeleteAlert = false },
            title = { Text("Delete account?") },
            text = { Text("This will permanently delete your profile, categories, expenses, and recurring bills from this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { showDeleteAlert = false; onDeleteAccount() }) {
                    Text("Delete Account", color = Palette.DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAlert = false }) { Text("Cancel", color = Palette.Ink) }
            }
        )
    }
}

@Composable
private fun UnderlineInput(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    capitalization: KeyboardCapitalization,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MicroLabel(label, color = Palette.InkSecondary)
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            if (value.isEmpty()) Text(placeholder, fontSize = 18.sp, color = Palette.Ink.copy(alpha = 0.35f))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = capitalization, keyboardType = keyboardType),
                textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Palette.Ink),
                cursorBrush = SolidColor(Palette.Ink),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
    }
}
