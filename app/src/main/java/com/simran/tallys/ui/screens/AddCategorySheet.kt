package com.simran.tallys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeCloseButton
import com.simran.tallys.util.MoneyFormat

@Composable
fun AddCategorySheet(
    state: TallysUiState,
    onDismiss: () -> Unit,
    onSave: (ExpenseCategory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(Palette.BandOptions.first().hex) }
    var selectedCurrency by remember { mutableStateOf("") } // "" = default
    var selectedParentId by remember { mutableStateOf<String?>(null) }
    var showingAllCurrencies by remember { mutableStateOf(false) }

    val selectedParent = selectedParentId?.let { state.categoriesById[it] }
    val previewIconKey = SmartIconMatcher.iconKeyFor(name, if (selectedParent == null) "tag" else "circle.grid.2x2")
    val canCreate = name.trim().isNotEmpty()

    val quickCurrencies = remember(state.defaultCurrency, selectedCurrency) {
        buildList {
            if (state.defaultCurrency != "USD") MoneyFormat.option("USD")?.let { add(it) }
            if (selectedCurrency.isNotEmpty() && selectedCurrency != state.defaultCurrency && none { it.code == selectedCurrency }) {
                MoneyFormat.option(selectedCurrency)?.let { add(it) }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Palette.Canvas)
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NativeCloseButton(tint = Palette.Ink, onClick = onDismiss)
                MicroLabel("NEW CATEGORY", color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.size(36.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Inline name with live offline auto-icon preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(selectedParent?.color ?: Palette.colorFromHex(selectedHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            SmartIconMatcher.vectorFor(previewIconKey),
                            null,
                            tint = Palette.LightInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            if (name.isEmpty()) {
                                Text(
                                    if (selectedParent == null) "e.g. Bali Expenses, Goa" else "e.g. Bills, Food",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Palette.Ink.copy(alpha = 0.35f)
                                )
                            }
                            BasicTextField(
                                value = name,
                                onValueChange = { name = it },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Palette.Ink),
                                cursorBrush = SolidColor(Palette.Ink),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
                    }
                }

                // Place inside chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MicroLabel("PLACE INSIDE", color = Palette.InkMuted, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InlineChip("TOP LEVEL", selectedParentId == null) { selectedParentId = null }
                        state.topLevelCategories.forEach { cat ->
                            InlineChip(cat.uppercaseName, selectedParentId == cat.id) { selectedParentId = cat.id }
                        }
                    }
                }

                if (selectedParent == null) {
                    // Minimal currency strip: DEFAULT + USD + selected custom + MORE...
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MicroLabel("CATEGORY CURRENCY", color = Palette.InkMuted, fontSize = 9.sp)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            InlineChip("DEFAULT (${state.defaultCurrency})", selectedCurrency.isEmpty()) { selectedCurrency = "" }
                            quickCurrencies.forEach { cur ->
                                InlineChip("${cur.trimmedSymbol} ${cur.code}", selectedCurrency == cur.code) { selectedCurrency = cur.code }
                            }
                            Box(
                                modifier = Modifier
                                    .border(0.75.dp, Palette.Hairline)
                                    .clickable { showingAllCurrencies = true }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                MicroLabel("MORE…", color = Palette.Ink, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Muted color swatches (no yellow, no red)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MicroLabel("COLOR", color = Palette.InkMuted, fontSize = 9.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Palette.BandOptions.forEach { opt ->
                                val selected = selectedHex == opt.hex
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .then(if (selected) Modifier.border(2.dp, Palette.Ink, CircleShape) else Modifier)
                                        .padding(if (selected) 3.dp else 0.dp)
                                        .clip(CircleShape)
                                        .background(Palette.colorFromHex(opt.hex))
                                        .clickable { selectedHex = opt.hex }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Inherits ${selectedParent.name}'s color and currency (${selectedParent.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency)}).",
                        fontSize = 12.sp,
                        color = Palette.InkMuted
                    )
                }
            }

            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(if (canCreate) Palette.Ink else Palette.CanvasSubtle)
                        .clickable(enabled = canCreate) {
                            val trimmed = name.trim()
                            val icon = SmartIconMatcher.iconKeyFor(trimmed, if (selectedParent == null) "tag" else "circle.grid.2x2")
                            val nextOrder = if (selectedParent == null) {
                                (state.topLevelCategories.maxOfOrNull { it.sortOrder } ?: -1) + 1
                            } else {
                                (state.subcategoriesByUsage(selectedParent.id).maxOfOrNull { it.sortOrder } ?: -1) + 1
                            }
                            onSave(
                                ExpenseCategory(
                                    name = trimmed,
                                    colorHex = selectedParent?.colorHex ?: selectedHex,
                                    iconName = icon,
                                    sortOrder = nextOrder,
                                    currencyCode = if (selectedParent == null && selectedCurrency.isNotEmpty()) selectedCurrency else null,
                                    parentId = selectedParent?.id
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MicroLabel(
                        if (selectedParent == null) "CREATE CATEGORY" else "CREATE SUBCATEGORY",
                        color = if (canCreate) Palette.Butter else Palette.InkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }

    if (showingAllCurrencies) {
        Dialog(
            onDismissRequest = { showingAllCurrencies = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            CurrencyPickerScreen(
                title = "Category Currency",
                selectedCode = selectedCurrency,
                allowsInheritDefault = true,
                defaultCode = state.defaultCurrency,
                isModal = true,
                onClose = { showingAllCurrencies = false },
                onSelect = { selectedCurrency = it }
            )
        }
    }
}

@Composable
private fun InlineChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(if (selected) Palette.Ink else Color.Transparent)
            .border(0.75.dp, if (selected) Palette.Ink else Palette.Hairline)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        MicroLabel(
            label,
            color = if (selected) Palette.Butter else Palette.Ink,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
