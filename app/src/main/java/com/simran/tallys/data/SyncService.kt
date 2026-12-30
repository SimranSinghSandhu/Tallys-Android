package com.simran.tallys.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.OffsetDateTime

/**
 * Two-way offline-first sync between local SQLite and Supabase.
 * Mirrors the iOS SyncService so server-side `pg_cron` recurring entries pull smoothly
 * and local changes/receipt photos back up automatically once authenticated.
 */
object SyncService {
    private const val PREFS_NAME = "tallys_supabase_sync"
    private const val KEY_LAST_SYNCED = "last_synced_at"

    fun lastSyncedEpochMs(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_SYNCED, 0L)
    }

    private fun setLastSyncedNow(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_SYNCED, System.currentTimeMillis())
            .apply()
    }

    suspend fun syncAll(
        context: Context,
        db: TallysDatabase,
        defaultCurrencyCode: String,
        fullName: String,
        email: String
    ): Int {
        val session = SupabaseClient.validSession()
        val userId = session.userId

        // 1. Push profile
        val profileArray = JSONArray().put(
            JSONObject()
                .put("id", userId)
                .put("phone", session.phone ?: JSONObject.NULL)
                .put("full_name", fullName)
                .put("email", email)
                .put("default_currency", defaultCurrencyCode)
        )
        SupabaseClient.upsert("profiles", profileArray)

        // 2. Push categories (top-level first for FK safety, then subcategories)
        val localCategories = db.getAllCategories()
        val topRows = JSONArray()
        val subRows = JSONArray()
        for (cat in localCategories) {
            val obj = JSONObject()
                .put("id", cat.id)
                .put("user_id", userId)
                .put("name", cat.name)
                .put("color_hex", cat.colorHex)
                .put("icon_name", cat.iconName)
                .put("sort_order", cat.sortOrder)
                .put("is_system", cat.isSystem)
                .put("currency_code", cat.currencyCode ?: JSONObject.NULL)
                .put("parent_id", cat.parentId ?: JSONObject.NULL)
            if (cat.isTopLevel) topRows.put(obj) else subRows.put(obj)
        }
        SupabaseClient.upsert("categories", topRows)
        SupabaseClient.upsert("categories", subRows)

        // 3. Push recurring payments
        val localRecurring = db.getAllRecurring()
        val recRows = JSONArray()
        for (rec in localRecurring) {
            val keys = JSONArray()
            rec.processedMonthKeys.forEach { keys.put(it) }
            recRows.put(
                JSONObject()
                    .put("id", rec.id)
                    .put("user_id", userId)
                    .put("title", rec.title)
                    .put("amount", rec.amount)
                    .put("start_date", isoFromMillis(rec.startDateMillis))
                    .put("end_date", isoFromMillis(rec.endDateMillis))
                    .put("is_active", rec.isActive)
                    .put("category_id", rec.categoryId ?: JSONObject.NULL)
                    .put("processed_month_keys", keys)
                    .put("created_at", isoFromMillis(rec.createdAtMillis))
            )
        }
        SupabaseClient.upsert("recurring_payments", recRows)

        // 4. Push local expenses + upload any new receipt photos
        val localExpenses = db.getAllExpenses()
        val expenseRows = JSONArray()
        for (exp in localExpenses) {
            var remoteReceiptPath: String? = null
            val localPath = exp.receiptPath
            if (!localPath.isNullOrBlank()) {
                val file = File(localPath)
                if (file.exists()) {
                    remoteReceiptPath = runCatching {
                        SupabaseClient.uploadReceipt(exp.id, file.readBytes())
                    }.getOrNull()
                }
            }
            expenseRows.put(
                JSONObject()
                    .put("id", exp.id)
                    .put("user_id", userId)
                    .put("title", exp.title)
                    .put("amount", exp.amount)
                    .put("date", isoFromMillis(exp.dateMillis))
                    .put("created_at", isoFromMillis(exp.createdAtMillis))
                    .put("category_id", exp.categoryId ?: JSONObject.NULL)
                    .put("recurring_payment_id", exp.recurringPaymentId ?: JSONObject.NULL)
                    .put("receipt_path", remoteReceiptPath ?: JSONObject.NULL)
            )
        }
        SupabaseClient.upsert("expenses", expenseRows)

        // 5. Pull remote data (captures pg_cron auto-entries and other devices)
        val remoteCats = SupabaseClient.getArray("categories", mapOf("select" to "*"))
        val remoteRecs = SupabaseClient.getArray("recurring_payments", mapOf("select" to "*"))
        val remoteExps = SupabaseClient.getArray("expenses", mapOf("select" to "*"))

        val existingCatIds = localCategories.map { it.id }.toMutableSet()

        // Top-level first
        for (i in 0 until remoteCats.length()) {
            val obj = remoteCats.getJSONObject(i)
            val parentId = obj.optStringOrNull("parent_id")
            val id = obj.getString("id")
            if (parentId == null && !existingCatIds.contains(id)) {
                db.upsertCategory(
                    ExpenseCategory(
                        id = id,
                        name = obj.getString("name"),
                        colorHex = obj.getString("color_hex"),
                        iconName = obj.optString("icon_name", "tag"),
                        sortOrder = obj.optInt("sort_order", 0),
                        isSystem = obj.optBoolean("is_system", false),
                        currencyCode = obj.optStringOrNull("currency_code"),
                        parentId = null
                    )
                )
                existingCatIds.add(id)
            }
        }
        // Subcategories
        for (i in 0 until remoteCats.length()) {
            val obj = remoteCats.getJSONObject(i)
            val parentId = obj.optStringOrNull("parent_id")
            val id = obj.getString("id")
            if (parentId != null && !existingCatIds.contains(id)) {
                db.upsertCategory(
                    ExpenseCategory(
                        id = id,
                        name = obj.getString("name"),
                        colorHex = obj.getString("color_hex"),
                        iconName = obj.optString("icon_name", "tag"),
                        sortOrder = obj.optInt("sort_order", 0),
                        isSystem = obj.optBoolean("is_system", false),
                        currencyCode = obj.optStringOrNull("currency_code"),
                        parentId = parentId
                    )
                )
                existingCatIds.add(id)
            }
        }

        // Merge recurring payments (union processed_month_keys so neither side duplicates)
        val recById = localRecurring.associateBy { it.id }
        for (i in 0 until remoteRecs.length()) {
            val obj = remoteRecs.getJSONObject(i)
            val id = obj.getString("id")
            val remoteKeys = mutableListOf<String>()
            val arr = obj.optJSONArray("processed_month_keys")
            if (arr != null) {
                for (j in 0 until arr.length()) remoteKeys.add(arr.getString(j))
            }
            val existing = recById[id]
            if (existing != null) {
                val merged = (existing.processedMonthKeys + remoteKeys).toSet().sorted()
                if (merged != existing.processedMonthKeys) {
                    db.upsertRecurring(existing.copy(processedMonthKeys = merged))
                }
            } else {
                db.upsertRecurring(
                    RecurringPayment(
                        id = id,
                        title = obj.getString("title"),
                        amount = obj.getDouble("amount"),
                        startDateMillis = millisFromIso(obj.getString("start_date")),
                        endDateMillis = millisFromIso(obj.getString("end_date")),
                        isActive = obj.optBoolean("is_active", true),
                        categoryId = obj.optStringOrNull("category_id"),
                        processedMonthKeys = remoteKeys.sorted(),
                        createdAtMillis = millisFromIso(obj.getString("created_at"))
                    )
                )
            }
        }

        // Insert missing remote expenses (e.g., created by pg_cron or another device)
        val existingExpIds = localExpenses.map { it.id }.toSet()
        var newlyPulled = 0
        val receiptDir = File(context.filesDir, "receipts").apply { mkdirs() }

        for (i in 0 until remoteExps.length()) {
            val obj = remoteExps.getJSONObject(i)
            val id = obj.getString("id")
            if (existingExpIds.contains(id)) continue

            var localReceiptPath: String? = null
            val remotePath = obj.optStringOrNull("receipt_path")
            if (remotePath != null) {
                runCatching {
                    val bytes = SupabaseClient.downloadReceipt(remotePath)
                    val outFile = File(receiptDir, "$id.jpg")
                    outFile.writeBytes(bytes)
                    localReceiptPath = outFile.absolutePath
                }
            }

            db.upsertExpense(
                Expense(
                    id = id,
                    title = obj.getString("title"),
                    amount = obj.getDouble("amount"),
                    dateMillis = millisFromIso(obj.getString("date")),
                    categoryId = obj.optStringOrNull("category_id"),
                    createdAtMillis = millisFromIso(obj.getString("created_at")),
                    receiptPath = localReceiptPath,
                    recurringPaymentId = obj.optStringOrNull("recurring_payment_id")
                )
            )
            newlyPulled++
        }

        setLastSyncedNow(context)
        return newlyPulled
    }

    suspend fun pushProfileOnly(
        fullName: String,
        email: String,
        defaultCurrencyCode: String
    ) {
        val session = runCatching { SupabaseClient.validSession() }.getOrNull() ?: return
        val rows = JSONArray().put(
            JSONObject()
                .put("id", session.userId)
                .put("phone", session.phone ?: JSONObject.NULL)
                .put("full_name", fullName)
                .put("email", email)
                .put("default_currency", defaultCurrencyCode)
        )
        runCatching { SupabaseClient.upsert("profiles", rows) }
    }

    suspend fun deleteRemote(table: String, id: String) {
        if (!SupabaseClient.isAuthenticated) return
        runCatching { SupabaseClient.delete(table, id) }
    }

    private fun isoFromMillis(millis: Long): String =
        Instant.ofEpochMilli(millis).toString()

    private fun millisFromIso(iso: String): Long =
        runCatching { Instant.parse(iso).toEpochMilli() }
            .getOrElse { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key)
        return value.ifBlank { null }
    }
}
