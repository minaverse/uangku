package tech.minaverse.uangku

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth

enum class TxType { INCOME, EXPENSE, TRANSFER }

data class Wallet(val id: Long, val name: String, val icon: String, val initialBalance: Long)

data class Category(
    val id: Long,
    val name: String,
    val icon: String,
    val type: TxType, // INCOME or EXPENSE
    val hidden: Boolean,
    val isDefault: Boolean
)

data class Tx(
    val id: Long,
    val type: TxType,
    val amount: Long,
    val categoryId: Long?,
    val walletId: Long,
    val toWalletId: Long?,
    val description: String,
    val date: LocalDate,
    val createdAt: Long
)

/** categoryId == null means the total monthly budget. */
data class Budget(val id: Long, val categoryId: Long?, val limit: Long)

data class Snapshot(
    val userName: String,
    val onboarded: Boolean,
    val hideBalanceDefault: Boolean,
    val pinHash: String?,
    val wallets: List<Wallet>,
    val categories: List<Category>,
    val transactions: List<Tx>,
    val budgets: List<Budget>
) {
    fun walletBalance(walletId: Long): Long {
        val wallet = wallets.firstOrNull { it.id == walletId } ?: return 0L
        var balance = wallet.initialBalance
        for (tx in transactions) {
            when (tx.type) {
                TxType.INCOME -> if (tx.walletId == walletId) balance += tx.amount
                TxType.EXPENSE -> if (tx.walletId == walletId) balance -= tx.amount
                TxType.TRANSFER -> {
                    if (tx.walletId == walletId) balance -= tx.amount
                    if (tx.toWalletId == walletId) balance += tx.amount
                }
            }
        }
        return balance
    }

    val totalBalance: Long get() = wallets.sumOf { walletBalance(it.id) }

    fun category(id: Long?): Category? = categories.firstOrNull { it.id == id }
    fun wallet(id: Long): Wallet? = wallets.firstOrNull { it.id == id }
}

