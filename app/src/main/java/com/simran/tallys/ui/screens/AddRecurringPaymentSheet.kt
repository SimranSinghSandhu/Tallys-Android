package com.simran.tallys.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.RecurringPayment
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeCloseButton
import com.simran.tallys.util.DateFormatHelper
import com.simran.tallys.util.MoneyFormat
import java.util.Calendar
import java.util.UUID

@Composable
fun AddRecurringPaymentSheet(
    state: TallysUiState,
    paymentToEdit: RecurringPayment?,
    onDismiss: () -> Unit,
    onSave: (RecurringPayment) -> Unit,
    onDelete: (String) -> Unit,
    onCreateCategory: (ExpenseCategory) -> Unit
) {
    val context = LocalContext.current
    val isEditing = paymentToEdit != null

    var amountText by remember(paymentToEdit?.id) {
        mutableStateOf(
            paymentToEdit?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString()
                else String.format("%.2f", it.amount)
            } ?: ""
        )
    }
    var titleText by remember(paymentToEdit?.id) { mutableStateOf(paymentToEdit?.title ?: "") }
    var startMillis by remember(paymentToEdit?.id) { mutableStateOf(paymentToEdit?.startDateMillis ?: System.currentTimeMillis()) }
    var endMillis by remember(paymentToEdit?.id) {
        mutableStateOf(
            paymentToEdit?.endDateMillis
                ?: Calendar.getInstance().apply { add(Calendar.YEAR, 1) }.timeInMillis
        )
    }
    var isActive by remember(paymentToEdit?.id) { mutableStateOf(paymentToEdit?.isActive ?: true) }
    var showingNewCategory by remember { mutableStateOf(false) }

    val initialCat = remember(paymentToEdit?.id, state.categories) {
        paymentToEdit?.categoryId?.let { state.categoriesById[it] } ?: state.topLevelCategories.firstOrNull()
    }
    var selectedParentId by remember(paymentToEdit?.id) { mutableStateOf(initialCat?.parentId ?: initialCat?.id) }
    var selectedSubId by remember(paymentToEdit?.id) { mutableStateOf(if (initialCat?.parentId != null) initialCat.id else null) }

    val activeCatId = selectedSubId ?: selectedParentId
    val activeCategory = activeCatId?.let { state.categoriesById[it] }
    val activeCurrency = activeCategory?.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency) ?: state.defaultCurrency
    val parsedAmount = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val canSave = parsedAmount > 0.0

    val previewPayment = remember(startMillis, endMillis, titleText, parsedAmount) {
        RecurringPayment(title = titleText, amount = parsedAmount, startDateMillis = startMillis, endDateMillis = maxOf(endMillis, startMillis))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(modifier = Modifier.fillMaxSize().background(Palette.Canvas).imePadding()) {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NativeCloseButton(tint = Palette.Ink, onClick = onDismiss)
                        if (paymentToEdit != null) {
                            Text(
                                "DELETE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = Palette.DeleteRed,
                                modifier = Modifier.clickable { onDelete(paymentToEdit.id) }.padding(8.dp)
                            )
                        }
                    }
                    Column {
                        Text(if (isEditing) "Update" else "Add recurring", fontSize = 28.sp, color = Palette.Ink.copy(alpha = 0.42f))
                        Text("Loan or Bill", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                    }
                }

                // Butter block
                Column(
                    modifier = Modifier.fillMaxWidth().background(Palette.Butter).padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroLabel("AMOUNT", color = Palette.Ink.copy(alpha = 0.6f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                MoneyFormat.symbol(activeCurrency),
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Medium,
                                color = Palette.Ink.copy(alpha = if (parsedAmount > 0) 1f else 0.35f)
                            )
                            Box(Modifier.weight(1f)) {
                                if (amountText.isEmpty()) Text("0", fontSize = 44.sp, fontWeight = FontWeight.Medium, color = Palette.Ink.copy(alpha = 0.28f))
                                BasicTextField(
                                    value = amountText,
                                    onValueChange = { raw ->
                                        amountText = raw.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.Medium, color = Palette.Ink, fontFeatureSettings = "tnum"),
                                    cursorBrush = SolidColor(Palette.Ink),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Ink.copy(alpha = 0.18f)))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroLabel("NAME", color = Palette.Ink.copy(alpha = 0.6f))
                        Box(Modifier.fillMaxWidth()) {
                            if (titleText.isEmpty()) Text("e.g. Car Loan EMI, Rent, Netflix", fontSize = 19.sp, color = Palette.Ink.copy(alpha = 0.35f))
                            BasicTextField(
                                value = titleText,
                                onValueChange = { titleText = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Palette.Ink),
                                cursorBrush = SolidColor(Palette.Ink),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Start Date & End Date rows (full date with year)
                DatePickerRow("START DATE", startMillis) {
                    val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
                    DatePickerDialog(context, { _, y, m, d ->
                        val picked = Calendar.getInstance().apply { set(y, m, d, 9, 0, 0) }.timeInMillis
                        startMillis = picked
                        if (endMillis < picked) endMillis = picked
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                }
                DatePickerRow("END DATE", endMillis) {
                    val cal = Calendar.getInstance().apply { timeInMillis = endMillis }
                    DatePickerDialog(context, { _, y, m, d ->
                        val picked = Calendar.getInstance().apply { set(y, m, d, 9, 0, 0) }.timeInMillis
                        if (picked >= startMillis) endMillis = picked
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
                        datePicker.minDate = startMillis
                    }.show()
                }

                // Schedule summary
                Row(
                    modifier = Modifier.fillMaxWidth().background(Palette.CanvasSubtle.copy(alpha = 0.45f)).padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Repeat, null, tint = Palette.InkSecondary, modifier = Modifier.size(14.dp))
                    val count = previewPayment.totalScheduledPayments
                    Text(
                        "Adds on the ${previewPayment.ordinalBillingDay} of every month · ${if (count == 1) "1 payment" else "$count payments"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Palette.InkSecondary
                    )
                }
                Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))

                if (isEditing) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MicroLabel("STATUS", color = Palette.InkSecondary)
                            Text(if (isActive) "Active · auto-adds when due" else "Paused · won't add new entries", fontSize = 13.sp, color = Palette.InkMuted)
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = Palette.Plum, checkedThumbColor = Palette.LightInk)
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                }

                // Category Grid
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        MicroLabel("CATEGORY", color = Palette.InkSecondary)
                        activeCategory?.let { MicroLabel(it.breadcrumb(state.categoriesById), color = Palette.Ink, fontWeight = FontWeight.SemiBold) }
                    }
                    val rows = (state.topLevelCategories + null).chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        rows.forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                pair.forEach { cat ->
                                    if (cat == null) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(56.dp)
                                                .background(Palette.CanvasSubtle.copy(alpha = 0.55f))
                                                .border(0.75.dp, Palette.Hairline)
                                                .clickable { showingNewCategory = true }
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, null, tint = Palette.Ink, modifier = Modifier.size(16.dp))
                                            MicroLabel("NEW CATEGORY", color = Palette.Ink, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        val selected = selectedParentId == cat.id
                                        val bg = if (selected) Palette.Ink else cat.color
                                        val fg = if (selected) Palette.Butter else (if (cat.prefersLightInk) Palette.LightInk else Palette.Ink)
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(56.dp)
                                                .background(bg)
                                                .clickable { if (selectedParentId != cat.id) { selectedParentId = cat.id; selectedSubId = null } }
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(SmartIconMatcher.vectorFor(cat.iconName), null, tint = fg, modifier = Modifier.size(16.dp))
                                            Text(cat.uppercaseName, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            if (selected) Icon(Icons.Outlined.Check, null, tint = Palette.Butter, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    selectedParentId?.let { parentId ->
                        val subs = state.subcategoriesByUsage(parentId)
                        if (subs.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 22.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RecSubChip("GENERAL", selectedSubId == null) { selectedSubId = null }
                                subs.forEach { sub ->
                                    RecSubChip(sub.uppercaseName, selectedSubId == sub.id) { selectedSubId = sub.id }
                                }
                            }
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
            Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(if (canSave) Palette.Ink else Palette.CanvasSubtle)
                        .clickable(enabled = canSave) {
                            onSave(
                                RecurringPayment(
                                    id = paymentToEdit?.id ?: UUID.randomUUID().toString(),
                                    title = titleText.trim(),
                                    amount = parsedAmount,
                                    startDateMillis = startMillis,
                                    endDateMillis = maxOf(endMillis, startMillis),
                                    isActive = isActive,
                                    categoryId = activeCatId,
                                    processedMonthKeys = paymentToEdit?.processedMonthKeys ?: emptyList(),
                                    createdAtMillis = paymentToEdit?.createdAtMillis ?: System.currentTimeMillis()
                                )
                            )
                        }
                        .padding(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MicroLabel(
                        if (isEditing) "SAVE CHANGES" else "SAVE RECURRING",
                        color = if (canSave) Palette.Butter else Palette.InkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.3.sp
                    )
                    if (parsedAmount > 0) {
                        Text(MoneyFormat.compact(parsedAmount, activeCurrency), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Palette.Butter)
                    } else {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = Palette.InkMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showingNewCategory) {
        AddCategorySheet(
            state = state,
            onDismiss = { showingNewCategory = false },
            onSave = { cat ->
                onCreateCategory(cat)
                if (cat.parentId != null) { selectedParentId = cat.parentId; selectedSubId = cat.id }
                else { selectedParentId = cat.id; selectedSubId = null }
                showingNewCategory = false
            }
        )
    }
}

@Composable
private fun DatePickerRow(label: String, millis: Long, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MicroLabel(label, color = Palette.InkSecondary)
                Text(DateFormatHelper.formatFullDate(millis), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Palette.Ink)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MicroLabel("CHANGE", color = Palette.Ink, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Outlined.CalendarToday, null, tint = Palette.Ink, modifier = Modifier.size(14.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
    }
}

@Composable
private fun RecSubChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(if (selected) Palette.Ink else Color.Transparent)
            .border(0.75.dp, if (selected) Palette.Ink else Palette.Hairline)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        MicroLabel(label, color = if (selected) Palette.Butter else Palette.Ink, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}
