package com.simran.tallys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun ManageCategorySheet(
    category: ExpenseCategory,
    state: TallysUiState,
    onDismiss: () -> Unit,
    onUpdateCategory: (ExpenseCategory) -> Unit,
    onAddSubcategory: (ExpenseCategory) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var nameInput by remember(category.id) { mutableStateOf(category.name) }
    var selectedCurrency by remember(category.id) { mutableStateOf(category.currencyCode ?: "") }
    var newSubName by remember { mutableStateOf("") }
    var showingCurrencyPicker by remember { mutableStateOf(false) }
    var pendingDeleteSub by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showDeleteParent by remember { mutableStateOf(false) }

    val subs = remember(state.categories, category.id) {
        state.categories.filter { it.parentId == category.id }.sortedBy { it.sortOrder }
    }

    val currencyText = remember(selectedCurrency, state.defaultCurrency) {
        if (selectedCurrency.isEmpty()) "Default (${state.defaultCurrency})"
        else MoneyFormat.option(selectedCurrency)?.let { "${it.code} · ${it.trimmedSymbol} ${it.name}" } ?: selectedCurrency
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
                MicroLabel("MANAGE CATEGORY", color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "DONE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = Palette.Ink,
                    modifier = Modifier.clickable {
                        val trimmed = nameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdateCategory(
                                category.copy(
                                    name = trimmed,
                                    currencyCode = selectedCurrency.ifEmpty { null }
                                )
                            )
                        }
                        onDismiss()
                    }.padding(6.dp)
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Palette.Butter)
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MicroLabel("CATEGORY NAME", color = Palette.Ink.copy(alpha = 0.65f))
                        BasicTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink),
                            cursorBrush = SolidColor(Palette.Ink),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showingCurrencyPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                MicroLabel("CURRENCY", color = Palette.InkSecondary)
                                Text(currencyText, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Palette.Ink)
                                Text("Search all world currencies", fontSize = 12.sp, color = Palette.InkMuted)
                            }
                            Icon(Icons.Outlined.ChevronRight, null, tint = Palette.InkMuted, modifier = Modifier.size(18.dp))
                        }
                        Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                    }
                }

                if (category.isTopLevel) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MicroLabel("SUBCATEGORIES", color = Palette.InkSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                        if (newSubName.isEmpty()) Text("e.g. Bills, Food, Stay", fontSize = 15.sp, color = Palette.InkMuted)
                                        BasicTextField(
                                            value = newSubName,
                                            onValueChange = { newSubName = it },
                                            singleLine = true,
                                            textStyle = TextStyle(fontSize = 16.sp, color = Palette.Ink),
                                            cursorBrush = SolidColor(Palette.Ink),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
                                }
                                val canAdd = newSubName.trim().isNotEmpty()
                                Box(
                                    modifier = Modifier
                                        .background(if (canAdd) Palette.Ink else Palette.CanvasSubtle)
                                        .clickable(enabled = canAdd) {
                                            val trimmed = newSubName.trim()
                                            val icon = SmartIconMatcher.iconKeyFor(trimmed, "circle.grid.2x2")
                                            val nextOrder = (subs.maxOfOrNull { it.sortOrder } ?: -1) + 1
                                            onAddSubcategory(
                                                ExpenseCategory(
                                                    name = trimmed,
                                                    colorHex = category.colorHex,
                                                    iconName = icon,
                                                    sortOrder = nextOrder,
                                                    currencyCode = null,
                                                    parentId = category.id
                                                )
                                            )
                                            newSubName = ""
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    MicroLabel("ADD", color = if (canAdd) Palette.Butter else Palette.InkMuted, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (subs.isEmpty()) {
                        item {
                            Text(
                                "No subcategories yet. Add one above to organize inside ${category.name}.",
                                fontSize = 13.sp,
                                color = Palette.InkMuted,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                        }
                    } else {
                        items(subs, key = { it.id }) { sub ->
                            val count = state.expenseCountFor(sub.id)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(SmartIconMatcher.vectorFor(sub.iconName), null, tint = Palette.InkSecondary, modifier = Modifier.size(16.dp))
                                    Text(sub.uppercaseName, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp, color = Palette.Ink, modifier = Modifier.weight(1f))
                                    MicroLabel(if (count == 1) "1 ENTRY" else "$count ENTRIES", color = Palette.InkMuted)
                                    Icon(
                                        Icons.Outlined.Delete,
                                        "Delete subcategory",
                                        tint = Palette.DeleteRed.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp).clickable {
                                            if (count == 0) onDeleteCategory(sub.id) else pendingDeleteSub = sub
                                        }
                                    )
                                }
                                Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDeleteParent = true }
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Delete \"${category.name}\"", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Palette.DeleteRed)
                        Icon(Icons.Outlined.Delete, null, tint = Palette.DeleteRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showingCurrencyPicker) {
        Dialog(
            onDismissRequest = { showingCurrencyPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            CurrencyPickerScreen(
                title = "${category.name} Currency",
                selectedCode = selectedCurrency,
                allowsInheritDefault = true,
                defaultCode = state.defaultCurrency,
                isModal = true,
                onClose = { showingCurrencyPicker = false },
                onSelect = { code ->
                    selectedCurrency = code
                    onUpdateCategory(category.copy(currencyCode = code.ifEmpty { null }))
                }
            )
        }
    }

    pendingDeleteSub?.let { sub ->
        val count = state.expenseCountFor(sub.id)
        AlertDialog(
            onDismissRequest = { pendingDeleteSub = null },
            title = { Text("Delete \"${sub.name}\"?") },
            text = {
                Text(
                    if (count == 1) "1 entry inside this subcategory will also be deleted. This cannot be undone."
                    else "All $count entries inside this subcategory will also be deleted. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = { onDeleteCategory(sub.id); pendingDeleteSub = null }) {
                    Text("Delete", color = Palette.DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSub = null }) { Text("Cancel", color = Palette.Ink) }
            }
        )
    }

    if (showDeleteParent) {
        val entryCount = state.recursiveExpenseCount(category)
        val subCount = subs.size
        AlertDialog(
            onDismissRequest = { showDeleteParent = false },
            title = { Text("Delete \"${category.name}\"?") },
            text = {
                Text(
                    when {
                        entryCount > 0 && subCount > 0 -> "This will also delete $entryCount entries and $subCount subcategories inside \"${category.name}\". This cannot be undone."
                        entryCount > 0 -> "This will also delete all $entryCount entries inside \"${category.name}\". This cannot be undone."
                        subCount > 0 -> "This will also delete $subCount subcategories inside \"${category.name}\". This cannot be undone."
                        else -> "This category is empty and will be removed."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showDeleteParent = false; onDeleteCategory(category.id) }) {
                    Text("Delete", color = Palette.DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteParent = false }) { Text("Cancel", color = Palette.Ink) }
            }
        )
    }
}