class Store(context: Context) : SQLiteOpenHelper(context, "uangku.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT)")
        db.execSQL(
            "CREATE TABLE wallets (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "icon TEXT NOT NULL, initial_balance INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "icon TEXT NOT NULL, type TEXT NOT NULL, hidden INTEGER NOT NULL DEFAULT 0, " +
                "is_default INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, " +
                "amount INTEGER NOT NULL, category_id INTEGER, wallet_id INTEGER NOT NULL, " +
                "to_wallet_id INTEGER, description TEXT NOT NULL DEFAULT '', date TEXT NOT NULL, " +
                "created_at INTEGER NOT NULL, rule_id INTEGER, rule_ym TEXT)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX idx_tx_rule ON transactions(rule_id, rule_ym) " +
                "WHERE rule_id IS NOT NULL"
        )
        db.execSQL(
            "CREATE TABLE budgets (id INTEGER PRIMARY KEY AUTOINCREMENT, category_id INTEGER, " +
                "limit_amount INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE recurring_rules (id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, " +
                "amount INTEGER NOT NULL, category_id INTEGER, wallet_id INTEGER NOT NULL, " +
                "description TEXT NOT NULL DEFAULT '', day_of_month INTEGER NOT NULL, " +
                "last_ym TEXT NOT NULL)"
        )
        seedCategories(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 only; future migrations go here.
    }

    private fun seedCategories(db: SQLiteDatabase) {
        val expense = listOf(
            "Makan & Minum" to "🍔", "Transport" to "🚗", "Hiburan" to "🎮",
            "Belanja" to "🛍️", "Tagihan" to "🧾", "Kesehatan" to "🏥",
            "Pendidikan" to "📚", "Lainnya" to "📦"
        )
        val income = listOf(
            "Gaji" to "💼", "Freelance" to "💻", "Investasi" to "📈",
            "Hadiah" to "🎁", "Lainnya" to "📦"
        )
        for ((name, icon) in expense) insertCategory(db, name, icon, TxType.EXPENSE, isDefault = true)
        for ((name, icon) in income) insertCategory(db, name, icon, TxType.INCOME, isDefault = true)
    }

    private fun insertCategory(
        db: SQLiteDatabase, name: String, icon: String, type: TxType, isDefault: Boolean
    ): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("type", type.name)
            put("hidden", 0)
            put("is_default", if (isDefault) 1 else 0)
        }
        return db.insert("categories", null, values)
    }

    // ---------- meta ----------
    fun getMeta(key: String): String? {
        readableDatabase.query("meta", arrayOf("value"), "key=?", arrayOf(key), null, null, null)
            .use { cursor -> return if (cursor.moveToFirst()) cursor.getString(0) else null }
    }

    fun setMeta(key: String, value: String?) {
        val db = writableDatabase
        if (value == null) {
            db.delete("meta", "key=?", arrayOf(key))
        } else {
            val values = ContentValues().apply {
                put("key", key)
                put("value", value)
            }
            db.insertWithOnConflict("meta", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    // ---------- snapshot ----------
    fun snapshot(): Snapshot {
        val db = readableDatabase
        val wallets = mutableListOf<Wallet>()
        db.query("wallets", null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                wallets.add(
                    Wallet(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        icon = c.getString(c.getColumnIndexOrThrow("icon")),
                        initialBalance = c.getLong(c.getColumnIndexOrThrow("initial_balance"))
                    )
                )
            }
        }
        val categories = mutableListOf<Category>()
        db.query("categories", null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                categories.add(
                    Category(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        icon = c.getString(c.getColumnIndexOrThrow("icon")),
                        type = TxType.valueOf(c.getString(c.getColumnIndexOrThrow("type"))),
                        hidden = c.getInt(c.getColumnIndexOrThrow("hidden")) != 0,
                        isDefault = c.getInt(c.getColumnIndexOrThrow("is_default")) != 0
                    )
                )
            }
        }
        val transactions = mutableListOf<Tx>()
        db.query("transactions", null, null, null, null, null, "date DESC, created_at DESC, id DESC")
            .use { c ->
                while (c.moveToNext()) {
                    val categoryIdx = c.getColumnIndexOrThrow("category_id")
                    val toWalletIdx = c.getColumnIndexOrThrow("to_wallet_id")
                    transactions.add(
                        Tx(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            type = TxType.valueOf(c.getString(c.getColumnIndexOrThrow("type"))),
                            amount = c.getLong(c.getColumnIndexOrThrow("amount")),
                            categoryId = if (c.isNull(categoryIdx)) null else c.getLong(categoryIdx),
                            walletId = c.getLong(c.getColumnIndexOrThrow("wallet_id")),
                            toWalletId = if (c.isNull(toWalletIdx)) null else c.getLong(toWalletIdx),
                            description = c.getString(c.getColumnIndexOrThrow("description")),
                            date = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("date"))),
                            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                        )
                    )
                }
            }
        val budgets = mutableListOf<Budget>()
        db.query("budgets", null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                val categoryIdx = c.getColumnIndexOrThrow("category_id")
                budgets.add(
                    Budget(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        categoryId = if (c.isNull(categoryIdx)) null else c.getLong(categoryIdx),
                        limit = c.getLong(c.getColumnIndexOrThrow("limit_amount"))
                    )
                )
            }
        }
        return Snapshot(
            userName = getMeta("user_name") ?: "",
            onboarded = getMeta("onboarded") == "1",
            hideBalanceDefault = getMeta("hide_balance_default") == "1",
            pinHash = getMeta("pin_hash"),
            wallets = wallets,
            categories = categories,
            transactions = transactions,
            budgets = budgets
        )
    }

    // ---------- wallets ----------
    fun addWallet(name: String, icon: String, initialBalance: Long): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("initial_balance", initialBalance)
        }
        return writableDatabase.insert("wallets", null, values)
    }

    fun updateWallet(id: Long, name: String, icon: String, initialBalance: Long) {
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("initial_balance", initialBalance)
        }
        writableDatabase.update("wallets", values, "id=?", arrayOf(id.toString()))
    }

    /** Returns false if the wallet still has transactions. */
    fun deleteWallet(id: Long): Boolean {
        val db = writableDatabase
        val used = db.query(
            "transactions", arrayOf("id"), "wallet_id=? OR to_wallet_id=?",
            arrayOf(id.toString(), id.toString()), null, null, "1"
        ).use { it.moveToFirst() }
        if (used) return false
        db.delete("recurring_rules", "wallet_id=?", arrayOf(id.toString()))
        db.delete("wallets", "id=?", arrayOf(id.toString()))
        return true
    }

    // ---------- categories ----------
    fun addCategory(name: String, icon: String, type: TxType): Long =
        insertCategory(writableDatabase, name, icon, type, isDefault = false)

    fun setCategoryHidden(id: Long, hidden: Boolean) {
        val values = ContentValues().apply { put("hidden", if (hidden) 1 else 0) }
        writableDatabase.update("categories", values, "id=?", arrayOf(id.toString()))
    }

    // ---------- transactions ----------
    fun addTransaction(
        type: TxType, amount: Long, categoryId: Long?, walletId: Long, toWalletId: Long?,
        description: String, date: LocalDate, recurringMonthly: Boolean
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var ruleId: Long? = null
            if (recurringMonthly && type != TxType.TRANSFER) {
                val ruleValues = ContentValues().apply {
                    put("type", type.name)
                    put("amount", amount)
                    if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
                    put("wallet_id", walletId)
                    put("description", description)
                    put("day_of_month", date.dayOfMonth)
                    put("last_ym", YearMonth.from(date).toString())
                }
                ruleId = db.insert("recurring_rules", null, ruleValues)
            }
            insertTx(db, type, amount, categoryId, walletId, toWalletId, description, date,
                ruleId, if (ruleId != null) YearMonth.from(date).toString() else null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun insertTx(
        db: SQLiteDatabase, type: TxType, amount: Long, categoryId: Long?, walletId: Long,
        toWalletId: Long?, description: String, date: LocalDate,
        ruleId: Long? = null, ruleYm: String? = null
    ): Long {
        val values = ContentValues().apply {
            put("type", type.name)
            put("amount", amount)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("wallet_id", walletId)
            if (toWalletId == null) putNull("to_wallet_id") else put("to_wallet_id", toWalletId)
            put("description", description)
            put("date", date.toString())
            put("created_at", System.currentTimeMillis())
            if (ruleId == null) putNull("rule_id") else put("rule_id", ruleId)
            if (ruleYm == null) putNull("rule_ym") else put("rule_ym", ruleYm)
        }
        return db.insertWithOnConflict("transactions", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun updateTransaction(
        id: Long, type: TxType, amount: Long, categoryId: Long?, walletId: Long,
        toWalletId: Long?, description: String, date: LocalDate
    ) {
        val values = ContentValues().apply {
            put("type", type.name)
            put("amount", amount)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("wallet_id", walletId)
            if (toWalletId == null) putNull("to_wallet_id") else put("to_wallet_id", toWalletId)
            put("description", description)
            put("date", date.toString())
        }
        writableDatabase.update("transactions", values, "id=?", arrayOf(id.toString()))
    }

    fun deleteTransaction(id: Long) {
        writableDatabase.delete("transactions", "id=?", arrayOf(id.toString()))
    }

    /**
     * Generate monthly recurring occurrences that are due up to today.
     * Idempotent: a unique (rule_id, rule_ym) index prevents duplicates.
     */
    fun generateRecurring(today: LocalDate = LocalDate.now()) {
        val db = writableDatabase
        data class Rule(
            val id: Long, val type: TxType, val amount: Long, val categoryId: Long?,
            val walletId: Long, val description: String, val dayOfMonth: Int, var lastYm: YearMonth
        )
        val rules = mutableListOf<Rule>()
        db.query("recurring_rules", null, null, null, null, null, null).use { c ->
            while (c.moveToNext()) {
                val categoryIdx = c.getColumnIndexOrThrow("category_id")
                rules.add(
                    Rule(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        type = TxType.valueOf(c.getString(c.getColumnIndexOrThrow("type"))),
                        amount = c.getLong(c.getColumnIndexOrThrow("amount")),
                        categoryId = if (c.isNull(categoryIdx)) null else c.getLong(categoryIdx),
                        walletId = c.getLong(c.getColumnIndexOrThrow("wallet_id")),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        dayOfMonth = c.getInt(c.getColumnIndexOrThrow("day_of_month")),
                        lastYm = YearMonth.parse(c.getString(c.getColumnIndexOrThrow("last_ym")))
                    )
                )
            }
        }
        val currentYm = YearMonth.from(today)
        db.beginTransaction()
        try {
            for (rule in rules) {
                var ym = rule.lastYm.plusMonths(1)
                var lastGenerated = rule.lastYm
                while (!ym.isAfter(currentYm)) {
                    val day = minOf(rule.dayOfMonth, ym.lengthOfMonth())
                    val occurrence = ym.atDay(day)
                    if (occurrence.isAfter(today)) break
                    insertTx(db, rule.type, rule.amount, rule.categoryId, rule.walletId, null,
                        rule.description, occurrence, rule.id, ym.toString())
                    lastGenerated = ym
                    ym = ym.plusMonths(1)
                }
                if (lastGenerated != rule.lastYm) {
                    val values = ContentValues().apply { put("last_ym", lastGenerated.toString()) }
                    db.update("recurring_rules", values, "id=?", arrayOf(rule.id.toString()))
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---------- budgets ----------
    fun setBudget(categoryId: Long?, limit: Long) {
        val db = writableDatabase
        val selection = if (categoryId == null) "category_id IS NULL" else "category_id=?"
        val args = if (categoryId == null) null else arrayOf(categoryId.toString())
        if (limit <= 0L) {
            db.delete("budgets", selection, args)
            return
        }
        val existingId = db.query("budgets", arrayOf("id"), selection, args, null, null, null)
            .use { if (it.moveToFirst()) it.getLong(0) else null }
        val values = ContentValues().apply {
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("limit_amount", limit)
        }
        if (existingId == null) db.insert("budgets", null, values)
        else db.update("budgets", values, "id=?", arrayOf(existingId.toString()))
    }

    // ---------- backup / restore / wipe ----------
    fun exportJson(): String {
        val snap = snapshot()
        val root = JSONObject()
        root.put("app", "UangKu")
        root.put("version", 1)
        root.put("userName", snap.userName)
        root.put("hideBalanceDefault", snap.hideBalanceDefault)
        root.put("wallets", JSONArray().apply {
            for (w in snap.wallets) put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("icon", w.icon)
                put("initialBalance", w.initialBalance)
            })
        })
        root.put("categories", JSONArray().apply {
            for (c in snap.categories) put(JSONObject().apply {
                put("id", c.id); put("name", c.name); put("icon", c.icon)
                put("type", c.type.name); put("hidden", c.hidden); put("isDefault", c.isDefault)
            })
        })
        root.put("transactions", JSONArray().apply {
            for (t in snap.transactions) put(JSONObject().apply {
                put("id", t.id); put("type", t.type.name); put("amount", t.amount)
                if (t.categoryId != null) put("categoryId", t.categoryId)
                put("walletId", t.walletId)
                if (t.toWalletId != null) put("toWalletId", t.toWalletId)
                put("description", t.description); put("date", t.date.toString())
                put("createdAt", t.createdAt)
            })
        })
        root.put("budgets", JSONArray().apply {
            for (b in snap.budgets) put(JSONObject().apply {
                if (b.categoryId != null) put("categoryId", b.categoryId)
                put("limit", b.limit)
            })
        })
        return root.toString(2)
    }

    /** Replaces all data with the backup content. Throws on invalid input. */
    fun importJson(text: String) {
        val root = JSONObject(text)
        require(root.optString("app") == "UangKu") { "Bukan file backup UangKu" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("recurring_rules", null, null)
            db.delete("budgets", null, null)
            db.delete("wallets", null, null)
            db.delete("categories", null, null)

            val wallets = root.getJSONArray("wallets")
            for (i in 0 until wallets.length()) {
                val w = wallets.getJSONObject(i)
                db.insert("wallets", null, ContentValues().apply {
                    put("id", w.getLong("id")); put("name", w.getString("name"))
                    put("icon", w.optString("icon", "👛"))
                    put("initial_balance", w.optLong("initialBalance", 0L))
                })
            }
            val categories = root.getJSONArray("categories")
            for (i in 0 until categories.length()) {
                val c = categories.getJSONObject(i)
                db.insert("categories", null, ContentValues().apply {
                    put("id", c.getLong("id")); put("name", c.getString("name"))
                    put("icon", c.optString("icon", "📦"))
                    put("type", TxType.valueOf(c.getString("type")).name)
                    put("hidden", if (c.optBoolean("hidden")) 1 else 0)
                    put("is_default", if (c.optBoolean("isDefault")) 1 else 0)
                })
            }
            val transactions = root.getJSONArray("transactions")
            for (i in 0 until transactions.length()) {
                val t = transactions.getJSONObject(i)
                db.insert("transactions", null, ContentValues().apply {
                    put("id", t.getLong("id"))
                    put("type", TxType.valueOf(t.getString("type")).name)
                    put("amount", t.getLong("amount"))
                    if (t.has("categoryId")) put("category_id", t.getLong("categoryId"))
                    else putNull("category_id")
                    put("wallet_id", t.getLong("walletId"))
                    if (t.has("toWalletId")) put("to_wallet_id", t.getLong("toWalletId"))
                    else putNull("to_wallet_id")
                    put("description", t.optString("description", ""))
                    put("date", t.getString("date"))
                    put("created_at", t.optLong("createdAt", 0L))
                })
            }
            val budgets = root.optJSONArray("budgets") ?: JSONArray()
            for (i in 0 until budgets.length()) {
                val b = budgets.getJSONObject(i)
                db.insert("budgets", null, ContentValues().apply {
                    if (b.has("categoryId")) put("category_id", b.getLong("categoryId"))
                    else putNull("category_id")
                    put("limit_amount", b.getLong("limit"))
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        setMeta("user_name", root.optString("userName", ""))
        setMeta("hide_balance_default", if (root.optBoolean("hideBalanceDefault")) "1" else "0")
        setMeta("onboarded", "1")
    }

    fun wipeAll() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("recurring_rules", null, null)
            db.delete("budgets", null, null)
            db.delete("wallets", null, null)
            db.delete("categories", null, null)
            db.delete("meta", null, null)
            seedCategories(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

fun hashPin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("uangku:$pin".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}
