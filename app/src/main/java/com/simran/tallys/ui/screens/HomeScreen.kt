package com.simran.tallys.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.simran.tallys.data.Expense
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.RecurringPayment
import com.simran.tallys.data.SettingsDestination
import com.simran.tallys.data.TallysRepository
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.CircleArrowBadge
import com.simran.tallys.ui.components.DotGridIcon
import com.simran.tallys.ui.components.HairlinePlusMark
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.MiniTickStripe
import com.simran.tallys.ui.components.MoneyText
import com.simran.tallys.ui.components.SwipeActionItem
import com.simran.tallys.ui.components.SwipeRevealRow
import com.simran.tallys.util.DateFormatHelper
import com.simran.tallys.util.MoneyFormat
import java.time.LocalDate

private sealed class ActivePane {
    data object AllHistory : ActivePane()
    data class Category(val id: String) : ActivePane()
    data class Settings(val dest: SettingsDestination) : ActivePane()
}

@Composable
fun TallysRootScreen(repository: TallysRepository) {
    val state by repository.state.collectAsState()
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 680

    var compactPane by remember { mutableStateOf<ActivePane?>(null) }
    var widePane by remember { mutableStateOf<ActivePane>(ActivePane.AllHistory) }
    var showingDrawer by remember { mutableStateOf(false) }

    // Modal sheets
    var addExpensePreselect by remember { mutableStateOf<String?>(null) }
    var showingAddExpense by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var movingExpense by remember { mutableStateOf<Expense?>(null) }
    var showingAddCategory by remember { mutableStateOf(false) }
    var managingCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showingAddRecurring by remember { mutableStateOf(false) }
    var editingRecurring by remember { mutableStateOf<RecurringPayment?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    // Native Android back button support
    BackHandler(enabled = showingDrawer || (!isWide && compactPane != null)) {
        if (showingDrawer) {
            showingDrawer = false
        } else {
            compactPane = null
        }
    }

    val drawerWidth = minOf((config.screenWidthDp * 0.78f).dp, 320.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Canvas)
    ) {
        if (isWide) {
            // Adaptive two-pane layout for foldables, tablets & wide screens
            Row(modifier = Modifier.fillMaxSize()) {
                HomeListPane(
                    state = state,
                    inWideSplit = true,
                    activePane = widePane,
                    onOpenSettings = { showingDrawer = true },
                    onOpenAllHistory = { widePane = ActivePane.AllHistory },
                    onOpenCategory = { cat -> widePane = ActivePane.Category(cat.id) },
                    onAddExpense = {
                        addExpensePreselect = (widePane as? ActivePane.Category)?.id
                        showingAddExpense = true
                    },
                    onAddCategory = { showingAddCategory = true },
                    onRequestDeleteCategory = { cat ->
                        val count = state.recursiveExpenseCount(cat)
                        val subs = state.subcategoryCount(cat)
                        if (count == 0 && subs == 0) {
                            repository.deleteCategoryCascade(cat.id)
                            if (widePane == ActivePane.Category(cat.id)) {
                                widePane = ActivePane.AllHistory
                            }
                        } else {
                            pendingDeleteCategory = cat
                        }
                    },
                    onReorderCategories = { repository.reorderTopLevelCategories(it) },
                    modifier = Modifier.width((config.screenWidthDp * 0.38f).dp.coerceIn(320.dp, 420.dp))
                )

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(Palette.Hairline)
                )

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    DetailPaneContent(
                        pane = widePane,
                        state = state,
                        repository = repository,
                        showsBackButton = false,
                        onBack = {},
                        onAddExpense = { catId ->
                            addExpensePreselect = catId
                            showingAddExpense = true
                        },
                        onEditExpense = { editingExpense = it },
                        onMoveExpense = { movingExpense = it },
                        onManageCategory = { managingCategory = it },
                        onAddCategory = { showingAddCategory = true },
                        onRequestDeleteCategory = { cat ->
                            if (state.recursiveExpenseCount(cat) == 0 && state.subcategoryCount(cat) == 0) {
                                repository.deleteCategoryCascade(cat.id)
                            } else pendingDeleteCategory = cat
                        },
                        onAddRecurring = { showingAddRecurring = true },
                        onEditRecurring = { editingRecurring = it }
                    )
                }
            }
        } else {
            // Single-pane native horizontal navigation on phones
            AnimatedContent(
                targetState = compactPane,
                transitionSpec = {
                    if (targetState != null && initialState == null) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
                    } else if (targetState == null && initialState != null) {
                        (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                    } else {
                        fadeIn() togetherWith fadeOut()
                    }
                },
                label = "compactNav"
            ) { pane ->
                if (pane == null) {
                    HomeListPane(
                        state = state,
                        inWideSplit = false,
                        activePane = null,
                        onOpenSettings = { showingDrawer = true },
                        onOpenAllHistory = { compactPane = ActivePane.AllHistory },
                        onOpenCategory = { cat -> compactPane = ActivePane.Category(cat.id) },
                        onAddExpense = {
                            addExpensePreselect = null
                            showingAddExpense = true
                        },
                        onAddCategory = { showingAddCategory = true },
                        onRequestDeleteCategory = { cat ->
                            val count = state.recursiveExpenseCount(cat)
                            val subs = state.subcategoryCount(cat)
                            if (count == 0 && subs == 0) {
                                repository.deleteCategoryCascade(cat.id)
                            } else {
                                pendingDeleteCategory = cat
                            }
                        },
                        onReorderCategories = { repository.reorderTopLevelCategories(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    DetailPaneContent(
                        pane = pane,
                        state = state,
                        repository = repository,
                        showsBackButton = true,
                        onBack = { compactPane = null },
                        onAddExpense = { catId ->
                            addExpensePreselect = catId
                            showingAddExpense = true
                        },
                        onEditExpense = { editingExpense = it },
                        onMoveExpense = { movingExpense = it },
                        onManageCategory = { managingCategory = it },
                        onAddCategory = { showingAddCategory = true },
                        onRequestDeleteCategory = { cat ->
                            if (state.recursiveExpenseCount(cat) == 0 && state.subcategoryCount(cat) == 0) {
                                repository.deleteCategoryCascade(cat.id)
                            } else pendingDeleteCategory = cat
                        },
                        onAddRecurring = { showingAddRecurring = true },
                        onEditRecurring = { editingRecurring = it }
                    )
                }
            }
        }

        // Dimmed backdrop for side drawer
        AnimatedVisibility(
            visible = showingDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.zIndex(2f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable { showingDrawer = false }
            )
        }

        // Trailing side-drawer Settings menu
        AnimatedVisibility(
            visible = showingDrawer,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .zIndex(3f)
        ) {
            SettingsDrawer(
                state = state,
                width = drawerWidth,
                onClose = { showingDrawer = false },
                onSelect = { dest ->
                    showingDrawer = false
                    if (isWide) {
                        widePane = ActivePane.Settings(dest)
                    } else {
                        compactPane = ActivePane.Settings(dest)
                    }
                }
            )
        }
    }

    // ---- Modal Sheets ----

    if (showingAddExpense || editingExpense != null) {
        AddExpenseSheet(
            state = state,
            preselectedCategoryId = editingExpense?.categoryId ?: addExpensePreselect,
            expenseToEdit = editingExpense,
            onDismiss = {
                showingAddExpense = false
                editingExpense = null
            },
            onSave = { exp ->
                repository.saveExpense(exp)
                showingAddExpense = false
                editingExpense = null
            },
            onDelete = { id ->
                editingExpense?.let { repository.deleteExpenseWithUndo(it) }
                showingAddExpense = false
                editingExpense = null
            },
            onCreateCategory = { cat ->
                repository.saveCategory(cat)
            }
        )
    }

    if (showingAddCategory) {
        AddCategorySheet(
            state = state,
            onDismiss = { showingAddCategory = false },
            onSave = { cat ->
                repository.saveCategory(cat)
                showingAddCategory = false
            }
        )
    }

    managingCategory?.let { cat ->
        val fresh = state.categoriesById[cat.id] ?: cat
        ManageCategorySheet(
            category = fresh,
            state = state,
            onDismiss = { managingCategory = null },
            onUpdateCategory = { repository.saveCategory(it) },
            onAddSubcategory = { repository.saveCategory(it) },
            onDeleteCategory = { id ->
                repository.deleteCategoryCascade(id)
                managingCategory = null
                if (isWide && widePane == ActivePane.Category(id)) widePane = ActivePane.AllHistory
                if (!isWide && compactPane == ActivePane.Category(id)) compactPane = null
            }
        )
    }

    movingExpense?.let { exp ->
        MoveExpenseSheet(
            expense = exp,
            state = state,
            onDismiss = { movingExpense = null },
            onMove = { targetId ->
                repository.moveExpense(exp, targetId)
                movingExpense = null
            }
        )
    }

    if (showingAddRecurring || editingRecurring != null) {
        AddRecurringPaymentSheet(
            state = state,
            paymentToEdit = editingRecurring,
            onDismiss = {
                showingAddRecurring = false
                editingRecurring = null
            },
            onSave = { rec ->
                repository.saveRecurringPayment(rec)
                showingAddRecurring = false
                editingRecurring = null
            },
            onDelete = { id ->
                repository.deleteRecurringPayment(id)
                showingAddRecurring = false
                editingRecurring = null
            },
            onCreateCategory = { repository.saveCategory(it) }
        )
    }

    pendingDeleteCategory?.let { cat ->
        val entryCount = state.recursiveExpenseCount(cat)
        val subCount = state.subcategoryCount(cat)
        val msg = when {
            entryCount > 0 && subCount > 0 ->
                "All $entryCount entries and $subCount subcategories inside \"${cat.name}\" will also be deleted. This cannot be undone."
            entryCount > 0 ->
                if (entryCount == 1) "1 entry inside \"${cat.name}\" will also be deleted. This cannot be undone."
                else "All $entryCount entries inside \"${cat.name}\" will also be deleted. This cannot be undone."
            else -> "$subCount subcategories inside \"${cat.name}\" will also be deleted."
        }
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = { Text("Delete \"${cat.name}\"?") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = {
                    repository.deleteCategoryCascade(cat.id)
                    if (isWide && widePane == ActivePane.Category(cat.id)) widePane = ActivePane.AllHistory
                    if (!isWide && compactPane == ActivePane.Category(cat.id)) compactPane = null
                    pendingDeleteCategory = null
                }) {
                    Text("Delete", color = Palette.DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategory = null }) {
                    Text("Cancel", color = Palette.Ink)
                }
            }
        )
    }
}

