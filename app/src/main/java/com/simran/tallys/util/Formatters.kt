package com.simran.tallys.util

import com.simran.tallys.data.Expense
import com.simran.tallys.data.ExpenseCategory
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
) {
    val trimmedSymbol: String get() = symbol.trim()
    val searchText: String get() = "$code $name $trimmedSymbol".lowercase()
}

data class SplitMoneyParts(
    val prefix: String,
    val whole: String,
    val fraction: String
)

object MoneyFormat {
    private val zeroDecimalCodes = setOf(
        "JPY", "IDR", "VND", "KRW", "CLP", "ISK", "UGX", "RWF", "BIF", "DJF",
        "GNF", "KMF", "PYG", "VUV", "XAF", "XOF", "XPF"
    )

    private val priorityCodes = listOf(
        "USD", "INR", "EUR", "GBP", "IDR", "THB", "SGD", "AED", "JPY", "AUD", "CAD", "CHF", "MYR", "VND"
    )

    val allCurrencies: List<CurrencyOption> by lazy {
        val locale = Locale.getDefault()
        Currency.getAvailableCurrencies()
            .map { cur ->
                val code = cur.currencyCode
                val sym = resolvedSymbol(code, cur, locale)
                CurrencyOption(
                    code = code,
                    symbol = sym,
                    name = cur.getDisplayName(locale) ?: code
                )
            }
            .sortedWith { a, b ->
                val ai = priorityCodes.indexOf(a.code)
                val bi = priorityCodes.indexOf(b.code)
                when {
                    ai >= 0 && bi >= 0 -> ai - bi
                    ai >= 0 -> -1
                    bi >= 0 -> 1
                    else -> a.name.compareTo(b.name, ignoreCase = true)
                }
            }
    }

    private val symbolMap: Map<String, String> by lazy {
        allCurrencies.associate { it.code to it.symbol }
    }

    private fun resolvedSymbol(code: String, currency: Currency, locale: Locale): String = when (code) {
        "IDR" -> "Rp"
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "THB" -> "฿"
        "SGD" -> "S$"
        "MYR" -> "RM"
        "VND" -> "₫"
        "CAD" -> "CA$"
        "AUD" -> "A$"
        "AED" -> "AED "
        "CHF" -> "CHF "
        else -> {
            val sym = currency.getSymbol(locale)
            if (sym.length > 2) "$sym " else sym
        }
    }

    fun option(code: String): CurrencyOption? = allCurrencies.firstOrNull { it.code == code }

    fun defaultCurrencyCode(): String {
        val local = runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull()
        return if (local != null && symbolMap.containsKey(local)) local else "USD"
    }

    fun symbol(code: String): String = symbolMap[code] ?: "$code "

    fun isZeroDecimal(code: String): Boolean = zeroDecimalCodes.contains(code)

    fun splitParts(amount: Double, currencyCode: String): SplitMoneyParts {
        val absVal = abs(amount)
        val prefix = (if (amount < 0) "−" else "") + symbol(currencyCode)
        val intFormatter = NumberFormat.getIntegerInstance(Locale.getDefault())

        if (isZeroDecimal(currencyCode)) {
            return SplitMoneyParts(prefix, intFormatter.format(absVal.roundToLong()), "")
        }

        val totalCents = (absVal * 100.0).roundToLong()
        val whole = totalCents / 100L
        val cents = totalCents % 100L
        return SplitMoneyParts(
            prefix = prefix,
            whole = intFormatter.format(whole),
            fraction = String.format(Locale.US, ".%02d", cents)
        )
    }

    fun compact(amount: Double, currencyCode: String): String {
        val parts = splitParts(amount, currencyCode)
        return if (parts.fraction == ".00") "${parts.prefix}${parts.whole}"
        else "${parts.prefix}${parts.whole}${parts.fraction}"
    }

    fun groupedTotals(
        expenses: List<Expense>,
        categoriesById: Map<String, ExpenseCategory>,
        defaultCurrency: String
    ): List<Pair<String, Double>> {
        val map = mutableMapOf<String, Double>()
        for (exp in expenses) {
            val code = exp.effectiveCurrencyCode(categoriesById, defaultCurrency)
            map[code] = (map[code] ?: 0.0) + exp.amount
        }
        return map.entries
            .map { it.key to it.value }
            .sortedWith { a, b ->
                when {
                    a.first == defaultCurrency -> -1
                    b.first == defaultCurrency -> 1
                    else -> a.first.compareTo(b.first)
                }
            }
    }
}

object DateFormatHelper {
    private val monthWide = DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())
    private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    private val fullDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
    private val dayHeaderYearFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

    fun currentMonthTitle(): String = LocalDate.now().format(monthWide).uppercase()

    fun formatFullDate(epochMillis: Long): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        return date.format(fullDate)
    }

    fun entrySummary(epochMillis: Long): String {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        val today = LocalDate.now()
        val time = zdt.format(timeFmt)
        return when (zdt.toLocalDate()) {
            today -> "Today · $time"
            today.minusDays(1) -> "Yesterday · $time"
            else -> "${zdt.toLocalDate().format(shortDate)} · $time"
        }
    }

    fun daySectionTitle(date: LocalDate): String {
        val today = LocalDate.now()
        return when {
            date == today -> "TODAY"
            date == today.minusDays(1) -> "YESTERDAY"
            date.year == today.year -> date.format(dayHeaderFmt).uppercase()
            else -> date.format(dayHeaderYearFmt).uppercase()
        }
    }

    fun ordinal(day: Int): String {
        val mod100 = day % 100
        val suffix = if (mod100 in 11..13) "th" else when (day % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
        return "$day$suffix"
    }

    fun monthKey(date: LocalDate): String = String.format(Locale.US, "%04d-%02d", date.year, date.monthValue)
}
