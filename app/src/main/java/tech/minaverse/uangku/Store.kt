package tech.minaverse.uangku

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth

enum class TxType { INCOME, EXPENSE, TRANSFER }

data class Wallet(
    val id: Long, val name: String, val icon: String, val initialBalance: Long,
    val currency: String = "IDR",
    // IDR-per-unit rate x1000 (manual entry or last online rate); 0 = unset.
    val manualRateMilli: Long = 0L
)

/** Auto-detected transaction awaiting user review; never auto-saved. */
data class PendingTx(
    val id: Long, val type: TxType, val amount: Long, val description: String,
    val source: String, val suggestedCategory: String, val date: LocalDate,
    val createdAt: Long
)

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
    val createdAt: Long,
    val ruleId: Long? = null,
    val ruleYm: String? = null
)

data class RecurringRule(
    val id: Long,
    val type: TxType, // INCOME or EXPENSE
    val amount: Long,
    val categoryId: Long?,
    val walletId: Long,
    val description: String,
    val dayOfMonth: Int,
    val lastYm: String
)

/**
 * Monthly bill reminder. Paying records a real expense transaction and
 * stamps [lastPaidYm] ("yyyy-MM"); [snoozedUntil] is an ISO date before
 * which no reminder notification is posted.
 */
data class Bill(
    val id: Long,
    val name: String,
    val amount: Long,
    val dueDay: Int, // 1..31, clamped to the month length when due
    val walletId: Long,
    val categoryId: Long?,
    val lastPaidYm: String?,
    val snoozedUntil: String?,
    val createdAt: Long
)

/** categoryId == null means the total monthly budget. */
data class Budget(val id: Long, val categoryId: Long?, val limit: Long)

data class Goal(
    val id: Long,
    val name: String,
    val target: Long,
    val icon: String,
    val colorIndex: Int,
    val deadline: String? // ISO date (yyyy-MM-dd), null = no deadline
)

/** amount is signed: deposit > 0, withdrawal < 0. Not a transaction. */
data class GoalDeposit(
    val id: Long,
    val goalId: Long,
    val walletId: Long,
    val amount: Long,
    val date: String, // ISO date (yyyy-MM-dd)
    val note: String
)

/** period is "weekly" (7 days) or "monthly" (30 days), counted from startDate. */
data class Challenge(
    val id: Long,
    val name: String,
    val categoryIds: List<Long>,
    val limit: Long,
    val period: String,
    val startDate: String, // ISO date (yyyy-MM-dd)
    val repeat: Boolean
)

data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 0
)

data class Snapshot(
    val userName: String,
    val onboarded: Boolean,
    val hideBalanceDefault: Boolean,
    val pinHash: String?,
    val wallets: List<Wallet>,
    val categories: List<Category>,
    val transactions: List<Tx>,
    val budgets: List<Budget>,
    val recurringRules: List<RecurringRule> = emptyList(),
    val language: AppLanguage = AppLanguage.ID,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val goals: List<Goal> = emptyList(),
    val goalDeposits: List<GoalDeposit> = emptyList(),
    val challenges: List<Challenge> = emptyList(),
    val reminder: ReminderSettings = ReminderSettings(),
    val balanceCardTheme: BalanceCardTheme = BalanceCardTheme.INDIGO,
    // Timestamp of the custom card wallpaper file; null = none saved.
    // The image itself lives in filesDir and is deliberately NOT part
    // of the JSON backup (keeps backups small, photo stays on-device).
    val balanceCardWallpaper: String? = null,
    // Glass/transparent-gradient UI effects; default off on first
    // install (Karina's call), user can enable it in Profile.
    val glassEffect: Boolean = false,
    // Avatar choice: "initial", a preset id, or "photo:<timestamp>".
    val avatar: String = AvatarPackage.INITIAL,
    val pendingTxs: List<PendingTx> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val biometricEnabled: Boolean = false,
    val autoDetectEnabled: Boolean = false
) {
    val reminderEnabled: Boolean get() = reminder.enabled
    val reminderHour: Int get() = reminder.hour
    val reminderMinute: Int get() = reminder.minute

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
        // Money moved into a goal leaves the wallet (withdrawals come back).
        // Deposits are not transactions, so they never enter income/expense stats.
        for (deposit in goalDeposits) {
            if (deposit.walletId == walletId) balance -= deposit.amount
        }
        return balance
    }

    /** Total in IDR; foreign wallets convert via saved rate (unset = excluded). */
    val totalBalance: Long get() = wallets.sumOf { w ->
        val bal = walletBalance(w.id)
        when {
            w.currency == "IDR" -> bal
            w.manualRateMilli > 0 -> bal * w.manualRateMilli / 1000L
            else -> 0L
        }
    }

    fun category(id: Long?): Category? = categories.firstOrNull { it.id == id }
    fun wallet(id: Long): Wallet? = wallets.firstOrNull { it.id == id }
}

class Store(context: Context) : SQLiteOpenHelper(context, "uangku.db", null, 5) {

    // For the avatar photo file (filesDir), which backup/restore and
    // wipe need to read/write/delete alongside the meta choice.
    private val appContext: Context = context.applicationContext

