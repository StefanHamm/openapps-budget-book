package de.haushaltsbuch.expressive.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import de.haushaltsbuch.expressive.i18n.DefaultCopy
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class HaushaltsbuchRepository(private val context: Context) {

    private val dbHelper = HaushaltsbuchDbHelper(context)

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _transactions = MutableStateFlow<List<TransactionItem>>(emptyList())
    val transactions: StateFlow<List<TransactionItem>> = _transactions.asStateFlow()

    private val _transfers = MutableStateFlow<List<TransferItem>>(emptyList())
    val transfers: StateFlow<List<TransferItem>> = _transfers.asStateFlow()

    private val _recurringPayments = MutableStateFlow<List<RecurringPayment>>(emptyList())
    val recurringPayments: StateFlow<List<RecurringPayment>> = _recurringPayments.asStateFlow()

    private val _recurringTransfers = MutableStateFlow<List<RecurringTransfer>>(emptyList())
    val recurringTransfers: StateFlow<List<RecurringTransfer>> = _recurringTransfers.asStateFlow()

    private val _reminders = MutableStateFlow<List<ReminderItem>>(emptyList())
    val reminders: StateFlow<List<ReminderItem>> = _reminders.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        reloadAll()
    }

    fun reloadAll() {
        val db = dbHelper.readableDatabase
        _accounts.value = loadAccounts(db)
        _categories.value = loadCategories(db)
        _transactions.value = loadTransactions(db)
        _transfers.value = loadTransfers(db)
        _recurringPayments.value = loadRecurringPayments(db)
        _recurringTransfers.value = loadRecurringTransfers(db)
        _reminders.value = loadReminders(db)
        _settings.value = loadSettings(db)
    }

    fun localizeStoredDefaults(): Boolean {
        val db = dbHelper.writableDatabase
        val changed = try {
            db.beginTransaction()
            val updated = DefaultCopy.apply(db)
            if (updated) db.setTransactionSuccessful()
            updated
        } finally {
            db.endTransaction()
        }
        if (changed) reloadAll()
        ReminderScheduler.ensureChannel(context)
        return changed
    }

    private fun loadAccounts(db: SQLiteDatabase): List<Account> {
        val list = mutableListOf<Account>()
        db.rawQuery(
            "SELECT uid, title, icon, colorArgb, currencyCode, comment, ignoreInBalance, includeInStats, isArchived, position, balanceCents FROM accounts ORDER BY position ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += Account(
                    uid = c.getString(0),
                    title = c.getString(1),
                    icon = c.getString(2),
                    colorArgb = c.getLong(3),
                    currencyCode = c.getString(4),
                    comment = c.getString(5),
                    ignoreInBalance = c.getInt(6) != 0,
                    includeInStats = c.getInt(7) != 0,
                    isArchived = c.getInt(8) != 0,
                    position = c.getInt(9),
                    balanceCents = c.getLong(10)
                )
            }
        }
        return list
    }

    private fun loadCategories(db: SQLiteDatabase): List<Category> {
        val list = mutableListOf<Category>()
        db.rawQuery(
            "SELECT uid, title, type, icon, colorArgb, useCount, limitAmountCents, position, isArchived FROM categories ORDER BY position ASC, title ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += Category(
                    uid = c.getString(0),
                    title = c.getString(1),
                    type = TransactionType.fromDb(c.getString(2)),
                    icon = c.getString(3),
                    colorArgb = c.getLong(4),
                    useCount = c.getInt(5),
                    limitAmountCents = c.getLong(6),
                    position = c.getInt(7),
                    isArchived = c.getInt(8) != 0
                )
            }
        }
        return list
    }

    private fun loadTransactions(db: SQLiteDatabase): List<TransactionItem> {
        val list = mutableListOf<TransactionItem>()
        db.rawQuery(
            "SELECT uid, type, amountCents, currencyCode, date, createdAt, comment, accountUid, categoryUid FROM transactions ORDER BY date DESC, createdAt DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += TransactionItem(
                    uid = c.getString(0),
                    type = TransactionType.fromDb(c.getString(1)),
                    amountCents = c.getLong(2),
                    currencyCode = c.getString(3),
                    date = LocalDate.parse(c.getString(4)),
                    createdAt = c.getString(5),
                    comment = c.getString(6),
                    accountUid = c.getString(7),
                    categoryUid = if (c.isNull(8)) null else c.getString(8)
                )
            }
        }
        return list
    }

    private fun loadTransfers(db: SQLiteDatabase): List<TransferItem> {
        val list = mutableListOf<TransferItem>()
        db.rawQuery(
            "SELECT uid, fromAccountUid, toAccountUid, fromAmountCents, toAmountCents, currencyCode, date, comment FROM transfers ORDER BY date DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += TransferItem(
                    uid = c.getString(0),
                    fromAccountUid = c.getString(1),
                    toAccountUid = c.getString(2),
                    fromAmountCents = c.getLong(3),
                    toAmountCents = c.getLong(4),
                    currencyCode = c.getString(5),
                    date = LocalDate.parse(c.getString(6)),
                    comment = c.getString(7)
                )
            }
        }
        return list
    }

    private fun loadRecurringPayments(db: SQLiteDatabase): List<RecurringPayment> {
        val list = mutableListOf<RecurringPayment>()
        db.rawQuery(
            "SELECT uid, title, comment, period, type, startDate, time, enabled, amountCents, addAutomatically, accountUid, categoryUid, lastExecutedDate FROM recurring_payments ORDER BY title ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += RecurringPayment(
                    uid = c.getString(0),
                    title = c.getString(1),
                    comment = c.getString(2),
                    period = RecurringPeriod.fromDb(c.getString(3)),
                    type = TransactionType.fromDb(c.getString(4)),
                    startDate = LocalDate.parse(c.getString(5)),
                    time = c.getString(6),
                    enabled = c.getInt(7) != 0,
                    amountCents = c.getLong(8),
                    addAutomatically = c.getInt(9) != 0,
                    accountUid = c.getString(10),
                    categoryUid = if (c.isNull(11)) null else c.getString(11),
                    lastExecutedDate = if (c.isNull(12)) null else LocalDate.parse(c.getString(12))
                )
            }
        }
        return list
    }

    private fun loadRecurringTransfers(db: SQLiteDatabase): List<RecurringTransfer> {
        val list = mutableListOf<RecurringTransfer>()
        db.rawQuery(
            "SELECT uid, title, fromAccountUid, toAccountUid, amountCents, period, startDate, lastExecutedDate, enabled, addAutomatically, targetGoalCents, comment FROM recurring_transfers ORDER BY title ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += RecurringTransfer(
                    uid = c.getString(0),
                    title = c.getString(1),
                    fromAccountUid = c.getString(2),
                    toAccountUid = c.getString(3),
                    amountCents = c.getLong(4),
                    period = RecurringPeriod.fromDb(c.getString(5)),
                    startDate = LocalDate.parse(c.getString(6)),
                    lastExecutedDate = if (c.isNull(7)) null else LocalDate.parse(c.getString(7)),
                    enabled = c.getInt(8) != 0,
                    addAutomatically = c.getInt(9) != 0,
                    targetGoalCents = c.getLong(10),
                    comment = c.getString(11)
                )
            }
        }
        return list
    }

    private fun loadReminders(db: SQLiteDatabase): List<ReminderItem> {
        val list = mutableListOf<ReminderItem>()
        db.rawQuery(
            "SELECT uid, title, message, period, startDate, time, enabled FROM reminders ORDER BY time ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += ReminderItem(
                    uid = c.getString(0),
                    title = c.getString(1),
                    message = c.getString(2),
                    period = RecurringPeriod.fromDb(c.getString(3)),
                    startDate = LocalDate.parse(c.getString(4)),
                    time = c.getString(5),
                    enabled = c.getInt(6) != 0
                )
            }
        }
        return list
    }

    private fun loadSettings(db: SQLiteDatabase): AppSettings {
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM settings", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        return AppSettings(
            dynamicColor = map["dynamicColor"]?.toBooleanStrictOrNull() ?: true,
            themeMode = map["themeMode"]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            currencyCode = map["currencyCode"] ?: "EUR",
            hideBalances = map["hideBalances"]?.toBooleanStrictOrNull() ?: false,
            shakeToHideEnabled = map["shakeToHideEnabled"]?.toBooleanStrictOrNull() ?: true,
            privacyScope = map["privacyScope"]?.let { runCatching { PrivacyScope.valueOf(it) }.getOrNull() }
                ?: PrivacyScope.MAIN_BALANCE,
            secureScreenInPrivacyMode = map["secureScreenInPrivacyMode"]?.toBooleanStrictOrNull() ?: false,
            language = AppLanguage.fromTag(map["language"])
        )
    }

    fun updateSettings(settings: AppSettings) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            saveSetting(db, "dynamicColor", settings.dynamicColor.toString())
            saveSetting(db, "themeMode", settings.themeMode.name)
            saveSetting(db, "currencyCode", settings.currencyCode)
            saveSetting(db, "hideBalances", settings.hideBalances.toString())
            saveSetting(db, "shakeToHideEnabled", settings.shakeToHideEnabled.toString())
            saveSetting(db, "privacyScope", settings.privacyScope.name)
            saveSetting(db, "secureScreenInPrivacyMode", settings.secureScreenInPrivacyMode.toString())
            saveSetting(db, "language", settings.language.tag)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        _settings.value = settings
    }

    private fun saveSetting(db: SQLiteDatabase, key: String, value: String) {
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // --- Transactions ---
    fun upsertTransaction(item: TransactionItem) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("uid", item.uid)
                put("type", item.type.dbValue)
                put("amountCents", item.amountCents)
                put("currencyCode", item.currencyCode)
                put("date", item.date.toString())
                put("createdAt", item.createdAt.ifBlank { Instant.now().toString() })
                put("comment", item.comment)
                put("accountUid", item.accountUid)
                if (item.categoryUid != null) put("categoryUid", item.categoryUid) else putNull("categoryUid")
            }
            db.insertWithOnConflict("transactions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            if (item.categoryUid != null) {
                db.execSQL(
                    "UPDATE categories SET useCount = useCount + 1 WHERE uid = ?",
                    arrayOf(item.categoryUid)
                )
            }
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    fun deleteTransaction(uid: String) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", "uid = ?", arrayOf(uid))
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    // --- Accounts ---
    fun upsertAccount(account: Account, initialBalanceCents: Long? = null) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val exists = db.rawQuery("SELECT balanceCents FROM accounts WHERE uid = ?", arrayOf(account.uid)).use {
                if (it.moveToFirst()) it.getLong(0) else null
            }
            val cv = ContentValues().apply {
                put("uid", account.uid)
                put("title", account.title)
                put("icon", account.icon)
                put("colorArgb", account.colorArgb)
                put("currencyCode", account.currencyCode)
                put("comment", account.comment)
                put("ignoreInBalance", if (account.ignoreInBalance) 1 else 0)
                put("includeInStats", if (account.includeInStats) 1 else 0)
                put("isArchived", if (account.isArchived) 1 else 0)
                put("position", account.position)
                put("balanceCents", account.balanceCents)
            }
            db.insertWithOnConflict("accounts", null, cv, SQLiteDatabase.CONFLICT_REPLACE)

            // If creating or adjusting balance explicitly, insert an uncategorized balance adjustment transaction
            if (initialBalanceCents != null) {
                val current = exists ?: 0L
                val delta = initialBalanceCents - current
                if (delta != 0L) {
                    val adjCv = ContentValues().apply {
                        put("uid", UUID.randomUUID().toString())
                        put("type", if (delta > 0) TransactionType.INCOME.dbValue else TransactionType.EXPENSE.dbValue)
                        put("amountCents", kotlin.math.abs(delta))
                        put("currencyCode", account.currencyCode)
                        put("date", LocalDate.now().toString())
                        put("createdAt", Instant.now().toString())
                        put("comment", if (exists == null) L10n.get(S.OpeningBalanceNote) else L10n.get(S.BalanceAdjustmentNote))
                        put("accountUid", account.uid)
                        putNull("categoryUid")
                    }
                    db.insert("transactions", null, adjCv)
                }
            }
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    fun deleteAccount(uid: String) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", "accountUid = ?", arrayOf(uid))
            db.delete("transfers", "fromAccountUid = ? OR toAccountUid = ?", arrayOf(uid, uid))
            db.delete("recurring_payments", "accountUid = ?", arrayOf(uid))
            db.delete("recurring_transfers", "fromAccountUid = ? OR toAccountUid = ?", arrayOf(uid, uid))
            db.delete("accounts", "uid = ?", arrayOf(uid))
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    // --- Transfers ---
    fun addTransfer(transfer: TransferItem) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("uid", transfer.uid)
                put("fromAccountUid", transfer.fromAccountUid)
                put("toAccountUid", transfer.toAccountUid)
                put("fromAmountCents", transfer.fromAmountCents)
                put("toAmountCents", transfer.toAmountCents)
                put("currencyCode", transfer.currencyCode)
                put("date", transfer.date.toString())
                put("comment", transfer.comment)
            }
            db.insertWithOnConflict("transfers", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    fun deleteTransfer(uid: String) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("transfers", "uid = ?", arrayOf(uid))
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    /**
     * Atomically converts paired book-out (expense) + book-in (income) transactions between two
     * different accounts into real neutral transfers, preserving exact account balances while
     * eliminating fake income and double-counted expenses from statistics.
     */
    fun convertTransactionPairsToTransfers(
        pairs: List<TransferPairCandidate>,
        categoryTitleByUid: Map<String, String>
    ): Int {
        if (pairs.isEmpty()) return 0
        val db = dbHelper.writableDatabase
        var converted = 0
        db.beginTransaction()
        try {
            val existingTxUids = mutableSetOf<String>()
            db.rawQuery("SELECT uid FROM transactions", null).use { c ->
                while (c.moveToNext()) existingTxUids += c.getString(0)
            }
            for (pair in pairs) {
                val exp = pair.expenseTx
                val inc = pair.incomeTx
                if (exp.uid !in existingTxUids || inc.uid !in existingTxUids) continue
                if (exp.accountUid == inc.accountUid || exp.amountCents != inc.amountCents) continue

                val comment = when {
                    exp.comment.isNotBlank() -> exp.comment.trim()
                    inc.comment.isNotBlank() -> inc.comment.trim()
                    else -> {
                        val incCat = inc.categoryUid?.let { categoryTitleByUid[it] }?.takeIf { it.isNotBlank() }
                        val expCat = exp.categoryUid?.let { categoryTitleByUid[it] }?.takeIf { it.isNotBlank() }
                        incCat ?: expCat ?: L10n.get(S.PotTransferFallback)
                    }
                }

                val trCv = ContentValues().apply {
                    put("uid", UUID.randomUUID().toString())
                    put("fromAccountUid", exp.accountUid)
                    put("toAccountUid", inc.accountUid)
                    put("fromAmountCents", exp.amountCents)
                    put("toAmountCents", inc.amountCents)
                    put("currencyCode", exp.currencyCode)
                    put("date", exp.date.toString())
                    put("comment", comment)
                }
                db.insert("transfers", null, trCv)
                db.delete("transactions", "uid = ? OR uid = ?", arrayOf(exp.uid, inc.uid))
                exp.categoryUid?.let { catUid ->
                    db.execSQL(
                        "UPDATE categories SET useCount = MAX(0, useCount - 1) WHERE uid = ?",
                        arrayOf(catUid)
                    )
                }
                inc.categoryUid?.let { catUid ->
                    db.execSQL(
                        "UPDATE categories SET useCount = MAX(0, useCount - 1) WHERE uid = ?",
                        arrayOf(catUid)
                    )
                }
                existingTxUids.remove(exp.uid)
                existingTxUids.remove(inc.uid)
                converted++
            }
            if (converted > 0) {
                recalculateBalancesInternal(db)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (converted > 0) {
            reloadAll()
        }
        return converted
    }

    // --- Categories ---
    fun upsertCategory(category: Category): Boolean {
        val db = dbHelper.writableDatabase
        val trimmedTitle = category.title.trim()
        if (trimmedTitle.isEmpty()) return false
        var saved = false
        db.beginTransaction()
        try {
            val duplicateExists = loadCategories(db).any {
                !it.isArchived &&
                    it.type == category.type &&
                    it.uid != category.uid &&
                    it.title.trim().equals(trimmedTitle, ignoreCase = true)
            }
            if (!duplicateExists) {
                val cv = ContentValues().apply {
                    put("uid", category.uid)
                    put("title", trimmedTitle)
                    put("type", category.type.dbValue)
                    put("icon", category.icon)
                    put("colorArgb", category.colorArgb)
                    put("useCount", category.useCount)
                    put("limitAmountCents", category.limitAmountCents)
                    put("position", category.position)
                    put("isArchived", if (category.isArchived) 1 else 0)
                }
                db.insertWithOnConflict("categories", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                saved = true
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (saved) {
            reloadAll()
        }
        return saved
    }

    fun deleteCategory(uid: String) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply { putNull("categoryUid") }
            db.update("transactions", cv, "categoryUid = ?", arrayOf(uid))
            db.update("recurring_payments", cv, "categoryUid = ?", arrayOf(uid))
            db.delete("categories", "uid = ?", arrayOf(uid))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    fun deleteUnusedCategories(type: TransactionType? = null): Int {
        val db = dbHelper.writableDatabase
        var deleted = 0
        db.beginTransaction()
        try {
            val typeClause = if (type != null) " AND type = ?" else ""
            val args = if (type != null) arrayOf(type.dbValue) else null
            deleted = db.delete(
                "categories",
                """
                isArchived = 0$typeClause
                AND uid NOT IN (SELECT DISTINCT categoryUid FROM transactions WHERE categoryUid IS NOT NULL)
                AND uid NOT IN (SELECT DISTINCT categoryUid FROM recurring_payments WHERE categoryUid IS NOT NULL)
                """.trimIndent(),
                args
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (deleted > 0) {
            reloadAll()
        }
        return deleted
    }

    fun migrateCategory(
        sourceCategoryUid: String,
        targetCategoryUid: String,
        transactionUids: Set<String>? = null,
        includeRecurringPayments: Boolean = true,
        deleteSourceCategory: Boolean = false
    ): CategoryMigrationResult {
        if (sourceCategoryUid == targetCategoryUid) {
            return CategoryMigrationResult(0, 0, false)
        }
        val db = dbHelper.writableDatabase
        var migratedTx = 0
        var migratedRecurring = 0
        var deletedSource = false
        db.beginTransaction()
        try {
            val allCategories = loadCategories(db)
            val source = allCategories.firstOrNull { it.uid == sourceCategoryUid }
            val target = allCategories.firstOrNull { it.uid == targetCategoryUid && !it.isArchived }
            if (source != null && target != null && source.type == target.type) {
                val typeValue = target.type.dbValue
                val cv = ContentValues().apply { put("categoryUid", targetCategoryUid) }

                migratedTx = if (transactionUids == null) {
                    db.update(
                        "transactions",
                        cv,
                        "categoryUid = ? AND type = ?",
                        arrayOf(sourceCategoryUid, typeValue)
                    )
                } else {
                    var total = 0
                    transactionUids.chunked(400).forEach { chunk ->
                        val placeholders = chunk.joinToString(",") { "?" }
                        val args = (listOf(sourceCategoryUid, typeValue) + chunk).toTypedArray()
                        total += db.update(
                            "transactions",
                            cv,
                            "categoryUid = ? AND type = ? AND uid IN ($placeholders)",
                            args
                        )
                    }
                    total
                }

                if (includeRecurringPayments) {
                    migratedRecurring = db.update(
                        "recurring_payments",
                        cv,
                        "categoryUid = ? AND type = ?",
                        arrayOf(sourceCategoryUid, typeValue)
                    )
                }

                if (migratedTx > 0) {
                    db.execSQL(
                        "UPDATE categories SET useCount = useCount + ? WHERE uid = ?",
                        arrayOf<Any>(migratedTx, targetCategoryUid)
                    )
                    db.execSQL(
                        "UPDATE categories SET useCount = MAX(0, useCount - ?) WHERE uid = ?",
                        arrayOf<Any>(migratedTx, sourceCategoryUid)
                    )
                }

                if (deleteSourceCategory) {
                    val remainingTx = db.rawQuery(
                        "SELECT COUNT(*) FROM transactions WHERE categoryUid = ?",
                        arrayOf(sourceCategoryUid)
                    ).use { c -> if (c.moveToFirst()) c.getInt(0) else 1 }
                    val remainingRecurring = db.rawQuery(
                        "SELECT COUNT(*) FROM recurring_payments WHERE categoryUid = ?",
                        arrayOf(sourceCategoryUid)
                    ).use { c -> if (c.moveToFirst()) c.getInt(0) else 1 }

                    if (remainingTx == 0 && remainingRecurring == 0) {
                        deletedSource = db.delete("categories", "uid = ?", arrayOf(sourceCategoryUid)) > 0
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (migratedTx > 0 || migratedRecurring > 0 || deletedSource) {
            reloadAll()
        }
        return CategoryMigrationResult(
            migratedTransactions = migratedTx,
            migratedRecurringPayments = migratedRecurring,
            deletedSourceCategory = deletedSource
        )
    }

    fun reassignTransactionsCategory(
        transactionUids: Set<String>,
        targetCategoryUid: String
    ): Int {
        if (transactionUids.isEmpty()) return 0
        val db = dbHelper.writableDatabase
        var updatedCount = 0
        db.beginTransaction()
        try {
            val target = loadCategories(db).firstOrNull { it.uid == targetCategoryUid && !it.isArchived }
            if (target != null) {
                val typeValue = target.type.dbValue
                val decrementByCategory = mutableMapOf<String, Int>()
                val cv = ContentValues().apply { put("categoryUid", targetCategoryUid) }

                transactionUids.chunked(400).forEach { chunk ->
                    val placeholders = chunk.joinToString(",") { "?" }
                    val queryArgs = (listOf(typeValue, targetCategoryUid) + chunk).toTypedArray()
                    val eligibleUids = mutableListOf<String>()
                    db.rawQuery(
                        "SELECT uid, categoryUid FROM transactions WHERE type = ? AND (categoryUid IS NULL OR categoryUid != ?) AND uid IN ($placeholders)",
                        queryArgs
                    ).use { c ->
                        while (c.moveToNext()) {
                            eligibleUids += c.getString(0)
                            if (!c.isNull(1)) {
                                val oldCat = c.getString(1)
                                decrementByCategory[oldCat] = (decrementByCategory[oldCat] ?: 0) + 1
                            }
                        }
                    }
                    if (eligibleUids.isNotEmpty()) {
                        val updPlaceholders = eligibleUids.joinToString(",") { "?" }
                        updatedCount += db.update(
                            "transactions",
                            cv,
                            "uid IN ($updPlaceholders)",
                            eligibleUids.toTypedArray()
                        )
                    }
                }

                if (updatedCount > 0) {
                    db.execSQL(
                        "UPDATE categories SET useCount = useCount + ? WHERE uid = ?",
                        arrayOf<Any>(updatedCount, targetCategoryUid)
                    )
                    decrementByCategory.forEach { (oldCatUid, count) ->
                        db.execSQL(
                            "UPDATE categories SET useCount = MAX(0, useCount - ?) WHERE uid = ?",
                            arrayOf<Any>(count, oldCatUid)
                        )
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (updatedCount > 0) {
            reloadAll()
        }
        return updatedCount
    }

    // --- Recurring Payments ---
    fun upsertRecurringPayment(item: RecurringPayment) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("uid", item.uid)
            put("title", item.title)
            put("comment", item.comment)
            put("period", item.period.dbValue)
            put("type", item.type.dbValue)
            put("startDate", item.startDate.toString())
            put("time", item.time)
            put("enabled", if (item.enabled) 1 else 0)
            put("amountCents", item.amountCents)
            put("addAutomatically", if (item.addAutomatically) 1 else 0)
            put("accountUid", item.accountUid)
            if (item.categoryUid != null) put("categoryUid", item.categoryUid) else putNull("categoryUid")
            if (item.lastExecutedDate != null) put("lastExecutedDate", item.lastExecutedDate.toString()) else putNull("lastExecutedDate")
        }
        db.insertWithOnConflict("recurring_payments", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        reloadAll()
    }

    fun deleteRecurringPayment(uid: String) {
        val db = dbHelper.writableDatabase
        db.delete("recurring_payments", "uid = ?", arrayOf(uid))
        reloadAll()
    }

    fun executeRecurringNow(item: RecurringPayment, date: LocalDate = LocalDate.now()) {
        val tx = TransactionItem(
            uid = UUID.randomUUID().toString(),
            type = item.type,
            amountCents = item.amountCents,
            currencyCode = _settings.value.currencyCode,
            date = date,
            createdAt = Instant.now().toString(),
            comment = item.title + if (item.comment.isNotBlank()) " — ${item.comment}" else "",
            accountUid = item.accountUid,
            categoryUid = item.categoryUid
        )
        upsertTransaction(tx)
        upsertRecurringPayment(item.copy(lastExecutedDate = date))
    }

    // --- Recurring Transfers (Auto-Budgets / Pot-to-Pot) ---
    fun upsertRecurringTransfer(item: RecurringTransfer) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("uid", item.uid)
            put("title", item.title)
            put("fromAccountUid", item.fromAccountUid)
            put("toAccountUid", item.toAccountUid)
            put("amountCents", item.amountCents)
            put("period", item.period.dbValue)
            put("startDate", item.startDate.toString())
            if (item.lastExecutedDate != null) put("lastExecutedDate", item.lastExecutedDate.toString()) else putNull("lastExecutedDate")
            put("enabled", if (item.enabled) 1 else 0)
            put("addAutomatically", if (item.addAutomatically) 1 else 0)
            put("targetGoalCents", item.targetGoalCents)
            put("comment", item.comment)
        }
        db.insertWithOnConflict("recurring_transfers", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        reloadAll()
    }

    fun deleteRecurringTransfer(uid: String) {
        val db = dbHelper.writableDatabase
        db.delete("recurring_transfers", "uid = ?", arrayOf(uid))
        reloadAll()
    }

    fun executeRecurringTransferNow(item: RecurringTransfer, date: LocalDate = LocalDate.now()) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val trCv = ContentValues().apply {
                put("uid", UUID.randomUUID().toString())
                put("fromAccountUid", item.fromAccountUid)
                put("toAccountUid", item.toAccountUid)
                put("fromAmountCents", item.amountCents)
                put("toAmountCents", item.amountCents)
                put("currencyCode", _settings.value.currencyCode)
                put("date", date.toString())
                put("comment", item.title + if (item.comment.isNotBlank()) " — ${item.comment}" else "")
            }
            db.insert("transfers", null, trCv)
            val upd = ContentValues().apply { put("lastExecutedDate", date.toString()) }
            db.update("recurring_transfers", upd, "uid = ?", arrayOf(item.uid))
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    /**
     * Automatically executes all due recurring transfers (pot-to-pot auto-budgets) up to today.
     * Returns the number of transfers executed.
     */
    fun processDueRecurringTransfers(today: LocalDate = LocalDate.now()): Int {
        val db = dbHelper.writableDatabase
        val currentList = loadRecurringTransfers(db)
        var executedCount = 0
        db.beginTransaction()
        try {
            val currency = _settings.value.currencyCode
            for (rt in currentList) {
                if (!rt.enabled || !rt.addAutomatically) continue
                if (rt.fromAccountUid == rt.toAccountUid || rt.amountCents <= 0L) continue
                var dueDate = rt.nextDueDate()
                var lastRan = rt.lastExecutedDate
                var guard = 0
                while (!dueDate.isAfter(today) && guard < 24) {
                    val trCv = ContentValues().apply {
                        put("uid", UUID.randomUUID().toString())
                        put("fromAccountUid", rt.fromAccountUid)
                        put("toAccountUid", rt.toAccountUid)
                        put("fromAmountCents", rt.amountCents)
                        put("toAmountCents", rt.amountCents)
                        put("currencyCode", currency)
                        put("date", dueDate.toString())
                        put("comment", L10n.get(S.AutoBudgetComment, rt.title))
                    }
                    db.insert("transfers", null, trCv)
                    lastRan = dueDate
                    dueDate = rt.advance(dueDate)
                    executedCount++
                    guard++
                }
                if (lastRan != rt.lastExecutedDate && lastRan != null) {
                    val upd = ContentValues().apply { put("lastExecutedDate", lastRan.toString()) }
                    db.update("recurring_transfers", upd, "uid = ?", arrayOf(rt.uid))
                }
            }
            if (executedCount > 0) {
                recalculateBalancesInternal(db)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (executedCount > 0) {
            reloadAll()
        }
        return executedCount
    }

    // --- Reminders ---
    fun upsertReminder(reminder: ReminderItem) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("uid", reminder.uid)
            put("title", reminder.title)
            put("message", reminder.message)
            put("period", reminder.period.dbValue)
            put("startDate", reminder.startDate.toString())
            put("time", reminder.time)
            put("enabled", if (reminder.enabled) 1 else 0)
        }
        db.insertWithOnConflict("reminders", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        ReminderScheduler.scheduleOrCancel(context, reminder)
        reloadAll()
    }

    fun deleteReminder(uid: String) {
        val existing = _reminders.value.find { it.uid == uid }
        if (existing != null) {
            ReminderScheduler.cancel(context, existing)
        }
        val db = dbHelper.writableDatabase
        db.delete("reminders", "uid = ?", arrayOf(uid))
        reloadAll()
    }

    // --- Balance Recalculation ---
    fun recalculateBalances() {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }

    private fun recalculateBalancesInternal(db: SQLiteDatabase) {
        val accountUids = mutableListOf<String>()
        db.rawQuery("SELECT uid FROM accounts", null).use { c ->
            while (c.moveToNext()) accountUids += c.getString(0)
        }
        for (uid in accountUids) {
            var balance = 0L
            db.rawQuery(
                "SELECT type, COALESCE(SUM(amountCents), 0) FROM transactions WHERE accountUid = ? GROUP BY type",
                arrayOf(uid)
            ).use { c ->
                while (c.moveToNext()) {
                    val type = TransactionType.fromDb(c.getString(0))
                    val sum = c.getLong(1)
                    if (type == TransactionType.INCOME) balance += sum else balance -= sum
                }
            }
            db.rawQuery(
                "SELECT COALESCE(SUM(fromAmountCents), 0) FROM transfers WHERE fromAccountUid = ?",
                arrayOf(uid)
            ).use { c ->
                if (c.moveToFirst()) balance -= c.getLong(0)
            }
            db.rawQuery(
                "SELECT COALESCE(SUM(toAmountCents), 0) FROM transfers WHERE toAccountUid = ?",
                arrayOf(uid)
            ).use { c ->
                if (c.moveToFirst()) balance += c.getLong(0)
            }
            val cv = ContentValues().apply { put("balanceCents", balance) }
            db.update("accounts", cv, "uid = ?", arrayOf(uid))
        }
    }

    // --- Import & Export ---
    fun importMmBackup(inputStream: InputStream): ImportSummary {
        val bundle = MmBackupImporter.parseMmBackup(context, inputStream)
        return applyImportedBundle(bundle)
    }

    fun importJsonBackup(inputStream: InputStream): ImportSummary {
        val bundle = MmBackupImporter.parseJsonBackup(inputStream)
        return applyImportedBundle(bundle)
    }

    private fun applyImportedBundle(bundle: MmBackupImporter.ImportedBundle): ImportSummary {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("transfers", null, null)
            db.delete("recurring_payments", null, null)
            db.delete("recurring_transfers", null, null)
            db.delete("reminders", null, null)
            db.delete("categories", null, null)
            db.delete("accounts", null, null)

            for (a in bundle.accounts) {
                db.insert("accounts", null, ContentValues().apply {
                    put("uid", a.uid)
                    put("title", a.title)
                    put("icon", a.icon)
                    put("colorArgb", a.colorArgb)
                    put("currencyCode", a.currencyCode)
                    put("comment", a.comment)
                    put("ignoreInBalance", if (a.ignoreInBalance) 1 else 0)
                    put("includeInStats", if (a.includeInStats) 1 else 0)
                    put("isArchived", if (a.isArchived) 1 else 0)
                    put("position", a.position)
                    put("balanceCents", a.balanceCents)
                })
            }
            for (c in bundle.categories) {
                db.insert("categories", null, ContentValues().apply {
                    put("uid", c.uid)
                    put("title", c.title)
                    put("type", c.type.dbValue)
                    put("icon", c.icon)
                    put("colorArgb", c.colorArgb)
                    put("useCount", c.useCount)
                    put("limitAmountCents", c.limitAmountCents)
                    put("position", c.position)
                    put("isArchived", if (c.isArchived) 1 else 0)
                })
            }
            for (t in bundle.transactions) {
                db.insert("transactions", null, ContentValues().apply {
                    put("uid", t.uid)
                    put("type", t.type.dbValue)
                    put("amountCents", t.amountCents)
                    put("currencyCode", t.currencyCode)
                    put("date", t.date.toString())
                    put("createdAt", t.createdAt)
                    put("comment", t.comment)
                    put("accountUid", t.accountUid)
                    if (t.categoryUid != null) put("categoryUid", t.categoryUid) else putNull("categoryUid")
                })
            }
            for (tr in bundle.transfers) {
                db.insert("transfers", null, ContentValues().apply {
                    put("uid", tr.uid)
                    put("fromAccountUid", tr.fromAccountUid)
                    put("toAccountUid", tr.toAccountUid)
                    put("fromAmountCents", tr.fromAmountCents)
                    put("toAmountCents", tr.toAmountCents)
                    put("currencyCode", tr.currencyCode)
                    put("date", tr.date.toString())
                    put("comment", tr.comment)
                })
            }
            for (r in bundle.recurringPayments) {
                db.insert("recurring_payments", null, ContentValues().apply {
                    put("uid", r.uid)
                    put("title", r.title)
                    put("comment", r.comment)
                    put("period", r.period.dbValue)
                    put("type", r.type.dbValue)
                    put("startDate", r.startDate.toString())
                    put("time", r.time)
                    put("enabled", if (r.enabled) 1 else 0)
                    put("amountCents", r.amountCents)
                    put("addAutomatically", if (r.addAutomatically) 1 else 0)
                    put("accountUid", r.accountUid)
                    if (r.categoryUid != null) put("categoryUid", r.categoryUid) else putNull("categoryUid")
                    if (r.lastExecutedDate != null) put("lastExecutedDate", r.lastExecutedDate.toString()) else putNull("lastExecutedDate")
                })
            }
            for (rt in bundle.recurringTransfers) {
                db.insert("recurring_transfers", null, ContentValues().apply {
                    put("uid", rt.uid)
                    put("title", rt.title)
                    put("fromAccountUid", rt.fromAccountUid)
                    put("toAccountUid", rt.toAccountUid)
                    put("amountCents", rt.amountCents)
                    put("period", rt.period.dbValue)
                    put("startDate", rt.startDate.toString())
                    if (rt.lastExecutedDate != null) put("lastExecutedDate", rt.lastExecutedDate.toString()) else putNull("lastExecutedDate")
                    put("enabled", if (rt.enabled) 1 else 0)
                    put("addAutomatically", if (rt.addAutomatically) 1 else 0)
                    put("targetGoalCents", rt.targetGoalCents)
                    put("comment", rt.comment)
                })
            }
            for (rem in bundle.reminders) {
                db.insert("reminders", null, ContentValues().apply {
                    put("uid", rem.uid)
                    put("title", rem.title)
                    put("message", rem.message)
                    put("period", rem.period.dbValue)
                    put("startDate", rem.startDate.toString())
                    put("time", rem.time)
                    put("enabled", if (rem.enabled) 1 else 0)
                })
            }
            saveSetting(db, "currencyCode", bundle.defaultCurrencyCode)
            recalculateBalancesInternal(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
        _reminders.value.forEach { ReminderScheduler.scheduleOrCancel(context, it) }
        return ImportSummary(
            accounts = bundle.accounts.size,
            categories = bundle.categories.size,
            transactions = bundle.transactions.size,
            transfers = bundle.transfers.size,
            recurringPayments = bundle.recurringPayments.size,
            reminders = bundle.reminders.size
        )
    }

    fun exportJsonBackup(outputStream: OutputStream) {
        MmBackupImporter.exportJson(
            outputStream = outputStream,
            accounts = _accounts.value,
            categories = _categories.value,
            transactions = _transactions.value,
            transfers = _transfers.value,
            recurringPayments = _recurringPayments.value,
            recurringTransfers = _recurringTransfers.value,
            reminders = _reminders.value,
            settings = _settings.value
        )
    }

    fun exportCsv(outputStream: OutputStream) {
        MmBackupImporter.exportCsv(
            outputStream = outputStream,
            accounts = _accounts.value,
            categories = _categories.value,
            transactions = _transactions.value
        )
    }

    fun clearAllData() {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("transfers", null, null)
            db.delete("recurring_payments", null, null)
            db.delete("recurring_transfers", null, null)
            db.delete("reminders", null, null)
            db.delete("categories", null, null)
            db.delete("accounts", null, null)
            dbHelper.seedDefaultData(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reloadAll()
    }
}
