package com.simran.tallys.data

import com.simran.tallys.theme.Palette
import com.simran.tallys.util.DateFormatHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class ExpenseCategory(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String,
    val iconName: String = "tag",
    val sortOrder: Int = 0,
    val isSystem: Boolean = false,
    val currencyCode: String? = null,
    val parentId: String? = null
) {
    val isTopLevel: Boolean get() = parentId == null
    val uppercaseName: String get() = name.uppercase()
    val color get() = Palette.colorFromHex(colorHex)
    val prefersLightInk: Boolean get() = Palette.prefersLightInk(colorHex)

    fun breadcrumb(allById: Map<String, ExpenseCategory>): String {
        val parent = parentId?.let { allById[it] }
        return if (parent != null) "${parent.name.uppercase()} · $uppercaseName" else uppercaseName
    }

    fun effectiveCurrencyCode(allById: Map<String, ExpenseCategory>, defaultCode: String): String {
        if (!currencyCode.isNullOrBlank()) return currencyCode
        val parentCurrency = parentId?.let { allById[it]?.currencyCode }
        if (!parentCurrency.isNullOrBlank()) return parentCurrency
        return defaultCode
    }
}

data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val categoryId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val receiptPath: String? = null,
    val recurringPaymentId: String? = null
) {
    fun displayTitle(categoriesById: Map<String, ExpenseCategory>): String {
        val trimmed = title.trim()
        if (trimmed.isNotEmpty()) return trimmed
        return categoryId?.let { categoriesById[it]?.name } ?: "Expense"
    }

    fun effectiveCurrencyCode(categoriesById: Map<String, ExpenseCategory>, defaultCode: String): String {
        return categoryId?.let { categoriesById[it]?.effectiveCurrencyCode(categoriesById, defaultCode) } ?: defaultCode
    }

    val localDate: LocalDate
        get() = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
}

data class RecurringPayment(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val isActive: Boolean = true,
    val categoryId: String? = null,
    val processedMonthKeys: List<String> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val startLocalDate: LocalDate
        get() = Instant.ofEpochMilli(startDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    val endLocalDate: LocalDate
        get() = Instant.ofEpochMilli(endDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    val billingDay: Int get() = startLocalDate.dayOfMonth
    val ordinalBillingDay: String get() = DateFormatHelper.ordinal(billingDay)
    val isEnded: Boolean get() = endLocalDate.isBefore(LocalDate.now())

    fun displayTitle(categoriesById: Map<String, ExpenseCategory>): String {
        val trimmed = title.trim()
        if (trimmed.isNotEmpty()) return trimmed
        return categoryId?.let { categoriesById[it]?.name } ?: "Recurring Bill"
    }

    fun effectiveCurrencyCode(categoriesById: Map<String, ExpenseCategory>, defaultCode: String): String {
        return categoryId?.let { categoriesById[it]?.effectiveCurrencyCode(categoriesById, defaultCode) } ?: defaultCode
    }

    fun scheduledOccurrenceDates(upTo: LocalDate): List<LocalDate> {
        val start = startLocalDate
        val cap = if (endLocalDate.isBefore(upTo)) endLocalDate else upTo
        if (start.isAfter(cap)) return emptyList()

        val targetDay = start.dayOfMonth
        var cursor = start.withDayOfMonth(1)
        val lastMonth = cap.withDayOfMonth(1)
        val result = mutableListOf<LocalDate>()
        var guard = 0

        while (!cursor.isAfter(lastMonth) && guard < 1200) {
            val clampedDay = minOf(targetDay, cursor.lengthOfMonth())
            val occ = cursor.withDayOfMonth(clampedDay)
            if (!occ.isBefore(start) && !occ.isAfter(cap)) {
                result.add(occ)
            }
            cursor = cursor.plusMonths(1)
            guard++
        }
        return result
    }

    val totalScheduledPayments: Int get() = scheduledOccurrenceDates(endLocalDate).size

    val nextOccurrenceDate: LocalDate?
        get() {
            if (!isActive) return null
            val today = LocalDate.now()
            val processed = processedMonthKeys.toSet()
            return scheduledOccurrenceDates(endLocalDate).firstOrNull { date ->
                !date.isBefore(today) && !processed.contains(DateFormatHelper.monthKey(date))
            }
        }
}

data class DeletedExpenseSnapshot(
    val snapshotId: String = UUID.randomUUID().toString(),
    val expense: Expense,
    val displayLabel: String
)

enum class SettingsDestination {
    PROFILE,
    CATEGORIES,
    CURRENCY,
    RECURRING
}
