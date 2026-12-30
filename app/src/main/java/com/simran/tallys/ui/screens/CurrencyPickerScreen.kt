package com.simran.tallys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.theme.Palette
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeBackButton
import com.simran.tallys.ui.components.NativeCloseButton
import com.simran.tallys.util.MoneyFormat

@Composable
fun CurrencyPickerScreen(
    title: String,
    selectedCode: String,
    allowsInheritDefault: Boolean,
    defaultCode: String,
    isModal: Boolean,
    showsBackButton: Boolean = true,
    onClose: () -> Unit,
    onSelect: (String) -> Unit
) {
    var searchText by remember { mutableStateOf("") }

    val filtered = remember(searchText) {
        val q = searchText.trim().lowercase()
        if (q.isEmpty()) MoneyFormat.allCurrencies
        else MoneyFormat.allCurrencies.filter { it.searchText.contains(q) }
    }

    val currentText = remember(selectedCode, allowsInheritDefault, defaultCode) {
        if (allowsInheritDefault && selectedCode.isEmpty()) "Default ($defaultCode)"
        else MoneyFormat.option(selectedCode)?.let { "${it.code} · ${it.trimmedSymbol} ${it.name}" } ?: selectedCode
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.SlateMid)
                .statusBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isModal) {
                    NativeCloseButton(tint = Palette.LightInk, onClick = onClose)
                } else if (showsBackButton) {
                    NativeBackButton(tint = Palette.LightInk, onClick = onClose)
                } else {
                    Spacer(Modifier.size(34.dp))
                }
                MicroLabel("${MoneyFormat.allCurrencies.size} CURRENCIES", color = Palette.LightInkMuted)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MicroLabel(title.uppercase(), color = Palette.LightInkMuted)
                Text(
                    text = currentText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Palette.LightInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Search, null, tint = Palette.InkMuted, modifier = Modifier.size(16.dp))
            Box(Modifier.weight(1f)) {
                if (searchText.isEmpty()) {
                    Text("Search currency or code (e.g. IDR, Euro)", fontSize = 14.sp, color = Palette.InkMuted)
                }
                BasicTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, color = Palette.Ink),
                    cursorBrush = SolidColor(Palette.Ink),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchText.isNotEmpty()) {
                Icon(
                    Icons.Outlined.Cancel,
                    "Clear",
                    tint = Palette.InkMuted,
                    modifier = Modifier.size(16.dp).clickable { searchText = "" }
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))

        LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            if (allowsInheritDefault && searchText.isBlank()) {
                val isSelected = selectedCode.isEmpty()
                item(key = "inherit_default") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) Palette.Butter.copy(alpha = 0.45f) else Palette.Canvas)
                            .clickable { onSelect(""); onClose() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MicroLabel("DEFAULT ($defaultCode)", color = Palette.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("Follow the app default currency", fontSize = 12.sp, color = Palette.InkMuted)
                            }
                            if (isSelected) Icon(Icons.Outlined.Check, null, tint = Palette.Ink, modifier = Modifier.size(18.dp))
                        }
                        Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                    }
                }
            }

            items(filtered, key = { it.code }) { cur ->
                val isSelected = selectedCode == cur.code
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) Palette.Butter.copy(alpha = 0.45f) else Palette.Canvas)
                        .clickable { onSelect(cur.code); onClose() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(cur.code, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, modifier = Modifier.width(44.dp))
                        Text(cur.name, fontSize = 15.sp, color = Palette.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(cur.trimmedSymbol, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Palette.InkSecondary)
                        if (isSelected) Icon(Icons.Outlined.Check, null, tint = Palette.Ink, modifier = Modifier.size(18.dp))
                    }
                    Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                }
            }
        }
    }
}
