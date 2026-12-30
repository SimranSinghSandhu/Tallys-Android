package com.simran.tallys.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.simran.tallys.data.Expense
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeCloseButton
import com.simran.tallys.ui.components.ReceiptMediaHelper
import com.simran.tallys.util.DateFormatHelper
import com.simran.tallys.util.MoneyFormat
import java.io.File
import java.util.Calendar

@Composable
fun AddExpenseSheet(
    state: TallysUiState,
    preselectedCategoryId: String?,
    expenseToEdit: Expense?,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    onDelete: (String) -> Unit,
    onCreateCategory: (ExpenseCategory) -> Unit
) {
    val context = LocalContext.current
    val isEditing = expenseToEdit != null

    var amountText by remember(expenseToEdit?.id) {
        mutableStateOf(
            expenseToEdit?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString()
                else String.format("%.2f", it.amount)
            } ?: ""
        )
    }
    var titleText by remember(expenseToEdit?.id) { mutableStateOf(expenseToEdit?.title ?: "") }
    var dateMillis by remember(expenseToEdit?.id) { mutableStateOf(expenseToEdit?.dateMillis ?: System.currentTimeMillis()) }
    var isDateEdited by remember(expenseToEdit?.id) { mutableStateOf(expenseToEdit != null) }
    var receiptPath by remember(expenseToEdit?.id) { mutableStateOf(expenseToEdit?.receiptPath) }
    var showingPreview by remember { mutableStateOf(false) }
    var showingNewCategory by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val initialCat = remember(preselectedCategoryId, expenseToEdit?.id, state.categories) {
        val id = expenseToEdit?.categoryId ?: preselectedCategoryId
        id?.let { state.categoriesById[it] } ?: state.topLevelCategories.firstOrNull()
    }
    var selectedParentId by remember(expenseToEdit?.id) {
        mutableStateOf(initialCat?.parentId ?: initialCat?.id)
    }
    var selectedSubId by remember(expenseToEdit?.id) {
        mutableStateOf(if (initialCat?.parentId != null) initialCat.id else null)
    }

    val activeCatId = selectedSubId ?: selectedParentId
    val activeCategory = activeCatId?.let { state.categoriesById[it] }
    val activeCurrency = activeCategory?.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency) ?: state.defaultCurrency
    val parsedAmount = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val canSave = parsedAmount > 0.0

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            pendingCameraUri?.let { uri ->
                ReceiptMediaHelper.saveCompressedReceipt(context, uri)?.let { path ->
                    receiptPath = path
                }
            }
        }
        pendingCameraFile?.delete()
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ReceiptMediaHelper.saveCompressedReceipt(context, uri)?.let { path ->
                receiptPath = path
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Modal Header (X only, no back button)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NativeCloseButton(tint = Palette.Ink, onClick = onDismiss)
                        if (expenseToEdit != null) {
                            Text(
                                text = "DELETE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = Palette.DeleteRed,
                                modifier = Modifier
                                    .clickable { onDelete(expenseToEdit.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = if (isEditing) "Update your" else "Add your",
                            fontSize = 28.sp,
                            color = Palette.Ink.copy(alpha = 0.42f)
                        )
                        Text(
                            text = "Expense",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Palette.Ink
                        )
                    }
                }

                // Butter Amount + Name Block
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Palette.Butter)
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MicroLabel("AMOUNT", color = Palette.Ink.copy(alpha = 0.6f))
                            if (activeCurrency != state.defaultCurrency) {
                                MicroLabel(activeCurrency, color = Palette.Ink, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = MoneyFormat.symbol(activeCurrency),
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Medium,
                                color = Palette.Ink.copy(alpha = if (parsedAmount > 0) 1f else 0.35f)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (amountText.isEmpty()) {
                                    Text("0", fontSize = 44.sp, fontWeight = FontWeight.Medium, color = Palette.Ink.copy(alpha = 0.28f))
                                }
                                BasicTextField(
                                    value = amountText,
                                    onValueChange = { raw ->
                                        val clean = sanitizeAmount(raw, MoneyFormat.isZeroDecimal(activeCurrency))
                                        amountText = clean
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (MoneyFormat.isZeroDecimal(activeCurrency)) KeyboardType.Number else KeyboardType.Decimal
                                    ),
                                    textStyle = TextStyle(
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Palette.Ink,
                                        fontFeatureSettings = "tnum"
                                    ),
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
                            if (titleText.isEmpty()) {
                                Text(
                                    text = activeCategory?.let { "e.g. ${it.name}" } ?: "What was it for?",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Palette.Ink.copy(alpha = 0.35f)
                                )
                            }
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

                // Auto Date & Time + Quiet Camera / Gallery Icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        TimePickerDialog(
                                            context,
                                            { _, h, min ->
                                                val chosen = Calendar.getInstance().apply {
                                                    set(y, m, d, h, min, 0)
                                                }
                                                dateMillis = chosen.timeInMillis
                                                isDateEdited = true
                                            },
                                            cal.get(Calendar.HOUR_OF_DAY),
                                            cal.get(Calendar.MINUTE),
                                            false
                                        ).show()
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MicroLabel("DATE & TIME", color = Palette.InkSecondary)
                            MicroLabel(
                                if (isDateEdited) "EDITED" else "AUTO",
                                color = if (isDateEdited) Palette.DeleteRed else Palette.InkSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(DateFormatHelper.entrySummary(dateMillis), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Palette.Ink)
                    }

                    // Receipt thumbnail preview + remove
                    val bmp = remember(receiptPath) { ReceiptMediaHelper.loadBitmap(receiptPath) }
                    if (bmp != null) {
                        Box(modifier = Modifier.size(40.dp)) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Receipt",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .align(Alignment.BottomStart)
                                    .border(0.75.dp, Palette.Hairline)
                                    .clickable { showingPreview = true }
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Palette.Ink)
                                    .clickable { receiptPath = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Close, "Remove", tint = Palette.LightInk, modifier = Modifier.size(10.dp))
                            }
                        }
                    }

                    // Camera button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .border(0.75.dp, Palette.Hairline)
                            .clickable {
                                val (uri, file) = ReceiptMediaHelper.createTempCameraUri(context)
                                pendingCameraUri = uri
                                pendingCameraFile = file
                                cameraLauncher.launch(uri)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, "Camera", tint = Palette.InkSecondary, modifier = Modifier.size(17.dp))
                    }

                    // Gallery button (no popup!)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .border(0.75.dp, Palette.Hairline)
                            .clickable {
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, "Gallery", tint = Palette.InkSecondary, modifier = Modifier.size(17.dp))
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))

                // Category Grid + +NEW CATEGORY
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MicroLabel("CATEGORY", color = Palette.InkSecondary)
                        MicroLabel(
                            activeCategory?.breadcrumb(state.categoriesById) ?: "TAP TO PICK",
                            color = if (activeCategory != null) Palette.Ink else Palette.InkMuted,
                            fontWeight = if (activeCategory != null) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }

                    val gridItems = state.topLevelCategories
                    val rows = (gridItems + null).chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                pair.forEach { cat ->
                                    if (cat == null) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .background(Palette.CanvasSubtle.copy(alpha = 0.55f))
                                                .border(0.75.dp, Palette.Hairline)
                                                .clickable { showingNewCategory = true }
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, null, tint = Palette.Ink, modifier = Modifier.size(16.dp))
                                            MicroLabel("NEW CATEGORY", color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        val isSelected = selectedParentId == cat.id
                                        val bg = if (isSelected) Palette.Ink else cat.color
                                        val fg = if (isSelected) Palette.Butter else (if (cat.prefersLightInk) Palette.LightInk else Palette.Ink)
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .background(bg)
                                                .clickable {
                                                    if (selectedParentId != cat.id) {
                                                        selectedParentId = cat.id
                                                        selectedSubId = null
                                                    }
                                                }
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(SmartIconMatcher.vectorFor(cat.iconName), null, tint = fg, modifier = Modifier.size(16.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    cat.uppercaseName,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                    letterSpacing = 1.sp,
                                                    color = fg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (cat.currencyCode != null && cat.currencyCode != state.defaultCurrency) {
                                                    MicroLabel(cat.currencyCode, color = fg.copy(alpha = 0.72f), fontSize = 8.sp)
                                                }
                                            }
                                            if (isSelected) Icon(Icons.Outlined.Check, null, tint = Palette.Butter, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    // Optional subcategories sorted by most used!
                    selectedParentId?.let { parentId ->
                        val subs = state.subcategoriesByUsage(parentId)
                        val parent = state.categoriesById[parentId]
                        if (subs.isNotEmpty() && parent != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MicroLabel("SUBCATEGORY (OPTIONAL)", modifier = Modifier.padding(horizontal = 22.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 22.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SubChip("GENERAL", parent.iconName, selectedSubId == null) { selectedSubId = null }
                                    subs.forEach { sub ->
                                        SubChip(sub.uppercaseName, sub.iconName, selectedSubId == sub.id) { selectedSubId = sub.id }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Save Bar
            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.Canvas)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(if (canSave) Palette.Ink else Palette.CanvasSubtle)
                        .clickable(enabled = canSave) {
                            val exp = Expense(
                                id = expenseToEdit?.id ?: java.util.UUID.randomUUID().toString(),
                                title = titleText.trim(),
                                amount = parsedAmount,
                                dateMillis = dateMillis,
                                categoryId = activeCatId,
                                createdAtMillis = expenseToEdit?.createdAtMillis ?: System.currentTimeMillis(),
                                receiptPath = receiptPath,
                                recurringPaymentId = expenseToEdit?.recurringPaymentId
                            )
                            onSave(exp)
                        }
                        .padding(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MicroLabel(
                        if (isEditing) "SAVE CHANGES" else "SAVE EXPENSE",
                        color = if (canSave) Palette.Butter else Palette.InkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.3.sp
                    )
                    if (parsedAmount > 0) {
                        Text(
                            MoneyFormat.compact(parsedAmount, activeCurrency),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Palette.Butter
                        )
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
                if (cat.parentId != null) {
                    selectedParentId = cat.parentId
                    selectedSubId = cat.id
                } else {
                    selectedParentId = cat.id
                    selectedSubId = null
                }
                showingNewCategory = false
            }
        )
    }

    if (showingPreview) {
        val bmp = remember(receiptPath) { ReceiptMediaHelper.loadBitmap(receiptPath) }
        if (bmp != null) {
            Dialog(
                onDismissRequest = { showingPreview = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Receipt preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable { showingPreview = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Close, "Close", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun SubChip(label: String, iconKey: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .background(if (selected) Palette.Ink else Color.Transparent)
            .border(0.75.dp, if (selected) Palette.Ink else Palette.Hairline)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            SmartIconMatcher.vectorFor(iconKey),
            null,
            tint = if (selected) Palette.Butter else Palette.Ink,
            modifier = Modifier.size(13.dp)
        )
        MicroLabel(label, color = if (selected) Palette.Butter else Palette.Ink, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

private fun sanitizeAmount(raw: String, zeroDecimal: Boolean): String {
    val sb = StringBuilder()
    var hasDot = false
    var decimals = 0
    for (ch in raw) {
        if (ch.isDigit()) {
            if (hasDot) {
                if (decimals < 2) { sb.append(ch); decimals++ }
            } else if (sb.length < 11) {
                sb.append(ch)
            }
        } else if ((ch == '.' || ch == ',') && !hasDot && !zeroDecimal) {
            sb.append('.')
            hasDot = true
        }
    }
    return sb.toString()
}
