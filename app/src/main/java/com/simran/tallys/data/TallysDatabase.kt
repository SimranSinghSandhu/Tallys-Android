package com.simran.tallys.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Pure Android SQLite storage — zero KSP/annotation-processor headaches,
 * blazingly fast, and mirrors the exact iOS SwiftData & Supabase Postgres schema.
 */
class TallysDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE categories (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                color_hex TEXT NOT NULL,
                icon_name TEXT NOT NULL,
                sort_order INTEGER NOT NULL DEFAULT 0,
                is_system INTEGER NOT NULL DEFAULT 0,
                currency_code TEXT,
                parent_id TEXT REFERENCES categories(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE recurring_payments (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                start_date_millis INTEGER NOT NULL,
                end_date_millis INTEGER NOT NULL,
                is_active INTEGER NOT NULL DEFAULT 1,
                category_id TEXT REFERENCES categories(id) ON DELETE SET NULL,
                processed_month_keys TEXT NOT NULL DEFAULT '',
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE expenses (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                date_millis INTEGER NOT NULL,
                category_id TEXT REFERENCES categories(id) ON DELETE CASCADE,
                created_at_millis INTEGER NOT NULL,
                receipt_path TEXT,
                recurring_payment_id TEXT REFERENCES recurring_payments(id) ON DELETE SET NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations go here
    }

    // ---- Categories ----

    fun getAllCategories(): List<ExpenseCategory> {
        val list = mutableListOf<ExpenseCategory>()
        readableDatabase.rawQuery(
            "SELECT id, name, color_hex, icon_name, sort_order, is_system, currency_code, parent_id FROM categories ORDER BY sort_order ASC, name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ExpenseCategory(
                        id = c.getString(0),
                        name = c.getString(1),
                        colorHex = c.getString(2),
                        iconName = c.getString(3),
                        sortOrder = c.getInt(4),
                        isSystem = c.getInt(5) == 1,
                        currencyCode = if (c.isNull(6)) null else c.getString(6),
                        parentId = if (c.isNull(7)) null else c.getString(7)
                    )
                )
            }
        }
        return list
    }

    fun upsertCategory(cat: ExpenseCategory) {
        val values = ContentValues().apply {
            put("id", cat.id)
            put("name", cat.name)
            put("color_hex", cat.colorHex)
            put("icon_name", cat.iconName)
            put("sort_order", cat.sortOrder)
            put("is_system", if (cat.isSystem) 1 else 0)
            if (cat.currencyCode.isNullOrBlank()) putNull("currency_code") else put("currency_code", cat.currencyCode)
            if (cat.parentId.isNullOrBlank()) putNull("parent_id") else put("parent_id", cat.parentId)
        }
        val db = writableDatabase
        // Update in place instead of CONFLICT_REPLACE — INSERT OR REPLACE executes DELETE+INSERT
        // which triggers ON DELETE CASCADE on child subcategories and expenses!
        val updated = db.update("categories", values, "id = ?", arrayOf(cat.id))
        if (updated == 0) {
            db.insert("categories", null, values)
        }
    }

    fun deleteCategoryCascade(id: String) {
        writableDatabase.delete("categories", "id = ?", arrayOf(id))
    }

    // ---- Expenses ----

    fun getAllExpenses(): List<Expense> {
        val list = mutableListOf<Expense>()
        readableDatabase.rawQuery(
            "SELECT id, title, amount, date_millis, category_id, created_at_millis, receipt_path, recurring_payment_id FROM expenses ORDER BY date_millis DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Expense(
                        id = c.getString(0),
                        title = c.getString(1),
                        amount = c.getDouble(2),
                        dateMillis = c.getLong(3),
                        categoryId = if (c.isNull(4)) null else c.getString(4),
                        createdAtMillis = c.getLong(5),
                        receiptPath = if (c.isNull(6)) null else c.getString(6),
                        recurringPaymentId = if (c.isNull(7)) null else c.getString(7)
                    )
                )
            }
        }
        return list
    }

    fun upsertExpense(exp: Expense) {
        val values = ContentValues().apply {
            put("id", exp.id)
            put("title", exp.title)
            put("amount", exp.amount)
            put("date_millis", exp.dateMillis)
            if (exp.categoryId.isNullOrBlank()) putNull("category_id") else put("category_id", exp.categoryId)
            put("created_at_millis", exp.createdAtMillis)
            if (exp.receiptPath.isNullOrBlank()) putNull("receipt_path") else put("receipt_path", exp.receiptPath)
            if (exp.recurringPaymentId.isNullOrBlank()) putNull("recurring_payment_id") else put("recurring_payment_id", exp.recurringPaymentId)
        }
        val db = writableDatabase
        val updated = db.update("expenses", values, "id = ?", arrayOf(exp.id))
        if (updated == 0) {
            db.insert("expenses", null, values)
        }
    }

    fun deleteExpense(id: String) {
        writableDatabase.delete("expenses", "id = ?", arrayOf(id))
    }

    fun clearAllExpenses() {
        writableDatabase.delete("expenses", null, null)
    }

    // ---- Recurring Payments ----

    fun getAllRecurring(): List<RecurringPayment> {
        val list = mutableListOf<RecurringPayment>()
        readableDatabase.rawQuery(
            "SELECT id, title, amount, start_date_millis, end_date_millis, is_active, category_id, processed_month_keys, created_at_millis FROM recurring_payments ORDER BY created_at_millis DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val keysRaw = c.getString(7)
                val keys = if (keysRaw.isBlank()) emptyList() else keysRaw.split(",").filter { it.isNotBlank() }
                list.add(
                    RecurringPayment(
                        id = c.getString(0),
                        title = c.getString(1),
                        amount = c.getDouble(2),
                        startDateMillis = c.getLong(3),
                        endDateMillis = c.getLong(4),
                        isActive = c.getInt(5) == 1,
                        categoryId = if (c.isNull(6)) null else c.getString(6),
                        processedMonthKeys = keys,
                        createdAtMillis = c.getLong(8)
                    )
                )
            }
        }
        return list
    }

    fun upsertRecurring(rec: RecurringPayment) {
        val values = ContentValues().apply {
            put("id", rec.id)
            put("title", rec.title)
            put("amount", rec.amount)
            put("start_date_millis", rec.startDateMillis)
            put("end_date_millis", maxOf(rec.endDateMillis, rec.startDateMillis))
            put("is_active", if (rec.isActive) 1 else 0)
            if (rec.categoryId.isNullOrBlank()) putNull("category_id") else put("category_id", rec.categoryId)
            put("processed_month_keys", rec.processedMonthKeys.distinct().sorted().joinToString(","))
            put("created_at_millis", rec.createdAtMillis)
        }
        val db = writableDatabase
        // Avoid CONFLICT_REPLACE so linked expenses don't lose recurring_payment_id via ON DELETE SET NULL.
        val updated = db.update("recurring_payments", values, "id = ?", arrayOf(rec.id))
        if (updated == 0) {
            db.insert("recurring_payments", null, values)
        }
    }

    fun deleteRecurring(id: String) {
        writableDatabase.delete("recurring_payments", "id = ?", arrayOf(id))
    }

    fun wipeAllData() {
        writableDatabase.execSQL("DELETE FROM expenses")
        writableDatabase.execSQL("DELETE FROM recurring_payments")
        writableDatabase.execSQL("DELETE FROM categories")
    }

    companion object {
        private const val DB_NAME = "tallys.db"
        private const val DB_VERSION = 1
    }
}
