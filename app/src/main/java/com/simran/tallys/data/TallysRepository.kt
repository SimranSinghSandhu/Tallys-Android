package com.simran.tallys.data

import android.content.Context
import com.simran.tallys.util.DateFormatHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class TallysUiState(
    val categories: List<ExpenseCategory> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val recurringPayments: List<RecurringPayment> = emptyList(),
    val defaultCurrency: String = "USD",
    val isSignedIn: Boolean = false,
    val countryCode: String = "+91",
    val phone: String = "",
    val fullName: String = "",
    val email: String = "",
    val undoSnapshot: DeletedExpenseSnapshot? = null
) {
    val categoriesById: Map<String, ExpenseCategory>
        get() = categories.associateBy { it.id }

    val topLevelCategories: List<ExpenseCategory>
        get() = categories.filter { it.isTopLevel }.sortedBy { it.sortOrder }

    fun subcategoriesByUsage(parentId: String): List<ExpenseCategory> {
        val counts = expenses.groupingBy { it.categoryId }.eachCount()
        return categories
            .filter { it.parentId == parentId }
            .sortedWith(
                compareByDescending<ExpenseCategory> { counts[it.id] ?: 0 }
                    .thenBy { it.sortOrder }
                    .thenBy { it.name.lowercase() }
            )
    }

    fun selfAndSubcategoryIds(category: ExpenseCategory): Set<String> {
        val ids = mutableSetOf(category.id)
        categories.filter { it.parentId == category.id }.forEach { ids.add(it.id) }
        return ids
    }

    fun recursiveExpenseCount(category: ExpenseCategory): Int {
        val ids = selfAndSubcategoryIds(category)
        return expenses.count { it.categoryId != null && ids.contains(it.categoryId) }
    }

    fun subcategoryCount(category: ExpenseCategory): Int =
        categories.count { it.parentId == category.id }

    fun expenseCountFor(categoryId: String): Int =
        expenses.count { it.categoryId == categoryId }
}

