package com.simran.tallys.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.data.Expense
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.HairlinePlusMark
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.MoneyText
import com.simran.tallys.ui.components.NativeBackButton
import com.simran.tallys.ui.components.UndoToast
import com.simran.tallys.util.DateFormatHelper
import com.simran.tallys.util.MoneyFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryDetailScreen(
    rootCategory: ExpenseCategory?,
    state: TallysUiState,
    showsBackButton: Boolean,
    onBack: () -> Unit,
    onAddExpense: (String?) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onMoveExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onUndoDelete: () -> Unit,
    onManageCategory: (ExpenseCategory) -> Unit
) {
    var activeTopFilterId by remember(rootCategory?.id) { mutableStateOf<String?>(null) }
    var activeSubId by remember(rootCategory?.id) { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    var openRowId by remember(rootCategory?.id) { mutableStateOf<String?>(null) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var restoredId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Automatically close any open swipe row as soon as the user scrolls vertically
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && openRowId != null) {
            openRowId = null
        }
    }

    // Smoothly fade warm butter highlight back to sage canvas after Undo
    LaunchedEffect(restoredId) {
        if (restoredId != null) {
            delay(850L)
            restoredId = null
        }
    }

    val activeTop = remember(rootCategory, activeTopFilterId, state.categories) {
        rootCategory?.let { cat -> cat.parentId?.let { state.categoriesById[it] } ?: cat }
            ?: activeTopFilterId?.let { state.categoriesById[it] }
    }
    val activeSub = remember(activeSubId, state.categories) {
        activeSubId?.let { state.categoriesById[it] }
    }
    val targetAddCatId = activeSub?.id ?: activeTop?.id
    val activeCurrency = targetAddCatId
        ?.let { state.categoriesById[it]?.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency) }
        ?: state.defaultCurrency

    val bandColor = activeTop?.color ?: Palette.Terracotta
    val usesLightInk = activeTop?.prefersLightInk ?: true
    val fg = if (usesLightInk) Palette.LightInk else Palette.Ink
    val fgMuted = if (usesLightInk) Palette.LightInkMuted else Palette.Ink.copy(alpha = 0.62f)

    val filtered = remember(state.expenses, activeTop, activeSub, searchText, state.categories) {
        var list = state.expenses
        if (activeSub != null) {
            list = list.filter { it.categoryId == activeSub.id }
        } else if (activeTop != null) {
            val ids = state.selfAndSubcategoryIds(activeTop)
            list = list.filter { it.categoryId != null && ids.contains(it.categoryId) }
        }
        val q = searchText.trim().lowercase()
        if (q.isNotEmpty()) {
            list = list.filter {
                val title = it.displayTitle(state.categoriesById).lowercase()
                val crumb = it.categoryId?.let { id -> state.categoriesById[id]?.breadcrumb(state.categoriesById) }?.lowercase() ?: ""
                title.contains(q) || crumb.contains(q)
            }
        }
        list
    }

    val totals = remember(filtered, state.categories, activeCurrency) {
        MoneyFormat.groupedTotals(filtered, state.categoriesById, activeCurrency)
    }
    val primaryTotal = totals.firstOrNull { it.first == activeCurrency }?.second ?: 0.0
    val extraTotals = totals.filter { it.first != activeCurrency && it.second > 0.0 }

    val groupedByDay = remember(filtered) {
        filtered.groupBy { it.localDate }
            .entries
            .sortedByDescending { it.key }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact colored rectangular header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bandColor)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showsBackButton) {
                        NativeBackButton(tint = fg, onClick = onBack)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MicroLabel(
                                activeSub?.breadcrumb(state.categoriesById) ?: activeTop?.uppercaseName ?: "ALL EXPENSES",
                                color = fg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            val customCode = activeTop?.currencyCode
                            if (customCode != null && customCode != state.defaultCurrency) {
                                MicroLabel(customCode, color = fg, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MoneyText(
                                amount = primaryTotal,
                                currencyCode = activeCurrency,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = fg,
                                fractionAlpha = 0.48f
                            )
                            MicroLabel(
                                if (filtered.size == 1) "1 ITEM" else "${filtered.size} ITEMS",
                                color = fgMuted,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                    if (activeTop != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .border(0.75.dp, fg.copy(alpha = 0.28f))
                                .clickable { onManageCategory(activeTop) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Tune, "Manage category", tint = fg, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (extraTotals.isNotEmpty()) {
                    val line = extraTotals.joinToString("  ·  ") { MoneyFormat.compact(it.second, it.first) }
                    Text(
                        "+ $line",
                        fontSize = 12.sp,
                        color = fg.copy(alpha = 0.85f),
                        modifier = Modifier.padding(start = 22.dp, bottom = 8.dp)
                    )
                }

                // Filter strip (subcategories sorted by most used OR top-level categories in All view)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 22.dp, end = 22.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (rootCategory == null) {
                        FilterBandChip("ALL", activeTopFilterId == null, usesLightInk, fg) {
                            activeTopFilterId = null; activeSubId = null
                        }
                        state.topLevelCategories.forEach { cat ->
                            FilterBandChip(cat.uppercaseName, activeTopFilterId == cat.id, usesLightInk, fg) {
                                activeTopFilterId = cat.id; activeSubId = null
                            }
                        }
                    } else if (activeTop != null) {
                        FilterBandChip("ALL", activeSubId == null, usesLightInk, fg) { activeSubId = null }
                        state.subcategoriesByUsage(activeTop.id).forEach { sub ->
                            FilterBandChip(sub.uppercaseName, activeSubId == sub.id, usesLightInk, fg) { activeSubId = sub.id }
                        }
                        Box(
                            modifier = Modifier
                                .border(0.75.dp, fg.copy(alpha = 0.42f))
                                .clickable { onManageCategory(activeTop) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            MicroLabel("+ SUB", color = fg, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Slim inline search bar (aligned on 22.dp grid)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Search, null, tint = Palette.InkMuted, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchText.isEmpty()) {
                        Text("Search expenses", fontSize = 14.sp, color = Palette.InkMuted)
                    }
                    BasicTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = Palette.Ink),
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

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    HairlinePlusMark(size = 34.dp, thickness = 1.2.dp, color = Palette.Ink.copy(alpha = 0.38f))
                    Spacer(Modifier.height(14.dp))
                    MicroLabel("NO EXPENSES YET", color = Palette.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap + below to add one.", fontSize = 14.sp, color = Palette.InkMuted)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 86.dp)
                ) {
                    groupedByDay.forEach { (date, itemsForDay) ->
                        val dayGrouped = MoneyFormat.groupedTotals(itemsForDay, state.categoriesById, activeCurrency)
                        val daySummary = dayGrouped.joinToString(" · ") { MoneyFormat.compact(it.second, it.first) }

                        item(key = "hdr_$date") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Palette.Canvas)
                                    .padding(horizontal = 22.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MicroLabel(DateFormatHelper.daySectionTitle(date), color = Palette.InkSecondary, fontWeight = FontWeight.SemiBold)
                                Text(daySummary, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Palette.InkSecondary)
                            }
                        }

                        items(itemsForDay, key = { it.id }) { expense ->
                            val cat = expense.categoryId?.let { state.categoriesById[it] }
                            SwipeRevealExpenseRow(
                                expense = expense,
                                category = cat,
                                categoriesById = state.categoriesById,
                                defaultCurrency = state.defaultCurrency,
                                isOpen = openRowId == expense.id,
                                isDeleting = deletingId == expense.id,
                                isRestored = restoredId == expense.id,
                                onOpenChange = { shouldOpen ->
                                    openRowId = if (shouldOpen) expense.id else if (openRowId == expense.id) null else openRowId
                                },
                                onStartDrag = {
                                    if (openRowId != null && openRowId != expense.id) openRowId = null
                                },
                                onTapRow = {
                                    if (openRowId != null) {
                                        openRowId = null
                                    } else {
                                        onEditExpense(expense)
                                    }
                                },
                                onMoveClick = {
                                    openRowId = null
                                    onMoveExpense(expense)
                                },
                                onDeleteClick = {
                                    openRowId = null
                                    if (deletingId == null) {
                                        scope.launch {
                                            // 1. Let the cell slide cleanly back to its closed state first
                                            delay(210L)
                                            // 2. Then play the red-flash slide-out delete animation
                                            deletingId = expense.id
                                            delay(270L)
                                            onDeleteExpense(expense)
                                            deletingId = null
                                        }
                                    }
                                },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(260),
                                    placementSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
                                    fadeOutSpec = tween(220)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Bottom one-handed row: subtle 5s Undo toast + borderless '+' button
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.undoSnapshot != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    state.undoSnapshot?.let { snap ->
                        UndoToast(
                            snapshot = snap,
                            onUndo = {
                                restoredId = snap.expense.id
                                onUndoDelete()
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clickable { onAddExpense(targetAddCatId) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add expense",
                    tint = Palette.Ink,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterBandChip(
    label: String,
    selected: Boolean,
    usesLightInk: Boolean,
    fg: Color,
    onClick: () -> Unit
) {
    val bg = if (selected) (if (usesLightInk) Palette.Butter else Palette.Ink) else fg.copy(alpha = 0.08f)
    val textColor = if (selected) (if (usesLightInk) Palette.Ink else Palette.Butter) else fg
    Box(
        modifier = Modifier
            .background(bg)
            .then(if (!selected) Modifier.border(0.75.dp, fg.copy(alpha = 0.26f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        MicroLabel(label, color = textColor, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

/**
 * Smooth horizontal swipe-to-reveal row matching iOS swipe actions:
 * - Never deletes or moves accidentally while scrolling vertically.
 * - Swiping left reveals crisp MOVE and DELETE buttons with spring snap.
 * - Tapping DELETE plays a red flash + gentle slide-out before removing.
 * - Undoing springs the row back in with a warm butter highlight that fades away.
 */
@Composable
private fun SwipeRevealExpenseRow(
    expense: Expense,
    category: ExpenseCategory?,
    categoriesById: Map<String, ExpenseCategory>,
    defaultCurrency: String,
    isOpen: Boolean,
    isDeleting: Boolean,
    isRestored: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onStartDrag: () -> Unit,
    onTapRow: () -> Unit,
    onMoveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val actionWidthDp = 74.dp
    val maxRevealPx = with(density) { (actionWidthDp * 2).toPx() }
    val offsetX = remember(expense.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Smoothly snap open or closed whenever `isOpen` changes
    LaunchedEffect(isOpen) {
        val target = if (isOpen) -maxRevealPx else 0f
        if (offsetX.value != target) {
            offsetX.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
            )
        }
    }

    val rowBg by animateColorAsState(
        targetValue = when {
            isDeleting -> Palette.DeleteRed.copy(alpha = 0.22f)
            isRestored -> Palette.Butter.copy(alpha = 0.48f)
            else -> Palette.Canvas
        },
        animationSpec = tween(durationMillis = if (isRestored) 260 else 220),
        label = "rowBg"
    )
    val badgeColor by animateColorAsState(
        targetValue = if (isDeleting) Palette.DeleteRed else (category?.color ?: Palette.SlateMid),
        animationSpec = tween(220),
        label = "badgeBg"
    )
    val exitShift by animateDpAsState(
        targetValue = if (isDeleting) (-38).dp else 0.dp,
        animationSpec = tween(260),
        label = "exitShift"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = if (isDeleting) 0.14f else 1f,
        animationSpec = tween(250),
        label = "rowAlpha"
    )

    val draggableState = rememberDraggableState { delta ->
        scope.launch {
            val proposed = offsetX.value + delta
            // Gentle rubber-band past full reveal, no swipe right into empty space
            val clamped = when {
                proposed > 0f -> proposed * 0.12f
                proposed < -maxRevealPx -> -maxRevealPx + (proposed + maxRevealPx) * 0.22f
                else -> proposed
            }
            offsetX.snapTo(clamped)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clipToBounds()
            .background(Palette.Canvas)
    ) {
    // Only render revealed buttons while actively slid open (never during delete or undo)
    if (!isDeleting && !isRestored && offsetX.value < -1f) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .width(actionWidthDp)
                    .fillMaxHeight()
                    .background(Palette.SlateDeep)
                    .clickable(onClick = onMoveClick),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.DriveFileMove,
                    contentDescription = "Move",
                    tint = Palette.LightInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(3.dp))
                MicroLabel("MOVE", color = Palette.LightInk, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }

            Column(
                modifier = Modifier
                    .width(actionWidthDp)
                    .fillMaxHeight()
                    .background(Palette.DeleteRed)
                    .clickable(onClick = onDeleteClick),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    tint = Palette.LightInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(3.dp))
                MicroLabel("DELETE", color = Palette.LightInk, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

        // Foreground expense row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .offset(x = exitShift)
                .alpha(rowAlpha)
                .background(rowBg)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = draggableState,
                    onDragStarted = {
                        onStartDrag()
                    },
                    onDragStopped = { velocity ->
                        val shouldOpen = offsetX.value < -maxRevealPx * 0.42f || velocity < -600f
                        onOpenChange(shouldOpen)
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = if (shouldOpen) -maxRevealPx else 0f,
                                initialVelocity = velocity,
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
                            )
                        }
                    }
                )
                .clickable(onClick = onTapRow)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = SmartIconMatcher.vectorFor(category?.iconName ?: "tag"),
                        contentDescription = null,
                        tint = if (isDeleting || category?.prefersLightInk != false) Palette.LightInk else Palette.Ink,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = expense.displayTitle(categoriesById),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Palette.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        MicroLabel(
                            category?.breadcrumb(categoriesById) ?: "UNCATEGORIZED",
                            color = Palette.InkSecondary,
                            fontSize = 10.sp
                        )
                        if (expense.recurringPaymentId != null) {
                            Icon(Icons.Outlined.Repeat, null, tint = Palette.InkMuted, modifier = Modifier.size(11.dp))
                        }
                        if (!expense.receiptPath.isNullOrBlank()) {
                            Icon(Icons.Outlined.Image, null, tint = Palette.InkMuted, modifier = Modifier.size(11.dp))
                        }
                    }
                }

                MoneyText(
                    amount = expense.amount,
                    currencyCode = expense.effectiveCurrencyCode(categoriesById, defaultCurrency),
                    fontSize = 16.sp,
                    color = if (isDeleting) Palette.DeleteRed else Palette.Ink,
                    fractionAlpha = 0.36f
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 68.dp)
                    .height(0.75.dp)
                    .background(Palette.Hairline)
            )
        }
    }
}