    init {
        // Listener service and UI use separate Store instances on the same
        // DB; WAL keeps a concurrent write from failing "database is
        // locked" and silently dropping a detected transaction.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT)")
        db.execSQL(
            "CREATE TABLE wallets (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "icon TEXT NOT NULL, initial_balance INTEGER NOT NULL DEFAULT 0, " +
                "currency TEXT NOT NULL DEFAULT 'IDR', manual_rate_milli INTEGER NOT NULL DEFAULT 0)"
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
        createV2Tables(db)
        createV4Tables(db)
        createV5Tables(db)
        createIndexes(db)
        seedCategories(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v2 adds goals / goal deposits / challenges; existing data is untouched.
        if (oldVersion < 2) createV2Tables(db)
        if (oldVersion < 3) createIndexes(db)
        if (oldVersion < 4) {
            // v4: per-wallet currency + manual rate, pending review queue.
            addColumnIfMissing(db, "wallets", "currency", "TEXT NOT NULL DEFAULT 'IDR'")
            addColumnIfMissing(db, "wallets", "manual_rate_milli", "INTEGER NOT NULL DEFAULT 0")
            createV4Tables(db)
        }
        if (oldVersion < 5) {
            // v5: monthly bill reminders; existing data is untouched.
            createV5Tables(db)
        }
    }

    /** Downgrade guard: keep data, never wipe on older app version. */
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Intentionally no-op: newer tables/columns are ignored by old code.
    }

    private fun addColumnIfMissing(db: SQLiteDatabase, table: String, column: String, def: String) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            var found = false
            while (c.moveToNext()) if (c.getString(1) == column) found = true
            found
        }
        if (!exists) db.execSQL("ALTER TABLE $table ADD COLUMN $column $def")
    }

    private fun createV4Tables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS pending_transactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, " +
                "amount INTEGER NOT NULL, description TEXT NOT NULL DEFAULT '', " +
                "source TEXT NOT NULL DEFAULT '', suggested_category TEXT NOT NULL DEFAULT '', " +
                "date TEXT NOT NULL, created_at INTEGER NOT NULL, dedupe_key TEXT UNIQUE)"
        )
    }

    private fun createV5Tables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS bills (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "amount INTEGER NOT NULL, due_day INTEGER NOT NULL, " +
                "wallet_id INTEGER NOT NULL, category_id INTEGER, " +
                "last_paid_ym TEXT, snoozed_until TEXT, " +
                "created_at INTEGER NOT NULL DEFAULT 0)"
        )
    }

    private fun createV2Tables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, target INTEGER NOT NULL, icon TEXT NOT NULL, " +
                "color_index INTEGER NOT NULL DEFAULT 0, deadline TEXT)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS goal_deposits (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "goal_id INTEGER NOT NULL, wallet_id INTEGER NOT NULL, " +
                "amount INTEGER NOT NULL, date TEXT NOT NULL, note TEXT NOT NULL DEFAULT '')"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS challenges (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, category_ids TEXT NOT NULL DEFAULT '', " +
                "limit_amount INTEGER NOT NULL, period TEXT NOT NULL, " +
                "start_date TEXT NOT NULL, repeat INTEGER NOT NULL DEFAULT 0)"
        )
    }

    private fun createIndexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_date ON transactions(date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_category ON transactions(category_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_wallet ON transactions(wallet_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_deposits_goal ON goal_deposits(goal_id)")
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
                        initialBalance = c.getLong(c.getColumnIndexOrThrow("initial_balance")),
                        currency = c.getColumnIndex("currency").takeIf { it >= 0 }
                            ?.let { c.getString(it) } ?: "IDR",
                        manualRateMilli = c.getColumnIndex("manual_rate_milli").takeIf { it >= 0 }
                            ?.let { c.getLong(it) } ?: 0L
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
                    val ruleIdx = c.getColumnIndexOrThrow("rule_id")
                    val ruleYmIdx = c.getColumnIndexOrThrow("rule_ym")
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
                            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                            ruleId = if (c.isNull(ruleIdx)) null else c.getLong(ruleIdx),
                            ruleYm = if (c.isNull(ruleYmIdx)) null else c.getString(ruleYmIdx)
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
        val recurringRules = mutableListOf<RecurringRule>()
        db.query("recurring_rules", null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                val categoryIdx = c.getColumnIndexOrThrow("category_id")
                recurringRules.add(
                    RecurringRule(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        type = TxType.valueOf(c.getString(c.getColumnIndexOrThrow("type"))),
                        amount = c.getLong(c.getColumnIndexOrThrow("amount")),
                        categoryId = if (c.isNull(categoryIdx)) null else c.getLong(categoryIdx),
                        walletId = c.getLong(c.getColumnIndexOrThrow("wallet_id")),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        dayOfMonth = c.getInt(c.getColumnIndexOrThrow("day_of_month")),
                        lastYm = c.getString(c.getColumnIndexOrThrow("last_ym"))
                    )
                )
            }
        }
        val goals = mutableListOf<Goal>()
        db.query("goals", null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                val deadlineIdx = c.getColumnIndexOrThrow("deadline")
                goals.add(
                    Goal(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        target = c.getLong(c.getColumnIndexOrThrow("target")),
                        icon = c.getString(c.getColumnIndexOrThrow("icon")),
                        colorIndex = c.getInt(c.getColumnIndexOrThrow("color_index")),
                        deadline = if (c.isNull(deadlineIdx)) null else c.getString(deadlineIdx)
                    )
                )
            }
        }
        val goalDeposits = mutableListOf<GoalDeposit>()
        db.query("goal_deposits", null, null, null, null, null, "date DESC, id DESC").use { c ->
            while (c.moveToNext()) {
                goalDeposits.add(
                    GoalDeposit(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        goalId = c.getLong(c.getColumnIndexOrThrow("goal_id")),
                        walletId = c.getLong(c.getColumnIndexOrThrow("wallet_id")),
                        amount = c.getLong(c.getColumnIndexOrThrow("amount")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        note = c.getString(c.getColumnIndexOrThrow("note"))
                    )
                )
            }
        }
        val challenges = mutableListOf<Challenge>()
        db.query("challenges", null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                val csv = c.getString(c.getColumnIndexOrThrow("category_ids"))
                challenges.add(
                    Challenge(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        categoryIds = csv.split(",")
                            .mapNotNull { it.trim().toLongOrNull() },
                        limit = c.getLong(c.getColumnIndexOrThrow("limit_amount")),
                        period = c.getString(c.getColumnIndexOrThrow("period")),
                        startDate = c.getString(c.getColumnIndexOrThrow("start_date")),
                        repeat = c.getInt(c.getColumnIndexOrThrow("repeat")) != 0
                    )
                )
            }
        }
        val pendingTxs = mutableListOf<PendingTx>()
        runCatching {
            db.query("pending_transactions", null, null, null, null, null, "created_at DESC").use { c ->
                while (c.moveToNext()) {
                    pendingTxs.add(
                        PendingTx(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            type = TxType.valueOf(c.getString(c.getColumnIndexOrThrow("type"))),
                            amount = c.getLong(c.getColumnIndexOrThrow("amount")),
                            description = c.getString(c.getColumnIndexOrThrow("description")),
                            source = c.getString(c.getColumnIndexOrThrow("source")),
                            suggestedCategory = c.getString(c.getColumnIndexOrThrow("suggested_category")),
                            date = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("date"))),
                            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                        )
                    )
                }
            }
        }
        val bills = mutableListOf<Bill>()
        runCatching {
            db.query("bills", null, null, null, null, null, "due_day ASC, id ASC").use { c ->
                while (c.moveToNext()) {
                    val categoryIdx = c.getColumnIndexOrThrow("category_id")
                    val paidIdx = c.getColumnIndexOrThrow("last_paid_ym")
                    val snoozeIdx = c.getColumnIndexOrThrow("snoozed_until")
                    bills.add(
                        Bill(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            name = c.getString(c.getColumnIndexOrThrow("name")),
                            amount = c.getLong(c.getColumnIndexOrThrow("amount")),
                            dueDay = c.getInt(c.getColumnIndexOrThrow("due_day")),
                            walletId = c.getLong(c.getColumnIndexOrThrow("wallet_id")),
                            categoryId = if (c.isNull(categoryIdx)) null
                                else c.getLong(categoryIdx),
                            lastPaidYm = if (c.isNull(paidIdx)) null
                                else c.getString(paidIdx),
                            snoozedUntil = if (c.isNull(snoozeIdx)) null
                                else c.getString(snoozeIdx),
                            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                        )
                    )
                }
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
            budgets = budgets,
            recurringRules = recurringRules,
            language = AppLanguage.fromCode(getMeta("language")),
            themeMode = when (getMeta("theme")) {
                "light" -> ThemeMode.LIGHT
                "dark" -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            },
            goals = goals,
            goalDeposits = goalDeposits,
            challenges = challenges,
            reminder = ReminderSettings(
                enabled = getMeta("reminder_enabled") == "1",
                hour = getMeta("reminder_hour")?.toIntOrNull()?.takeIf { it in 0..23 } ?: 20,
                minute = getMeta("reminder_minute")?.toIntOrNull()?.takeIf { it in 0..59 } ?: 0
            ),
            balanceCardTheme = BalanceCardTheme.fromMeta(getMeta("balance_card_theme")),
            balanceCardWallpaper = getMeta("balance_card_wallpaper"),
            glassEffect = getMeta("glass_effect") == "1",
            avatar = getMeta("avatar")?.takeIf { AvatarPackage.isValid(it) } ?: AvatarPackage.INITIAL,
            pendingTxs = pendingTxs,
            bills = bills,
            biometricEnabled = getMeta("biometric_enabled") == "1",
            autoDetectEnabled = getMeta("auto_detect_enabled") == "1"
        )
    }

    // ---------- wallets ----------
    fun addWallet(
        name: String, icon: String, initialBalance: Long,
        currency: String = "IDR", manualRateMilli: Long = 0L
    ): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("initial_balance", initialBalance)
            put("currency", currency.uppercase().take(3).ifBlank { "IDR" })
            put("manual_rate_milli", manualRateMilli.coerceAtLeast(0L))
        }
        return writableDatabase.insert("wallets", null, values)
    }

    fun updateWallet(
        id: Long, name: String, icon: String, initialBalance: Long,
        currency: String = "IDR", manualRateMilli: Long = 0L
    ) {
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("initial_balance", initialBalance)
            put("currency", currency.uppercase().take(3).ifBlank { "IDR" })
            put("manual_rate_milli", manualRateMilli.coerceAtLeast(0L))
        }
        writableDatabase.update("wallets", values, "id=?", arrayOf(id.toString()))
    }

    // ---------- pending review queue (auto-detect) ----------
    /** Insert detected tx for review; dedupe_key makes re-posts idempotent. */
    fun addPendingTx(
        type: TxType, amount: Long, description: String, source: String,
        suggestedCategory: String, date: LocalDate, dedupeKey: String
    ): Long {
        if (amount <= 0L) return -1L
        val values = ContentValues().apply {
            put("type", type.name)
            put("amount", amount)
            put("description", description.take(200))
            put("source", source.take(80))
            put("suggested_category", suggestedCategory.take(60))
            put("date", date.toString())
            put("created_at", System.currentTimeMillis())
            put("dedupe_key", dedupeKey.take(200))
        }
        return writableDatabase.insertWithOnConflict(
            "pending_transactions", null, values, SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    fun deletePendingTx(id: Long) {
        writableDatabase.delete("pending_transactions", "id=?", arrayOf(id.toString()))
    }

    /** Approve a pending tx into a real transaction on [walletId]. */
    fun approvePendingTx(pending: PendingTx, walletId: Long, categoryId: Long?) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            insertTx(db, pending.type, pending.amount, categoryId, walletId, null,
                pending.description, pending.date)
            db.delete("pending_transactions", "id=?", arrayOf(pending.id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Returns false if the wallet still has transactions or goal deposits. */
    fun deleteWallet(id: Long): Boolean {
        val db = writableDatabase
        val used = db.query(
            "transactions", arrayOf("id"), "wallet_id=? OR to_wallet_id=?",
            arrayOf(id.toString(), id.toString()), null, null, "1"
        ).use { it.moveToFirst() }
        if (used) return false
        val inGoal = db.query(
            "goal_deposits", arrayOf("id"), "wallet_id=?",
            arrayOf(id.toString()), null, null, "1"
        ).use { it.moveToFirst() }
        if (inGoal) return false
        db.delete("recurring_rules", "wallet_id=?", arrayOf(id.toString()))
        runCatching { db.delete("bills", "wallet_id=?", arrayOf(id.toString())) }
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
                ruleId = insertRecurringRule(
                    db, type, amount, categoryId, walletId, description,
                    dayOfMonth = date.dayOfMonth, lastYm = YearMonth.from(date)
                )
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

    private fun insertRecurringRule(
        db: SQLiteDatabase, type: TxType, amount: Long, categoryId: Long?,
        walletId: Long, description: String, dayOfMonth: Int, lastYm: YearMonth
    ): Long {
        val ruleValues = ContentValues().apply {
            put("type", type.name)
            put("amount", amount)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("wallet_id", walletId)
            put("description", description)
            put("day_of_month", dayOfMonth.coerceIn(1, 31))
            put("last_ym", lastYm.toString())
        }
        return db.insert("recurring_rules", null, ruleValues)
    }

    /**
     * Create a recurring rule from the Recurring Transactions page, with
     * exactly the same first-run semantics as ticking "repeats every
     * month" in the transaction form: this month's occurrence is recorded
     * right away on the chosen day (clamped to the month length, so a
     * rule for the 31st still fires on Feb 28/29 while keeping day 31),
     * tagged with the rule and this year-month, and last_ym is this
     * month so generateRecurring only starts posting next month. That
     * way the current month is never posted twice.
     */
    fun addRecurringRule(
        type: TxType, amount: Long, categoryId: Long?, walletId: Long,
        description: String, dayOfMonth: Int, today: LocalDate = LocalDate.now()
    ) {
        require(type != TxType.TRANSFER) { "Transaksi berulang tidak bisa berupa pindah saldo" }
        require(amount > 0L) { "Jumlah harus lebih dari 0" }
        val day = dayOfMonth.coerceIn(1, 31)
        val ym = YearMonth.from(today)
        val occurrence = ym.atDay(minOf(day, ym.lengthOfMonth()))
        val db = writableDatabase
        db.beginTransaction()
        try {
            val ruleId = insertRecurringRule(
                db, type, amount, categoryId, walletId, description,
                dayOfMonth = day, lastYm = ym
            )
            insertTx(db, type, amount, categoryId, walletId, null,
                description, occurrence, ruleId, ym.toString())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Edit a recurring rule. Already-generated transactions are untouched. */
    fun updateRecurringRule(
        id: Long, type: TxType, amount: Long, categoryId: Long?, walletId: Long,
        description: String, dayOfMonth: Int
    ) {
        require(type != TxType.TRANSFER) { "Transaksi berulang tidak bisa berupa pindah saldo" }
        require(amount > 0L) { "Jumlah harus lebih dari 0" }
        val values = ContentValues().apply {
            put("type", type.name)
            put("amount", amount)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("wallet_id", walletId)
            put("description", description)
            put("day_of_month", dayOfMonth.coerceIn(1, 31))
        }
        writableDatabase.update("recurring_rules", values, "id=?", arrayOf(id.toString()))
    }

    /**
     * Delete a recurring rule so it stops generating. Transactions it already
     * generated are kept; they are detached from the rule.
     */
    fun deleteRecurringRule(id: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val detach = ContentValues().apply {
                putNull("rule_id")
                putNull("rule_ym")
            }
            db.update("transactions", detach, "rule_id=?", arrayOf(id.toString()))
            db.delete("recurring_rules", "id=?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---------- bills ----------
    private fun checkBill(name: String, amount: Long, dueDay: Int) {
        require(name.isNotBlank()) { "Nama tagihan tidak boleh kosong" }
        require(amount > 0L) { "Jumlah tagihan harus lebih dari 0" }
        require(dueDay in 1..31) { "Tanggal jatuh tempo harus 1-31" }
    }

    fun addBill(
        name: String, amount: Long, dueDay: Int, walletId: Long, categoryId: Long?
    ): Long {
        checkBill(name, amount, dueDay)
        val values = ContentValues().apply {
            put("name", name.trim().take(100))
            put("amount", amount)
            put("due_day", dueDay)
            put("wallet_id", walletId)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            putNull("last_paid_ym")
            putNull("snoozed_until")
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("bills", null, values)
    }

    fun updateBill(
        id: Long, name: String, amount: Long, dueDay: Int,
        walletId: Long, categoryId: Long?
    ) {
        checkBill(name, amount, dueDay)
        val values = ContentValues().apply {
            put("name", name.trim().take(100))
            put("amount", amount)
            put("due_day", dueDay)
            put("wallet_id", walletId)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
        }
        writableDatabase.update("bills", values, "id=?", arrayOf(id.toString()))
    }

    fun deleteBill(id: Long) {
        writableDatabase.delete("bills", "id=?", arrayOf(id.toString()))
    }

    /**
     * Pay a bill: record the expense transaction and stamp the bill as
     * paid for [date]'s month, atomically. [amount] may differ from the
     * bill's nominal (edited in the pay dialog); the bill itself keeps
     * its nominal for next month.
     */
    fun payBill(bill: Bill, amount: Long, date: LocalDate = LocalDate.now()) {
        require(amount > 0L) { "Jumlah tagihan harus lebih dari 0" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            insertTx(db, TxType.EXPENSE, amount, bill.categoryId, bill.walletId,
                null, bill.name, date)
            val values = ContentValues().apply {
                put("last_paid_ym", YearMonth.from(date).toString())
                putNull("snoozed_until")
            }
            db.update("bills", values, "id=?", arrayOf(bill.id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Snooze reminders until [until] (exclusive): no notification before it. */
    fun snoozeBill(id: Long, until: LocalDate) {
        val values = ContentValues().apply { put("snoozed_until", until.toString()) }
        writableDatabase.update("bills", values, "id=?", arrayOf(id.toString()))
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

    // ---------- goals ----------
    private fun checkGoal(name: String, target: Long, deadline: String?) {
        require(name.isNotBlank()) { "Nama target tidak boleh kosong" }
        require(target > 0L) { "Jumlah target harus lebih dari 0" }
        if (deadline != null) {
            try {
                LocalDate.parse(deadline)
            } catch (_: Exception) {
                throw IllegalArgumentException("Tanggal deadline tidak valid")
            }
        }
    }

    fun addGoal(name: String, target: Long, icon: String, colorIndex: Int, deadline: String?): Long {
        checkGoal(name, target, deadline)
        val values = ContentValues().apply {
            put("name", name)
            put("target", target)
            put("icon", icon)
            put("color_index", colorIndex)
            if (deadline == null) putNull("deadline") else put("deadline", deadline)
        }
        return writableDatabase.insert("goals", null, values)
    }

    fun updateGoal(goal: Goal) {
        checkGoal(goal.name, goal.target, goal.deadline)
        val values = ContentValues().apply {
            put("name", goal.name)
            put("target", goal.target)
            put("icon", goal.icon)
            put("color_index", goal.colorIndex)
            if (goal.deadline == null) putNull("deadline") else put("deadline", goal.deadline)
        }
        writableDatabase.update("goals", values, "id=?", arrayOf(goal.id.toString()))
    }

    /** Deposits go too, which refunds their wallets (balance derives from deposits). */
    fun deleteGoal(id: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("goal_deposits", "goal_id=?", arrayOf(id.toString()))
            db.delete("goals", "id=?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** amount is signed: deposit > 0, withdrawal < 0. */
    fun addGoalDeposit(goalId: Long, walletId: Long, amount: Long, date: String, note: String): Long {
        require(amount != 0L) { "Jumlah tidak boleh 0" }
        require(amount in -999_999_999_999_999L..999_999_999_999_999L) {
            "Jumlah tidak masuk akal"
        }
        try {
            LocalDate.parse(date)
        } catch (_: Exception) {
            throw IllegalArgumentException("Tanggal tidak valid")
        }
        val values = ContentValues().apply {
            put("goal_id", goalId)
            put("wallet_id", walletId)
            put("amount", amount)
            put("date", date)
            put("note", note)
        }
        return writableDatabase.insert("goal_deposits", null, values)
    }

    fun deleteGoalDeposit(id: Long) {
        writableDatabase.delete("goal_deposits", "id=?", arrayOf(id.toString()))
    }

    // ---------- challenges ----------
    fun addChallenge(
        name: String, categoryIds: List<Long>, limit: Long,
        period: String, startDate: String, repeat: Boolean
    ): Long {
        require(name.isNotBlank()) { "Nama tantangan tidak boleh kosong" }
        require(limit > 0L) { "Batas tantangan harus lebih dari 0" }
        require(period == "weekly" || period == "monthly") { "Periode tantangan tidak dikenal" }
        try {
            LocalDate.parse(startDate)
        } catch (_: Exception) {
            throw IllegalArgumentException("Tanggal mulai tidak valid")
        }
        val values = ContentValues().apply {
            put("name", name)
            put("category_ids", categoryIds.distinct().joinToString(","))
            put("limit_amount", limit)
            put("period", period)
            put("start_date", startDate)
            put("repeat", if (repeat) 1 else 0)
        }
        return writableDatabase.insert("challenges", null, values)
    }

    fun deleteChallenge(id: Long) {
        writableDatabase.delete("challenges", "id=?", arrayOf(id.toString()))
    }

    // ---------- backup / restore / wipe ----------
    fun exportJson(): String {
        val snap = snapshot()
        val root = JSONObject()
        root.put("app", "UangKu")
        root.put("version", 3)
        root.put("userName", snap.userName)
        root.put("hideBalanceDefault", snap.hideBalanceDefault)
        root.put("language", snap.language.code)
        root.put(
            "theme", when (snap.themeMode) {
                ThemeMode.LIGHT -> "light"
                ThemeMode.DARK -> "dark"
                ThemeMode.SYSTEM -> "system"
            }
        )
        root.put("wallets", JSONArray().apply {
            for (w in snap.wallets) put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("icon", w.icon)
                put("initialBalance", w.initialBalance)
                put("currency", w.currency); put("manualRateMilli", w.manualRateMilli)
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
                if (t.ruleId != null) put("ruleId", t.ruleId)
                if (t.ruleYm != null) put("ruleYm", t.ruleYm)
            })
        })
        root.put("budgets", JSONArray().apply {
            for (b in snap.budgets) put(JSONObject().apply {
                if (b.categoryId != null) put("categoryId", b.categoryId)
                put("limit", b.limit)
            })
        })
        root.put("recurringRules", JSONArray().apply {
            for (r in snap.recurringRules) put(JSONObject().apply {
                put("id", r.id); put("type", r.type.name); put("amount", r.amount)
                if (r.categoryId != null) put("categoryId", r.categoryId)
                put("walletId", r.walletId)
                put("description", r.description)
                put("dayOfMonth", r.dayOfMonth)
                put("lastYm", r.lastYm)
            })
        })
        root.put("goals", JSONArray().apply {
            for (g in snap.goals) put(JSONObject().apply {
                put("id", g.id); put("name", g.name); put("target", g.target)
                put("icon", g.icon); put("colorIndex", g.colorIndex)
                if (g.deadline != null) put("deadline", g.deadline)
            })
        })
        root.put("goalDeposits", JSONArray().apply {
            for (d in snap.goalDeposits) put(JSONObject().apply {
                put("id", d.id); put("goalId", d.goalId); put("walletId", d.walletId)
                put("amount", d.amount); put("date", d.date); put("note", d.note)
            })
        })
        root.put("challenges", JSONArray().apply {
            for (ch in snap.challenges) put(JSONObject().apply {
                put("id", ch.id); put("name", ch.name)
                put("categoryIds", JSONArray().apply { for (cid in ch.categoryIds) put(cid) })
                put("limit", ch.limit); put("period", ch.period)
                put("startDate", ch.startDate); put("repeat", ch.repeat)
            })
        })
        root.put("bills", JSONArray().apply {
            for (b in snap.bills) put(JSONObject().apply {
                put("id", b.id); put("name", b.name); put("amount", b.amount)
                put("dueDay", b.dueDay); put("walletId", b.walletId)
                if (b.categoryId != null) put("categoryId", b.categoryId)
                if (b.lastPaidYm != null) put("lastPaidYm", b.lastPaidYm)
                if (b.snoozedUntil != null) put("snoozedUntil", b.snoozedUntil)
                put("createdAt", b.createdAt)
            })
        })
        root.put("reminderEnabled", snap.reminderEnabled)
        root.put("reminderHour", snap.reminderHour)
        root.put("reminderMinute", snap.reminderMinute)
        root.put("balanceCardTheme", snap.balanceCardTheme.metaValue)
        root.put("glassEffect", snap.glassEffect)
        root.put("avatar", snap.avatar)
        // Custom avatar photo lives in filesDir, outside the DB; embed
        // it (512px JPEG, tens of KB) so a restore after reinstall or
        // on another package brings the photo back instead of silently
        // falling back to the initial letter.
        if (AvatarPackage.isPhoto(snap.avatar)) {
            runCatching {
                val file = AvatarPackage.photoFile(appContext)
                if (file.isFile && file.length() in 1..2_000_000L) {
                    root.put(
                        "avatarPhoto",
                        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                    )
                }
            }
        }
        // Custom card wallpaper: same filesDir-outside-DB pattern as
        // the avatar photo, so embed it too or a restore loses it.
        // Always write the timestamp key (null = no wallpaper) so
        // import can tell "removed" apart from an old backup that
        // predates this field.
        root.put(
            "balanceCardWallpaper",
            snap.balanceCardWallpaper ?: JSONObject.NULL
        )
        if (snap.balanceCardWallpaper != null) {
            runCatching {
                val file = CardWallpaper.file(appContext)
                if (file.isFile && file.length() in 1..3_000_000L) {
                    root.put(
                        "cardWallpaper",
                        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                    )
                }
            }
        }
        // Last online exchange rates (meta), so a restore keeps Total
        // Assets converted without needing to fetch again.
        val onlineRates = JSONObject()
        SupportedCurrencies.filter { it != "IDR" }.forEach { code ->
            storedOnlineRateMilli(this, code)?.let { onlineRates.put(code, it) }
        }
        if (onlineRates.length() > 0) {
            root.put("onlineRates", onlineRates)
            getMeta(META_RATES_UPDATED_AT)?.toLongOrNull()
                ?.let { root.put("onlineRatesUpdatedAt", it) }
            getMeta(META_RATES_SOURCE)?.let { root.put("onlineRatesSource", it) }
        }
        return root.toString(2)
    }

    // ----- import validation helpers: everything is checked BEFORE any data is touched -----

    private fun invalid(message: String): Nothing =
        throw IllegalArgumentException("File backup tidak valid: $message")

    private fun reqArray(root: JSONObject, key: String): JSONArray {
        val value = root.opt(key) ?: invalid("bagian \"$key\" tidak ada")
        return value as? JSONArray ?: invalid("bagian \"$key\" bukan daftar")
    }

    private fun optArray(root: JSONObject, key: String): JSONArray {
        val value = root.opt(key) ?: return JSONArray()
        if (value == JSONObject.NULL) return JSONArray()
        return value as? JSONArray ?: invalid("bagian \"$key\" bukan daftar")
    }

    private fun reqObject(array: JSONArray, index: Int, what: String): JSONObject =
        array.opt(index) as? JSONObject ?: invalid("$what ke-${index + 1} bukan objek")

    private fun reqLong(obj: JSONObject, key: String, what: String): Long {
        val value = obj.opt(key) ?: invalid("$what: \"$key\" tidak ada")
        val number = value as? Number ?: invalid("$what: \"$key\" bukan angka")
        val asDouble = number.toDouble()
        if (asDouble.isNaN() || asDouble.isInfinite() || asDouble != kotlin.math.floor(asDouble)) {
            invalid("$what: \"$key\" bukan bilangan bulat")
        }
        return number.toLong()
    }

    private fun optLong(obj: JSONObject, key: String, what: String): Long? {
        val value = obj.opt(key) ?: return null
        if (value == JSONObject.NULL) return null
        return reqLong(obj, key, what)
    }

    private fun reqString(obj: JSONObject, key: String, what: String, maxLength: Int = 200): String {
        val value = obj.opt(key) ?: invalid("$what: \"$key\" tidak ada")
        val text = value as? String ?: invalid("$what: \"$key\" bukan teks")
        if (text.length > maxLength) invalid("$what: \"$key\" terlalu panjang")
        return text
    }

    private fun optString(
        obj: JSONObject, key: String, what: String, default: String, maxLength: Int = 500
    ): String {
        val value = obj.opt(key) ?: return default
        if (value == JSONObject.NULL) return default
        val text = value as? String ?: invalid("$what: \"$key\" bukan teks")
        if (text.length > maxLength) invalid("$what: \"$key\" terlalu panjang")
        return text
    }

    private fun optBool(
        obj: JSONObject, key: String, what: String, default: Boolean = false
    ): Boolean {
        val value = obj.opt(key) ?: return default
        if (value == JSONObject.NULL) return default
        return value as? Boolean ?: invalid("$what: \"$key\" bukan true/false")
    }

    private fun optStringOrNull(
        obj: JSONObject, key: String, what: String, maxLength: Int = 500
    ): String? {
        val value = obj.opt(key) ?: return null
        if (value == JSONObject.NULL) return null
        val text = value as? String ?: invalid("$what: \"$key\" bukan teks")
        if (text.length > maxLength) invalid("$what: \"$key\" terlalu panjang")
        return text
    }

    private fun parseDate(text: String, what: String): LocalDate {
        val date = try {
            LocalDate.parse(text)
        } catch (_: Exception) {
            invalid("$what: tanggal tidak valid")
        }
        if (date.year < 2000 || date.year > 2100) invalid("$what: tanggal tidak masuk akal")
        return date
    }

    private fun reqType(obj: JSONObject, what: String): TxType {
        val name = reqString(obj, "type", what, 20)
        return try {
            TxType.valueOf(name)
        } catch (_: IllegalArgumentException) {
            invalid("$what: jenis \"$name\" tidak dikenal")
        }
    }

    private fun checkAmount(amount: Long, what: String) {
        if (amount <= 0L || amount > 999_999_999_999_999L) {
            invalid("$what: jumlah tidak masuk akal")
        }
    }

    /**
     * Replaces all data with the backup content.
     *
     * Safety: the whole file is parsed and validated (types, required fields,
     * sane values, referential integrity) before anything is deleted, and the
     * replacement itself runs in a single DB transaction. A corrupt file
     * therefore aborts with the current data completely untouched.
     * Old v1/v2 backups (without goals/challenges/reminder) still import fine,
     * with those parts defaulting to empty / reminder off at 20:00.
     */
    fun importJson(text: String) {
        if (text.length > 20_000_000) invalid("file terlalu besar")
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            invalid("bukan file JSON")
        }
        if (root.opt("app") != "UangKu") invalid("bukan file backup UangKu")
        val version = optLong(root, "version", "backup") ?: 1L
        if (version < 1L || version > 3L) invalid("versi backup $version tidak didukung")
        val userName = optString(root, "userName", "backup", "", 100)
        val hideBalanceDefault = optBool(root, "hideBalanceDefault", "backup")
        val language = optString(root, "language", "backup", "id", 8)
        if (AppLanguage.entries.none { it.code == language }) invalid("bahasa backup tidak dikenal")
        val theme = optString(root, "theme", "backup", "system", 8)
        if (theme !in listOf("light", "dark", "system")) invalid("tema backup tidak dikenal")
        val reminderEnabled = optBool(root, "reminderEnabled", "backup")
        val reminderHour = optLong(root, "reminderHour", "backup") ?: 20L
        if (reminderHour < 0L || reminderHour > 23L) invalid("jam pengingat tidak valid")
        val reminderMinute = optLong(root, "reminderMinute", "backup") ?: 0L
        if (reminderMinute < 0L || reminderMinute > 59L) invalid("menit pengingat tidak valid")
        // Absent in older backups -> original indigo card.
        val balanceCardTheme = optString(
            root, "balanceCardTheme", "backup", BalanceCardTheme.INDIGO.metaValue, 16
        )
        if (BalanceCardTheme.entries.none { it.metaValue == balanceCardTheme }) {
            invalid("tema kartu saldo backup tidak dikenal")
        }
        // Absent in older backups -> glass effect off (the default).
        val glassEffect = optBool(root, "glassEffect", "backup", default = false)
        // Absent in older backups -> initial-letter avatar.
        val avatar = optString(root, "avatar", "backup", AvatarPackage.INITIAL, 32)
        if (!AvatarPackage.isValid(avatar)) invalid("avatar backup tidak dikenal")
        // Custom avatar photo (base64 JPEG), absent in older backups.
        // Validated here, written to filesDir only after the DB
        // transaction commits, so a failed restore touches nothing.
        val avatarPhotoBytes: ByteArray? =
            optStringOrNull(root, "avatarPhoto", "backup", 3_000_000)?.let { encoded ->
                val bytes = runCatching {
                    Base64.decode(encoded, Base64.NO_WRAP)
                }.getOrNull() ?: invalid("foto avatar backup rusak")
                if (bytes.size !in 3..2_000_000 ||
                    bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()
                ) invalid("foto avatar backup tidak valid")
                bytes
            }
        // Custom card wallpaper (base64 JPEG + meta timestamp).
        // Key absent = old backup, keep current wallpaper untouched;
        // explicit null = wallpaper removed, clear it on restore.
        val wallpaperKeyPresent = root.has("balanceCardWallpaper")
        val wallpaperTimestamp: String? =
            if (wallpaperKeyPresent &&
                root.opt("balanceCardWallpaper") != JSONObject.NULL
            ) {
                val ts = optStringOrNull(root, "balanceCardWallpaper", "backup", 20)
                    ?: invalid("wallpaper backup tidak valid")
                if (ts.isEmpty() || ts.any { !it.isDigit() }) {
                    invalid("wallpaper backup tidak valid")
                }
                ts
            } else null
        val cardWallpaperBytes: ByteArray? =
            optStringOrNull(root, "cardWallpaper", "backup", 4_500_000)?.let { encoded ->
                val bytes = runCatching {
                    Base64.decode(encoded, Base64.NO_WRAP)
                }.getOrNull() ?: invalid("wallpaper kartu backup rusak")
                if (bytes.size !in 3..3_000_000 ||
                    bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()
                ) invalid("wallpaper kartu backup tidak valid")
                bytes
            }
        // Last online exchange rates; absent in older backups -> none.
        val onlineRates = mutableMapOf<String, Long>()
        val onlineRatesJson = root.opt("onlineRates")
        if (onlineRatesJson != null && onlineRatesJson != JSONObject.NULL) {
            val obj = onlineRatesJson as? JSONObject
                ?: invalid("bagian \"onlineRates\" bukan objek")
            val keys = obj.keys()
            while (keys.hasNext()) {
                val code = keys.next().uppercase()
                if (code !in SupportedCurrencies || code == "IDR") {
                    invalid("mata uang kurs backup tidak dikenal")
                }
                val milli = optLong(obj, code, "kurs") ?: invalid("kurs $code kosong")
                if (milli !in 1L..1_000_000_000_000L) invalid("kurs $code tidak masuk akal")
                onlineRates[code] = milli
            }
        }
        val onlineRatesUpdatedAt = optLong(root, "onlineRatesUpdatedAt", "backup")
        if (onlineRatesUpdatedAt != null &&
            (onlineRatesUpdatedAt < 0L || onlineRatesUpdatedAt > 4_102_444_800_000L)
        ) invalid("waktu kurs backup tidak valid")
        val onlineRatesSource = optStringOrNull(root, "onlineRatesSource", "backup", 40)

        // ---- wallets ----
        val walletsJson = reqArray(root, "wallets")
        if (walletsJson.length() > 1000) invalid("terlalu banyak dompet")
        val wallets = mutableListOf<Wallet>()
        val walletIds = mutableSetOf<Long>()
        for (i in 0 until walletsJson.length()) {
            val w = reqObject(walletsJson, i, "dompet")
            val id = reqLong(w, "id", "dompet")
            if (id <= 0L || !walletIds.add(id)) invalid("id dompet duplikat/tidak valid")
            val name = reqString(w, "name", "dompet", 100)
            if (name.isBlank()) invalid("nama dompet kosong")
            val initial = optLong(w, "initialBalance", "dompet") ?: 0L
            if (initial < -999_999_999_999_999L || initial > 999_999_999_999_999L) {
                invalid("saldo awal dompet tidak masuk akal")
            }
            wallets.add(
                Wallet(
                    id, name, optString(w, "icon", "dompet", "👛", 16), initial,
                    currency = optString(w, "currency", "dompet", "IDR", 3).uppercase()
                        .filter { it.isLetter() }.take(3).ifBlank { "IDR" },
                    manualRateMilli = (optLong(w, "manualRateMilli", "dompet") ?: 0L)
                        .coerceIn(0L, 999_999_999_999L)
                )
            )
        }

        // ---- categories ----
        val categoriesJson = reqArray(root, "categories")
        if (categoriesJson.length() > 1000) invalid("terlalu banyak kategori")
        val categories = mutableListOf<Category>()
        val categoryById = mutableMapOf<Long, Category>()
        for (i in 0 until categoriesJson.length()) {
            val c = reqObject(categoriesJson, i, "kategori")
            val id = reqLong(c, "id", "kategori")
            if (id <= 0L || categoryById.containsKey(id)) invalid("id kategori duplikat/tidak valid")
            val name = reqString(c, "name", "kategori", 100)
            if (name.isBlank()) invalid("nama kategori kosong")
            val type = reqType(c, "kategori")
            if (type == TxType.TRANSFER) invalid("kategori tidak boleh berjenis pindah saldo")
            val category = Category(
                id, name, optString(c, "icon", "kategori", "📦", 16), type,
                optBool(c, "hidden", "kategori"), optBool(c, "isDefault", "kategori")
            )
            categories.add(category)
            categoryById[id] = category
        }

        // ---- recurring rules (absent in v1 backups) ----
        val rulesJson = optArray(root, "recurringRules")
        if (rulesJson.length() > 1000) invalid("terlalu banyak transaksi berulang")
        val rules = mutableListOf<RecurringRule>()
        val ruleIds = mutableSetOf<Long>()
        for (i in 0 until rulesJson.length()) {
            val r = reqObject(rulesJson, i, "transaksi berulang")
            val id = reqLong(r, "id", "transaksi berulang")
            if (id <= 0L || !ruleIds.add(id)) invalid("id transaksi berulang duplikat/tidak valid")
            val type = reqType(r, "transaksi berulang")
            if (type == TxType.TRANSFER) invalid("transaksi berulang tidak boleh pindah saldo")
            val amount = reqLong(r, "amount", "transaksi berulang")
            checkAmount(amount, "transaksi berulang")
            val categoryId = optLong(r, "categoryId", "transaksi berulang")
            if (categoryId != null) {
                val category = categoryById[categoryId]
                    ?: invalid("transaksi berulang merujuk kategori yang tidak ada")
                if (category.type != type) invalid("kategori transaksi berulang tidak cocok jenisnya")
            }
            val walletId = reqLong(r, "walletId", "transaksi berulang")
            if (walletId !in walletIds) invalid("transaksi berulang merujuk dompet yang tidak ada")
            val day = reqLong(r, "dayOfMonth", "transaksi berulang")
            if (day < 1L || day > 31L) invalid("tanggal transaksi berulang harus 1-31")
            val lastYm = reqString(r, "lastYm", "transaksi berulang", 10)
            val parsedYm = try {
                YearMonth.parse(lastYm)
            } catch (_: Exception) {
                invalid("bulan terakhir transaksi berulang tidak valid")
            }
            if (parsedYm.year < 2000 || parsedYm.year > 2100) {
                invalid("bulan terakhir transaksi berulang tidak masuk akal")
            }
            rules.add(
                RecurringRule(
                    id, type, amount, categoryId, walletId,
                    optString(r, "description", "transaksi berulang", ""),
                    day.toInt(), lastYm
                )
            )
        }

        // ---- transactions ----
        val transactionsJson = reqArray(root, "transactions")
        if (transactionsJson.length() > 200_000) invalid("terlalu banyak transaksi")
        val transactions = mutableListOf<Tx>()
        val txIds = mutableSetOf<Long>()
        val ruleOccurrences = mutableSetOf<Pair<Long, String>>()
        for (i in 0 until transactionsJson.length()) {
            val t = reqObject(transactionsJson, i, "transaksi")
            val id = reqLong(t, "id", "transaksi")
            if (id <= 0L || !txIds.add(id)) invalid("id transaksi duplikat/tidak valid")
            val type = reqType(t, "transaksi")
            val amount = reqLong(t, "amount", "transaksi")
            checkAmount(amount, "transaksi")
            val categoryId = optLong(t, "categoryId", "transaksi")
            val walletId = reqLong(t, "walletId", "transaksi")
            if (walletId !in walletIds) invalid("transaksi merujuk dompet yang tidak ada")
            val toWalletId = optLong(t, "toWalletId", "transaksi")
            if (type == TxType.TRANSFER) {
                if (toWalletId == null || toWalletId !in walletIds) {
                    invalid("pindah saldo merujuk dompet tujuan yang tidak ada")
                }
                if (toWalletId == walletId) invalid("pindah saldo ke dompet yang sama")
            } else {
                if (toWalletId != null) invalid("transaksi biasa tidak boleh punya dompet tujuan")
                if (categoryId == null) invalid("transaksi tidak punya kategori")
                val category = categoryById[categoryId]
                    ?: invalid("transaksi merujuk kategori yang tidak ada")
                if (category.type != type) invalid("kategori transaksi tidak cocok jenisnya")
            }
            if (type == TxType.TRANSFER && categoryId != null && categoryId !in categoryById) {
                invalid("transaksi merujuk kategori yang tidak ada")
            }
            val dateText = reqString(t, "date", "transaksi", 12)
            val date = try {
                LocalDate.parse(dateText)
            } catch (_: Exception) {
                invalid("tanggal transaksi tidak valid")
            }
            if (date.year < 2000 || date.year > 2100) invalid("tanggal transaksi tidak masuk akal")
            val createdAt = optLong(t, "createdAt", "transaksi") ?: 0L
            if (createdAt < 0L) invalid("waktu transaksi tidak valid")
            val ruleId = optLong(t, "ruleId", "transaksi")
            val ruleYm = if (t.opt("ruleYm") == null || t.opt("ruleYm") == JSONObject.NULL) null
            else reqString(t, "ruleYm", "transaksi", 10)
            if (ruleId != null) {
                if (ruleId !in ruleIds) invalid("transaksi merujuk aturan berulang yang tidak ada")
                if (ruleYm == null) invalid("transaksi berulang tidak punya penanda bulan")
                try {
                    YearMonth.parse(ruleYm)
                } catch (_: Exception) {
                    invalid("penanda bulan transaksi berulang tidak valid")
                }
                if (!ruleOccurrences.add(ruleId to ruleYm)) {
                    invalid("transaksi berulang duplikat untuk bulan yang sama")
                }
            }
            transactions.add(
                Tx(
                    id, type, amount, categoryId, walletId, toWalletId,
                    optString(t, "description", "transaksi", ""), date, createdAt,
                    ruleId, ruleYm
                )
            )
        }

        // ---- budgets ----
        val budgetsJson = optArray(root, "budgets")
        if (budgetsJson.length() > 1000) invalid("terlalu banyak budget")
        val budgets = mutableListOf<Budget>()
        val budgetCategoryIds = mutableSetOf<Long?>()
        for (i in 0 until budgetsJson.length()) {
            val b = reqObject(budgetsJson, i, "budget")
            val categoryId = optLong(b, "categoryId", "budget")
            if (categoryId != null && categoryId !in categoryById) {
                invalid("budget merujuk kategori yang tidak ada")
            }
            if (!budgetCategoryIds.add(categoryId)) invalid("budget duplikat untuk kategori yang sama")
            val limit = reqLong(b, "limit", "budget")
            checkAmount(limit, "budget")
            budgets.add(Budget(0L, categoryId, limit))
        }

        // ---- goals (absent in v1/v2 backups) ----
        val goalsJson = optArray(root, "goals")
        if (goalsJson.length() > 1000) invalid("terlalu banyak target tabungan")
        val goals = mutableListOf<Goal>()
        val goalIds = mutableSetOf<Long>()
        for (i in 0 until goalsJson.length()) {
            val g = reqObject(goalsJson, i, "target tabungan")
            val id = reqLong(g, "id", "target tabungan")
            if (id <= 0L || !goalIds.add(id)) invalid("id target tabungan duplikat/tidak valid")
            val name = reqString(g, "name", "target tabungan", 100)
            if (name.isBlank()) invalid("nama target tabungan kosong")
            val target = reqLong(g, "target", "target tabungan")
            checkAmount(target, "target tabungan")
            val colorIndex = optLong(g, "colorIndex", "target tabungan") ?: 0L
            if (colorIndex < 0L || colorIndex > 9999L) invalid("warna target tabungan tidak valid")
            val deadline = optStringOrNull(g, "deadline", "target tabungan", 12)
            if (deadline != null) parseDate(deadline, "target tabungan")
            goals.add(
                Goal(
                    id, name, target, optString(g, "icon", "target tabungan", "🎯", 16),
                    colorIndex.toInt(), deadline
                )
            )
        }

        // ---- goal deposits (absent in v1/v2 backups) ----
        val depositsJson = optArray(root, "goalDeposits")
        if (depositsJson.length() > 200_000) invalid("terlalu banyak setoran target")
        val goalDeposits = mutableListOf<GoalDeposit>()
        val depositIds = mutableSetOf<Long>()
        for (i in 0 until depositsJson.length()) {
            val d = reqObject(depositsJson, i, "setoran target")
            val id = reqLong(d, "id", "setoran target")
            if (id <= 0L || !depositIds.add(id)) invalid("id setoran target duplikat/tidak valid")
            val goalId = reqLong(d, "goalId", "setoran target")
            if (goalId !in goalIds) invalid("setoran merujuk target tabungan yang tidak ada")
            val walletId = reqLong(d, "walletId", "setoran target")
            if (walletId !in walletIds) invalid("setoran merujuk dompet yang tidak ada")
            val amount = reqLong(d, "amount", "setoran target")
            if (amount == 0L || amount < -999_999_999_999_999L ||
                amount > 999_999_999_999_999L
            ) {
                invalid("jumlah setoran target tidak masuk akal")
            }
            val dateText = reqString(d, "date", "setoran target", 12)
            parseDate(dateText, "setoran target")
            goalDeposits.add(
                GoalDeposit(
                    id, goalId, walletId, amount, dateText,
                    optString(d, "note", "setoran target", "")
                )
            )
        }

        // ---- challenges (absent in v1/v2 backups) ----
        val challengesJson = optArray(root, "challenges")
        if (challengesJson.length() > 1000) invalid("terlalu banyak tantangan")
        val challenges = mutableListOf<Challenge>()
        val challengeIds = mutableSetOf<Long>()
        for (i in 0 until challengesJson.length()) {
            val ch = reqObject(challengesJson, i, "tantangan")
            val id = reqLong(ch, "id", "tantangan")
            if (id <= 0L || !challengeIds.add(id)) invalid("id tantangan duplikat/tidak valid")
            val name = reqString(ch, "name", "tantangan", 100)
            if (name.isBlank()) invalid("nama tantangan kosong")
            val categoryIdsJson = optArray(ch, "categoryIds")
            if (categoryIdsJson.length() > 1000) invalid("terlalu banyak kategori tantangan")
            val categoryIds = mutableListOf<Long>()
            for (j in 0 until categoryIdsJson.length()) {
                val raw = categoryIdsJson.opt(j)
                val number = raw as? Number
                    ?: invalid("kategori tantangan bukan angka")
                val asDouble = number.toDouble()
                if (asDouble.isNaN() || asDouble.isInfinite() ||
                    asDouble != kotlin.math.floor(asDouble)
                ) {
                    invalid("kategori tantangan bukan bilangan bulat")
                }
                val categoryId = number.toLong()
                val category = categoryById[categoryId]
                    ?: invalid("tantangan merujuk kategori yang tidak ada")
                if (category.type != TxType.EXPENSE) {
                    invalid("kategori tantangan harus kategori pengeluaran")
                }
                if (categoryId in categoryIds) invalid("kategori tantangan duplikat")
                categoryIds.add(categoryId)
            }
            val limit = reqLong(ch, "limit", "tantangan")
            checkAmount(limit, "tantangan")
            val period = reqString(ch, "period", "tantangan", 20)
            if (period != "weekly" && period != "monthly") {
                invalid("periode tantangan tidak dikenal")
            }
            val startDate = reqString(ch, "startDate", "tantangan", 12)
            parseDate(startDate, "tantangan")
            challenges.add(
                Challenge(
                    id, name, categoryIds, limit, period, startDate,
                    optBool(ch, "repeat", "tantangan")
                )
            )
        }

        // ---- bills (absent in older backups) ----
        val billsJson = optArray(root, "bills")
        if (billsJson.length() > 1000) invalid("terlalu banyak tagihan")
        val bills = mutableListOf<Bill>()
        val billIds = mutableSetOf<Long>()
        for (i in 0 until billsJson.length()) {
            val b = reqObject(billsJson, i, "tagihan")
            val id = reqLong(b, "id", "tagihan")
            if (id <= 0L || !billIds.add(id)) invalid("id tagihan duplikat/tidak valid")
            val name = reqString(b, "name", "tagihan", 100)
            if (name.isBlank()) invalid("nama tagihan kosong")
            val amount = reqLong(b, "amount", "tagihan")
            checkAmount(amount, "tagihan")
            val dueDay = reqLong(b, "dueDay", "tagihan")
            if (dueDay < 1L || dueDay > 31L) invalid("tanggal jatuh tempo tagihan harus 1-31")
            val walletId = reqLong(b, "walletId", "tagihan")
            if (walletId !in walletIds) invalid("tagihan merujuk dompet yang tidak ada")
            val categoryId = optLong(b, "categoryId", "tagihan")
            if (categoryId != null) {
                val category = categoryById[categoryId]
                    ?: invalid("tagihan merujuk kategori yang tidak ada")
                if (category.type != TxType.EXPENSE) {
                    invalid("kategori tagihan harus kategori pengeluaran")
                }
            }
            val lastPaidYm = optStringOrNull(b, "lastPaidYm", "tagihan", 10)
            if (lastPaidYm != null) {
                val parsed = try {
                    YearMonth.parse(lastPaidYm)
                } catch (_: Exception) {
                    invalid("bulan terakhir tagihan dibayar tidak valid")
                }
                if (parsed.year < 2000 || parsed.year > 2100) {
                    invalid("bulan terakhir tagihan dibayar tidak masuk akal")
                }
            }
            val snoozedUntil = optStringOrNull(b, "snoozedUntil", "tagihan", 12)
            if (snoozedUntil != null) parseDate(snoozedUntil, "tagihan")
            val createdAt = optLong(b, "createdAt", "tagihan") ?: 0L
            if (createdAt < 0L) invalid("waktu tagihan tidak valid")
            bills.add(
                Bill(id, name, amount, dueDay.toInt(), walletId, categoryId,
                    lastPaidYm, snoozedUntil, createdAt)
            )
        }

        // ---- everything validated: replace atomically in one transaction ----
        var importCommitted = false
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("recurring_rules", null, null)
            db.delete("budgets", null, null)
            db.delete("goal_deposits", null, null)
            db.delete("goals", null, null)
            db.delete("challenges", null, null)
            runCatching { db.delete("bills", null, null) }
            db.delete("wallets", null, null)
            db.delete("categories", null, null)

            for (w in wallets) {
                val rowId = db.insert("wallets", null, ContentValues().apply {
                    put("id", w.id); put("name", w.name); put("icon", w.icon)
                    put("initial_balance", w.initialBalance)
                    put("currency", w.currency); put("manual_rate_milli", w.manualRateMilli)
                })
                if (rowId == -1L) invalid("gagal menulis dompet")
            }
            for (c in categories) {
                val rowId = db.insert("categories", null, ContentValues().apply {
                    put("id", c.id); put("name", c.name); put("icon", c.icon)
                    put("type", c.type.name)
                    put("hidden", if (c.hidden) 1 else 0)
                    put("is_default", if (c.isDefault) 1 else 0)
                })
                if (rowId == -1L) invalid("gagal menulis kategori")
            }
            for (r in rules) {
                val rowId = db.insert("recurring_rules", null, ContentValues().apply {
                    put("id", r.id); put("type", r.type.name); put("amount", r.amount)
                    if (r.categoryId == null) putNull("category_id")
                    else put("category_id", r.categoryId)
                    put("wallet_id", r.walletId)
                    put("description", r.description)
                    put("day_of_month", r.dayOfMonth)
                    put("last_ym", r.lastYm)
                })
                if (rowId == -1L) invalid("gagal menulis transaksi berulang")
            }
            for (t in transactions) {
                val rowId = db.insert("transactions", null, ContentValues().apply {
                    put("id", t.id); put("type", t.type.name); put("amount", t.amount)
                    if (t.categoryId == null) putNull("category_id")
                    else put("category_id", t.categoryId)
                    put("wallet_id", t.walletId)
                    if (t.toWalletId == null) putNull("to_wallet_id")
                    else put("to_wallet_id", t.toWalletId)
                    put("description", t.description)
                    put("date", t.date.toString())
                    put("created_at", t.createdAt)
                    if (t.ruleId == null) putNull("rule_id") else put("rule_id", t.ruleId)
                    if (t.ruleYm == null) putNull("rule_ym") else put("rule_ym", t.ruleYm)
                })
                if (rowId == -1L) invalid("gagal menulis transaksi")
            }
            for (b in budgets) {
                val rowId = db.insert("budgets", null, ContentValues().apply {
                    if (b.categoryId == null) putNull("category_id")
                    else put("category_id", b.categoryId)
                    put("limit_amount", b.limit)
                })
                if (rowId == -1L) invalid("gagal menulis budget")
            }
            for (g in goals) {
                val rowId = db.insert("goals", null, ContentValues().apply {
                    put("id", g.id); put("name", g.name); put("target", g.target)
                    put("icon", g.icon); put("color_index", g.colorIndex)
                    if (g.deadline == null) putNull("deadline") else put("deadline", g.deadline)
                })
                if (rowId == -1L) invalid("gagal menulis target tabungan")
            }
            for (d in goalDeposits) {
                val rowId = db.insert("goal_deposits", null, ContentValues().apply {
                    put("id", d.id); put("goal_id", d.goalId); put("wallet_id", d.walletId)
                    put("amount", d.amount); put("date", d.date); put("note", d.note)
                })
                if (rowId == -1L) invalid("gagal menulis setoran target")
            }
            for (ch in challenges) {
                val rowId = db.insert("challenges", null, ContentValues().apply {
                    put("id", ch.id); put("name", ch.name)
                    put("category_ids", ch.categoryIds.joinToString(","))
                    put("limit_amount", ch.limit); put("period", ch.period)
                    put("start_date", ch.startDate)
                    put("repeat", if (ch.repeat) 1 else 0)
                })
                if (rowId == -1L) invalid("gagal menulis tantangan")
            }
            for (b in bills) {
                val rowId = db.insert("bills", null, ContentValues().apply {
                    put("id", b.id); put("name", b.name); put("amount", b.amount)
                    put("due_day", b.dueDay); put("wallet_id", b.walletId)
                    if (b.categoryId == null) putNull("category_id")
                    else put("category_id", b.categoryId)
                    if (b.lastPaidYm == null) putNull("last_paid_ym")
                    else put("last_paid_ym", b.lastPaidYm)
                    if (b.snoozedUntil == null) putNull("snoozed_until")
                    else put("snoozed_until", b.snoozedUntil)
                    put("created_at", b.createdAt)
                })
                if (rowId == -1L) invalid("gagal menulis tagihan")
            }
            // meta inside the same transaction so a failure rolls back everything
            fun putMeta(key: String, value: String) {
                db.insertWithOnConflict("meta", null, ContentValues().apply {
                    put("key", key); put("value", value)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
            putMeta("user_name", userName)
            putMeta("hide_balance_default", if (hideBalanceDefault) "1" else "0")
            putMeta("onboarded", "1")
            putMeta("language", language)
            putMeta("theme", theme)
            putMeta("reminder_enabled", if (reminderEnabled) "1" else "0")
            putMeta("reminder_hour", reminderHour.toString())
            putMeta("reminder_minute", reminderMinute.toString())
            putMeta("balance_card_theme", balanceCardTheme)
            putMeta("glass_effect", if (glassEffect) "1" else "0")
            putMeta("avatar", avatar)
            if (wallpaperKeyPresent) {
                if (wallpaperTimestamp != null) {
                    putMeta("balance_card_wallpaper", wallpaperTimestamp)
                } else {
                    db.delete(
                        "meta", "key = ?",
                        arrayOf("balance_card_wallpaper")
                    )
                }
            }
            // Replace (not merge) stored online rates with the backup's.
            db.delete(
                "meta",
                "key LIKE 'online_rate_%_milli' OR key IN (?, ?)",
                arrayOf(META_RATES_UPDATED_AT, META_RATES_SOURCE)
            )
            onlineRates.forEach { (code, milli) ->
                putMeta("online_rate_${code}_milli", milli.toString())
            }
            if (onlineRates.isNotEmpty()) {
                onlineRatesUpdatedAt?.let { putMeta(META_RATES_UPDATED_AT, it.toString()) }
                onlineRatesSource?.let { putMeta(META_RATES_SOURCE, it) }
            }
            db.setTransactionSuccessful()
            importCommitted = true
        } finally {
            db.endTransaction()
        }
        if (importCommitted) {
            // Sync the avatar photo file with the restored choice:
            // write the backup's photo, or remove a stale one so a
            // later photo restore without data cannot resurrect it.
            runCatching {
                val file = AvatarPackage.photoFile(appContext)
                if (AvatarPackage.isPhoto(avatar) && avatarPhotoBytes != null) {
                    file.writeBytes(avatarPhotoBytes)
                } else if (!AvatarPackage.isPhoto(avatar) && file.exists()) {
                    // Restored choice is a preset/initial: drop the
                    // stale photo. (Photo choice without embedded
                    // data = old backup; keep any existing file.)
                    file.delete()
                }
            }
            // Same sync for the card wallpaper file.
            runCatching {
                val file = CardWallpaper.file(appContext)
                if (cardWallpaperBytes != null) {
                    file.writeBytes(cardWallpaperBytes)
                } else if (wallpaperKeyPresent && wallpaperTimestamp == null &&
                    file.exists()
                ) {
                    file.delete()
                }
                // Timestamp without embedded data (old backup or
                // missing file at export): keep any existing file.
            }
        }
    }

    fun wipeAll() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("recurring_rules", null, null)
            db.delete("budgets", null, null)
            db.delete("goal_deposits", null, null)
            db.delete("goals", null, null)
            db.delete("challenges", null, null)
            runCatching { db.delete("bills", null, null) }
            db.delete("wallets", null, null)
            db.delete("categories", null, null)
            db.delete("meta", null, null)
            seedCategories(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        // Meta is gone; custom avatar/wallpaper files must go too.
        runCatching { AvatarPackage.photoFile(appContext).delete() }
        runCatching { CardWallpaper.file(appContext).delete() }
    }
}

fun hashPin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("uangku:$pin".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

/** Net amount saved toward a goal: deposits minus withdrawals. */
fun goalSaved(snap: Snapshot, goalId: Long): Long =
    snap.goalDeposits.filter { it.goalId == goalId }.sumOf { it.amount }

/**
 * Current period window [start, end] (both inclusive) for a challenge:
 * weekly = 7 days, monthly = 30 days, counted from startDate. A repeating
 * challenge rolls forward by whole periods until the window contains today;
 * a non-repeating one keeps its only window once it has ended. Before the
 * start date, the first window is returned.
 */
fun challengeWindow(challenge: Challenge, today: LocalDate): Pair<LocalDate, LocalDate> {
    val lengthDays = if (challenge.period == "weekly") 7L else 30L
    var start = LocalDate.parse(challenge.startDate)
    if (challenge.repeat && today.isAfter(start)) {
        val elapsed = today.toEpochDay() - start.toEpochDay()
        start = start.plusDays(elapsed / lengthDays * lengthDays)
    }
    return start to start.plusDays(lengthDays - 1)
}

/** Expense total in the challenge's categories within its current window. */
fun challengeSpent(snap: Snapshot, challenge: Challenge, today: LocalDate): Long {
    val (windowStart, windowEnd) = challengeWindow(challenge, today)
    val categoryIds = challenge.categoryIds.toSet()
    return snap.transactions
        .filter { tx ->
            val categoryId = tx.categoryId
            tx.type == TxType.EXPENSE && categoryId != null && categoryId in categoryIds &&
                !tx.date.isBefore(windowStart) && !tx.date.isAfter(windowEnd)
        }
        .sumOf { it.amount }
}