class TallysRepository(private val appContext: Context) {
    private val db = TallysDatabase(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var undoJob: Job? = null

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<TallysUiState> = _state.asStateFlow()

    init {
        processDueRecurringPayments()
    }

    private fun loadInitialState(): TallysUiState = TallysUiState(
        categories = db.getAllCategories(),
        expenses = db.getAllExpenses(),
        recurringPayments = db.getAllRecurring(),
        defaultCurrency = PrefsStore.getCurrency(appContext),
        isSignedIn = PrefsStore.isSignedIn(appContext),
        countryCode = PrefsStore.getCountryCode(appContext),
        phone = PrefsStore.getPhone(appContext),
        fullName = PrefsStore.getFullName(appContext),
        email = PrefsStore.getEmail(appContext)
    )

    private fun refresh() {
        _state.value = _state.value.copy(
            categories = db.getAllCategories(),
            expenses = db.getAllExpenses(),
            recurringPayments = db.getAllRecurring()
        )
    }

    private fun triggerAutoSync() {
        if (!SupabaseClient.isAuthenticated) return
        scope.launch {
            val s = _state.value
            val pulled = runCatching {
                SyncService.syncAll(
                    context = appContext,
                    db = db,
                    defaultCurrencyCode = s.defaultCurrency,
                    fullName = s.fullName,
                    email = s.email
                )
            }.getOrDefault(0)
            if (pulled > 0) refresh()
        }
    }

    // ---- Categories ----

    fun saveCategory(cat: ExpenseCategory) {
        db.upsertCategory(cat)
        refresh()
        triggerAutoSync()
    }

    fun reorderTopLevelCategories(reordered: List<ExpenseCategory>) {
        reordered.forEachIndexed { index, category ->
            db.upsertCategory(category.copy(sortOrder = index))
        }
        refresh()
        triggerAutoSync()
    }

    fun deleteCategoryCascade(categoryId: String) {
        db.deleteCategoryCascade(categoryId)
        refresh()
        if (SupabaseClient.isAuthenticated) {
            scope.launch { SyncService.deleteRemote("categories", categoryId) }
        }
    }

    // ---- Expenses + 5-second Undo ----

    fun saveExpense(exp: Expense) {
        db.upsertExpense(exp)
        refresh()
        triggerAutoSync()
    }

    fun moveExpense(expense: Expense, targetCategoryId: String) {
        db.upsertExpense(expense.copy(categoryId = targetCategoryId))
        refresh()
        triggerAutoSync()
    }

    fun deleteExpenseWithUndo(expense: Expense) {
        val label = expense.displayTitle(_state.value.categoriesById)
        val snapshot = DeletedExpenseSnapshot(expense = expense, displayLabel = label)
        db.deleteExpense(expense.id)
        refresh()
        if (SupabaseClient.isAuthenticated) {
            scope.launch { SyncService.deleteRemote("expenses", expense.id) }
        }

        undoJob?.cancel()
        _state.value = _state.value.copy(undoSnapshot = snapshot)
        undoJob = scope.launch {
            delay(5_000L)
            _state.value = _state.value.copy(undoSnapshot = null)
        }
    }

    fun undoLastDelete() {
        val snap = _state.value.undoSnapshot ?: return
        undoJob?.cancel()
        db.upsertExpense(snap.expense)
        _state.value = _state.value.copy(undoSnapshot = null)
        refresh()
        triggerAutoSync()
    }

    // ---- Recurring Payments (Loans & Bills) ----

    fun saveRecurringPayment(payment: RecurringPayment) {
        db.upsertRecurring(payment)
        processDueRecurringPayments()
        refresh()
        triggerAutoSync()
    }

    fun deleteRecurringPayment(id: String) {
        db.deleteRecurring(id)
        refresh()
        if (SupabaseClient.isAuthenticated) {
            scope.launch { SyncService.deleteRemote("recurring_payments", id) }
        }
    }

    fun processDueRecurringPayments() {
        val schedules = db.getAllRecurring()
        if (schedules.isEmpty()) return
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        var changed = false

        for (schedule in schedules) {
            if (!schedule.isActive) continue
            val dueDates = schedule.scheduledOccurrenceDates(today)
            val processed = schedule.processedMonthKeys.toMutableSet()

            for (due in dueDates) {
                val key = DateFormatHelper.monthKey(due)
                if (processed.contains(key)) continue
                val millis = due.atTime(LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()
                val expense = Expense(
                    title = schedule.displayTitle(_state.value.categoriesById),
                    amount = schedule.amount,
                    dateMillis = millis,
                    categoryId = schedule.categoryId,
                    recurringPaymentId = schedule.id
                )
                db.upsertExpense(expense)
                processed.add(key)
                changed = true
            }

            if (processed.size != schedule.processedMonthKeys.size) {
                db.upsertRecurring(schedule.copy(processedMonthKeys = processed.toList().sorted()))
            }
        }
        if (changed) refresh()
    }

    // ---- Currency & Profile ----

    fun setDefaultCurrency(code: String) {
        PrefsStore.setCurrency(appContext, code)
        _state.value = _state.value.copy(defaultCurrency = code)
        if (SupabaseClient.isAuthenticated) {
            val s = _state.value
            scope.launch { SyncService.pushProfileOnly(s.fullName, s.email, code) }
        }
    }

    fun saveProfile(countryCode: String, phone: String, fullName: String, email: String) {
        PrefsStore.saveProfile(appContext, true, countryCode, phone, fullName, email)
        _state.value = _state.value.copy(
            isSignedIn = true,
            countryCode = countryCode,
            phone = phone,
            fullName = fullName,
            email = email
        )
        if (SupabaseClient.isAuthenticated) {
            scope.launch { SyncService.pushProfileOnly(fullName, email, _state.value.defaultCurrency) }
        }
    }

    fun signOut() {
        PrefsStore.saveProfile(
            appContext,
            false,
            _state.value.countryCode,
            _state.value.phone,
            _state.value.fullName,
            _state.value.email
        )
        _state.value = _state.value.copy(isSignedIn = false)
        if (SupabaseClient.isAuthenticated) {
            scope.launch { SupabaseClient.signOut() }
        }
    }

    fun deleteAccount() {
        db.wipeAllData()
        PrefsStore.clearProfile(appContext)
        if (SupabaseClient.isAuthenticated) {
            scope.launch { SupabaseClient.signOut() }
        }
        _state.value = _state.value.copy(
            categories = emptyList(),
            expenses = emptyList(),
            recurringPayments = emptyList(),
            isSignedIn = false,
            phone = "",
            fullName = "",
            email = "",
            undoSnapshot = null
        )
    }
}