@Composable
private fun DetailPaneContent(
    pane: ActivePane,
    state: TallysUiState,
    repository: TallysRepository,
    showsBackButton: Boolean,
    onBack: () -> Unit,
    onAddExpense: (String?) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onMoveExpense: (Expense) -> Unit,
    onManageCategory: (ExpenseCategory) -> Unit,
    onAddCategory: () -> Unit,
    onRequestDeleteCategory: (ExpenseCategory) -> Unit,
    onAddRecurring: () -> Unit,
    onEditRecurring: (RecurringPayment) -> Unit
) {
    when (pane) {
        ActivePane.AllHistory -> CategoryDetailScreen(
            rootCategory = null,
            state = state,
            showsBackButton = showsBackButton,
            onBack = onBack,
            onAddExpense = onAddExpense,
            onEditExpense = onEditExpense,
            onMoveExpense = onMoveExpense,
            onDeleteExpense = { repository.deleteExpenseWithUndo(it) },
            onUndoDelete = { repository.undoLastDelete() },
            onManageCategory = onManageCategory
        )

        is ActivePane.Category -> {
            val cat = state.categoriesById[pane.id]
            CategoryDetailScreen(
                rootCategory = cat,
                state = state,
                showsBackButton = showsBackButton,
                onBack = onBack,
                onAddExpense = onAddExpense,
                onEditExpense = onEditExpense,
                onMoveExpense = onMoveExpense,
                onDeleteExpense = { repository.deleteExpenseWithUndo(it) },
                onUndoDelete = { repository.undoLastDelete() },
                onManageCategory = onManageCategory
            )
        }

        is ActivePane.Settings -> when (pane.dest) {
            SettingsDestination.PROFILE -> ProfileScreen(
                state = state,
                showsBackButton = showsBackButton,
                onBack = onBack,
                onSaveProfile = { cc, phone, name, email -> repository.saveProfile(cc, phone, name, email) },
                onSignOut = { repository.signOut() },
                onDeleteAccount = {
                    repository.deleteAccount()
                    if (showsBackButton) onBack()
                }
            )

            SettingsDestination.CATEGORIES -> CategoriesSettingsScreen(
                state = state,
                showsBackButton = showsBackButton,
                onBack = onBack,
                onAddCategory = onAddCategory,
                onManageCategory = onManageCategory,
                onDeleteCategory = onRequestDeleteCategory
            )

            SettingsDestination.CURRENCY -> CurrencyPickerScreen(
                title = "Default Currency",
                selectedCode = state.defaultCurrency,
                allowsInheritDefault = false,
                defaultCode = state.defaultCurrency,
                isModal = false,
                showsBackButton = showsBackButton,
                onClose = onBack,
                onSelect = { code ->
                    repository.setDefaultCurrency(code)
                    if (showsBackButton) onBack()
                }
            )

            SettingsDestination.RECURRING -> RecurringPaymentsScreen(
                state = state,
                showsBackButton = showsBackButton,
                onBack = onBack,
                onAdd = onAddRecurring,
                onEdit = onEditRecurring,
                onDelete = { repository.deleteRecurringPayment(it) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeListPane(
    state: TallysUiState,
    inWideSplit: Boolean,
    activePane: ActivePane?,
    onOpenSettings: () -> Unit,
    onOpenAllHistory: () -> Unit,
    onOpenCategory: (ExpenseCategory) -> Unit,
    onAddExpense: () -> Unit,
    onAddCategory: () -> Unit,
    onRequestDeleteCategory: (ExpenseCategory) -> Unit,
    onReorderCategories: (List<ExpenseCategory>) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }
    val monthExpenses = remember(state.expenses) {
        state.expenses.filter {
            val d = it.localDate
            d.year == today.year && d.monthValue == today.monthValue
        }
    }
    val todayExpenses = remember(state.expenses) {
        state.expenses.filter { it.localDate == today }
    }
    val monthTotals = remember(monthExpenses, state.categories, state.defaultCurrency) {
        MoneyFormat.groupedTotals(monthExpenses, state.categoriesById, state.defaultCurrency)
    }
    val todayTotals = remember(todayExpenses, state.categories, state.defaultCurrency) {
        MoneyFormat.groupedTotals(todayExpenses, state.categoriesById, state.defaultCurrency)
    }
    val primaryMonthTotal = monthTotals.firstOrNull { it.first == state.defaultCurrency }?.second ?: 0.0
    val extraMonthTotals = monthTotals.filter { it.first != state.defaultCurrency && it.second > 0.0 }
    val primaryTodayTotal = todayTotals.firstOrNull { it.first == state.defaultCurrency }?.second ?: 0.0
    val extraTodayTotals = todayTotals.filter { it.first != state.defaultCurrency && it.second > 0.0 }

    var categoriesLocal by remember(state.topLevelCategories) { mutableStateOf(state.topLevelCategories) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var openCategoryId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && openCategoryId != null) {
            openCategoryId = null
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxHeight()
            .background(Palette.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Sage Hero (Monthly Spending)
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.Canvas)
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TALLYS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.2.sp,
                        color = Palette.Ink
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        DotGridIcon(color = Palette.Ink)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MicroLabel("${DateFormatHelper.currentMonthTitle()} SPENDING", color = Palette.InkSecondary, fontSize = 11.sp)
                    MoneyText(
                        amount = primaryMonthTotal,
                        currencyCode = state.defaultCurrency,
                        fontSize = if (inWideSplit) 44.sp else 52.sp,
                        color = Palette.Ink,
                        fractionAlpha = 0.34f
                    )
                    if (extraMonthTotals.isNotEmpty()) {
                        val line = extraMonthTotals.joinToString("  ·  ") { MoneyFormat.compact(it.second, it.first) }
                        Text("+ $line", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Palette.InkSecondary)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MicroLabel(
                            if (monthExpenses.size == 1) "1 ENTRY THIS MONTH" else "${monthExpenses.size} ENTRIES THIS MONTH",
                            color = Palette.InkSecondary
                        )
                        Row(
                            modifier = Modifier.clickable(onClick = onOpenAllHistory),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MicroLabel("HISTORY", color = Palette.Ink, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Outlined.NorthEast, null, tint = Palette.Ink, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }

        // 2. Terracotta TODAY Band
        item(key = "today") {
            val isActive = inWideSplit && activePane is ActivePane.AllHistory
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.Terracotta)
                    .clickable(onClick = onOpenAllHistory)
            ) {
                if (isActive) {
                    Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(4.dp).background(Palette.LightInk))
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        MicroLabel("TODAY", color = Palette.LightInk.copy(alpha = 0.9f), fontSize = 11.sp)
                        CircleArrowBadge(color = Palette.LightInk, size = 36.dp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MoneyText(
                                amount = primaryTodayTotal,
                                currencyCode = state.defaultCurrency,
                                fontSize = if (inWideSplit) 32.sp else 36.sp,
                                color = Palette.LightInk,
                                fractionAlpha = 0.45f
                            )
                            if (extraTodayTotals.isNotEmpty()) {
                                val line = extraTodayTotals.joinToString(" · ") { MoneyFormat.compact(it.second, it.first) }
                                Text("+ $line", fontSize = 12.sp, color = Palette.LightInk.copy(alpha = 0.85f))
                            }
                            MicroLabel(
                                if (todayExpenses.size == 1) "1 ENTRY" else "${todayExpenses.size} ENTRIES",
                                color = Palette.LightInkMuted
                            )
                        }
                        MiniTickStripe(count = if (inWideSplit) 10 else 14)
                    }
                }
            }
        }

        // 3. Butter-Yellow Quick Add Band
        item(key = "add") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.Butter)
                    .clickable(onClick = onAddExpense)
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MicroLabel("ADD EXPENSE", color = Palette.Ink.copy(alpha = 0.82f), fontSize = 11.sp)
                    MicroLabel("QUICK ENTRY", color = Palette.Ink.copy(alpha = 0.55f))
                }
                HairlinePlusMark(size = 46.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MicroLabel("NAME · AMOUNT · TAP CATEGORY", color = Palette.Ink.copy(alpha = 0.52f))
                    MicroLabel("NOW", color = Palette.Ink.copy(alpha = 0.82f), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 4. Empty state OR taller Category Bands (swipe to delete + long-press reorder)
        if (categoriesLocal.isEmpty()) {
            item(key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Palette.Canvas)
                        .clickable(onClick = onAddCategory)
                        .padding(horizontal = 22.dp, vertical = 42.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Add, null, tint = Palette.InkSecondary, modifier = Modifier.size(28.dp))
                    MicroLabel("NO CATEGORIES YET", color = Palette.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tap here to create your first category", fontSize = 13.sp, color = Palette.InkMuted)
                }
            }
        } else {
            itemsIndexed(categoriesLocal, key = { _, cat -> cat.id }) { index, category ->
                val catCurrency = category.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency)
                val catIds = state.selfAndSubcategoryIds(category)
                val catMonthExpenses = monthExpenses.filter { it.categoryId != null && catIds.contains(it.categoryId) }
                val grouped = MoneyFormat.groupedTotals(catMonthExpenses, state.categoriesById, catCurrency)
                val primaryAmount = grouped.firstOrNull { it.first == catCurrency }?.second ?: 0.0
                val extrasCount = grouped.count { it.first != catCurrency && it.second > 0.0 }
                val subCount = state.subcategoryCount(category)
                val entryCount = state.recursiveExpenseCount(category)
                val inkColor = if (category.prefersLightInk) Palette.LightInk else Palette.Ink
                val hasCustomCurrency = category.currencyCode != null && category.currencyCode != state.defaultCurrency
                val isActive = inWideSplit && activePane == ActivePane.Category(category.id)

                SwipeRevealRow(
                    rowKey = category.id,
                    actions = listOf(
                        SwipeActionItem(
                            label = "DELETE",
                            icon = Icons.Outlined.Delete,
                            backgroundColor = Palette.DeleteRed,
                            onClick = { onRequestDeleteCategory(category) }
                        )
                    ),
                    isOpen = openCategoryId == category.id,
                    onOpenChange = { shouldOpen ->
                        openCategoryId = if (shouldOpen) category.id else if (openCategoryId == category.id) null else openCategoryId
                    },
                    onStartDrag = {
                        if (openCategoryId != null && openCategoryId != category.id) openCategoryId = null
                    },
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                            fadeOutSpec = tween(200)
                        )
                        .pointerInput(category.id) {
                            var accumulated = 0f
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    openCategoryId = null
                                    draggingIndex = categoriesLocal.indexOfFirst { it.id == category.id }.takeIf { it >= 0 }
                                    accumulated = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumulated += dragAmount.y
                                    val current = draggingIndex ?: return@detectDragGesturesAfterLongPress
                                    val threshold = 110f
                                    if (accumulated > threshold && current < categoriesLocal.lastIndex) {
                                        val mutable = categoriesLocal.toMutableList()
                                        val moved = mutable.removeAt(current)
                                        mutable.add(current + 1, moved)
                                        categoriesLocal = mutable
                                        draggingIndex = current + 1
                                        accumulated = 0f
                                    } else if (accumulated < -threshold && current > 0) {
                                        val mutable = categoriesLocal.toMutableList()
                                        val moved = mutable.removeAt(current)
                                        mutable.add(current - 1, moved)
                                        categoriesLocal = mutable
                                        draggingIndex = current - 1
                                        accumulated = 0f
                                    }
                                },
                                onDragEnd = {
                                    draggingIndex = null
                                    onReorderCategories(categoriesLocal)
                                },
                                onDragCancel = { draggingIndex = null }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 114.dp)
                            .background(category.color)
                            .clickable {
                                if (openCategoryId != null) {
                                    openCategoryId = null
                                } else {
                                    onOpenCategory(category)
                                }
                            }
                    ) {
                        if (isActive) {
                            Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(4.dp).background(Palette.Butter))
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = SmartIconMatcher.vectorFor(category.iconName),
                                        contentDescription = null,
                                        tint = inkColor.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = category.uppercaseName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp,
                                        color = inkColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                CircleArrowBadge(color = inkColor, size = 32.dp)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (hasCustomCurrency) {
                                        category.currencyCode?.let { customCode ->
                                            MicroLabel(
                                                customCode,
                                                color = inkColor.copy(alpha = 0.86f),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (subCount > 0) {
                                        MicroLabel(if (subCount == 1) "1 SUB" else "$subCount SUBS", color = inkColor.copy(alpha = 0.66f))
                                    }
                                    if (entryCount > 0) {
                                        MicroLabel(if (entryCount == 1) "1 ENTRY" else "$entryCount ENTRIES", color = inkColor.copy(alpha = 0.66f))
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    MoneyText(
                                        amount = primaryAmount,
                                        currencyCode = catCurrency,
                                        fontSize = 24.sp,
                                        color = inkColor,
                                        fractionAlpha = 0.44f
                                    )
                                    if (extrasCount > 0) {
                                        MicroLabel("+$extrasCount MORE", color = inkColor.copy(alpha = 0.62f), fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
