package de.haushaltsbuch.expressive.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import de.haushaltsbuch.expressive.i18n.DefaultCopy
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream

object MmBackupImporter {

    data class ImportedBundle(
        val accounts: List<Account>,
        val categories: List<Category>,
        val transactions: List<TransactionItem>,
        val transfers: List<TransferItem>,
        val recurringPayments: List<RecurringPayment>,
        val recurringTransfers: List<RecurringTransfer> = emptyList(),
        val reminders: List<ReminderItem>,
        val defaultCurrencyCode: String
    )

    /**
     * Imports a MoneyManager / Haushaltsbuch `.mmbackup` file (ZIP with optional 8-byte 0x08 header
     * containing `MyFinance.db`).
     */
    fun parseMmBackup(context: Context, inputStream: InputStream): ImportedBundle {
        val rawBytes = inputStream.readBytes()
        val zipOffset = findZipHeaderOffset(rawBytes)
        require(zipOffset >= 0) { L10n.get(S.ErrorInvalidBackup) }

        val tempDbFile = File(context.cacheDir, "import_myfinance_${System.currentTimeMillis()}.db")
        try {
            var extracted = false
            ZipInputStream(ByteArrayInputStream(rawBytes, zipOffset, rawBytes.size - zipOffset)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name.endsWith(".db", ignoreCase = true)) {
                        tempDbFile.outputStream().use { out -> zis.copyTo(out) }
                        extracted = true
                        break
                    }
                    entry = zis.nextEntry
                }
            }
            require(extracted && tempDbFile.exists()) { L10n.get(S.ErrorBackupDbMissing) }

            val db = SQLiteDatabase.openDatabase(
                tempDbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            return db.use { readFromMyFinanceDb(it) }
        } finally {
            tempDbFile.delete()
            File(tempDbFile.absolutePath + "-journal").delete()
            File(tempDbFile.absolutePath + "-wal").delete()
            File(tempDbFile.absolutePath + "-shm").delete()
        }
    }

    private fun findZipHeaderOffset(bytes: ByteArray): Int {
        val maxSearch = minOf(bytes.size - 4, 256)
        for (i in 0..maxSearch) {
            if (bytes[i] == 0x50.toByte() &&
                bytes[i + 1] == 0x4B.toByte() &&
                bytes[i + 2] == 0x03.toByte() &&
                bytes[i + 3] == 0x04.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun readFromMyFinanceDb(db: SQLiteDatabase): ImportedBundle {
        val balances = mutableMapOf<String, Long>()
        db.rawQuery("SELECT uid, value FROM account_balance", null).use { c ->
            while (c.moveToNext()) {
                balances[c.getString(0)] = c.getLong(1)
            }
        }

        // Load sync_links for active relations
        val txAccountMap = mutableMapOf<String, String>()
        val txCategoryMap = mutableMapOf<String, String>()
        val transferFromMap = mutableMapOf<String, String>()
        val transferToMap = mutableMapOf<String, String>()
        val remindingAccountMap = mutableMapOf<String, String>()
        val remindingCategoryMap = mutableMapOf<String, String>()
        val remindingPeriodMap = mutableMapOf<String, String>()

        db.rawQuery(
            "SELECT entityType, entityUid, otherType, otherUid FROM sync_link WHERE isRemoved = 0",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val eType = c.getString(0) ?: continue
                val eUid = c.getString(1) ?: continue
                val oType = c.getString(2) ?: continue
                val oUid = c.getString(3) ?: continue
                when {
                    eType == "Transaction" && oType == "Account" -> txAccountMap[eUid] = oUid
                    eType == "Transaction" && oType == "Category" -> txCategoryMap[eUid] = oUid
                    eType == "Transfer" && oType == "FromAccount" -> transferFromMap[eUid] = oUid
                    eType == "Transfer" && oType == "ToAccount" -> transferToMap[eUid] = oUid
                    eType == "Reminding" && oType == "Account" -> remindingAccountMap[eUid] = oUid
                    eType == "Reminding" && oType == "Category" -> remindingCategoryMap[eUid] = oUid
                    eType == "Reminding" && oType == "RegularPaymentPeriod" -> remindingPeriodMap[eUid] = oUid
                }
            }
        }

        val periodLastExec = mutableMapOf<String, LocalDate>()
        runCatching {
            db.rawQuery(
                "SELECT uid, lastTransactionDate FROM regular_payment_period WHERE isRemoved = 0",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    val uid = c.getString(0) ?: continue
                    val raw = c.getString(1) ?: continue
                    parseLocalDateSafe(raw)?.let { periodLastExec[uid] = it }
                }
            }
        }

        var defaultCurrency = "EUR"
        runCatching {
            db.rawQuery(
                "SELECT value FROM syncable_settings WHERE uid = 'defaultCurrencyCode' AND isRemoved = 0",
                null
            ).use { c ->
                if (c.moveToFirst()) {
                    defaultCurrency = c.getString(0) ?: "EUR"
                }
            }
        }

        val accounts = mutableListOf<Account>()
        db.rawQuery(
            """
            SELECT uid, title, icon, color, currencyCode, comment, ignoreInBalance, isArchived, position
            FROM account WHERE isRemoved = 0 ORDER BY position ASC
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                val uid = c.getString(0)
                accounts += Account(
                    uid = uid,
                    title = c.getString(1)?.ifBlank { L10n.get(S.AccountFallback) } ?: L10n.get(S.AccountFallback),
                    icon = c.getString(2) ?: "cash",
                    colorArgb = normalizeColorArgb(c.getLong(3)),
                    currencyCode = c.getString(4) ?: defaultCurrency,
                    comment = c.getString(5) ?: "",
                    ignoreInBalance = c.getInt(6) != 0,
                    includeInStats = true,
                    isArchived = c.getInt(7) != 0,
                    position = c.getInt(8),
                    balanceCents = balances[uid] ?: 0L
                )
            }
        }

        val categories = mutableListOf<Category>()
        db.rawQuery(
            """
            SELECT uid, title, type, icon, color, useCount, limitAmount, position, isArchived
            FROM category WHERE isRemoved = 0 ORDER BY type, position ASC
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                val uid = c.getString(0)
                val rawTitle = c.getString(1).orEmpty().trim()
                val title = rawTitle.ifBlank {
                    DefaultCopy.categoryTitle(uid) ?: uid
                }
                categories += Category(
                    uid = uid,
                    title = title,
                    type = TransactionType.fromDb(c.getString(2)),
                    icon = c.getString(3) ?: "other",
                    colorArgb = normalizeColorArgb(c.getLong(4)),
                    useCount = c.getInt(5),
                    limitAmountCents = c.getLong(6),
                    position = c.getInt(7),
                    isArchived = c.getInt(8) != 0
                )
            }
        }

        val fallbackAccountUid = accounts.firstOrNull()?.uid ?: "main"
        val transactions = mutableListOf<TransactionItem>()
        db.rawQuery(
            """
            SELECT uid, type, amountInAccountCurrency, amountInDefaultCurrency, accountCurrencyCode, date, created, comment
            FROM `transaction` WHERE isRemoved = 0
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                val uid = c.getString(0)
                val amount = if (!c.isNull(2)) c.getLong(2) else c.getLong(3)
                val date = parseLocalDateSafe(c.getString(5)) ?: LocalDate.now()
                transactions += TransactionItem(
                    uid = uid,
                    type = TransactionType.fromDb(c.getString(1)),
                    amountCents = amount,
                    currencyCode = c.getString(4) ?: defaultCurrency,
                    date = date,
                    createdAt = c.getString(6) ?: date.toString(),
                    comment = c.getString(7) ?: "",
                    accountUid = txAccountMap[uid] ?: fallbackAccountUid,
                    categoryUid = txCategoryMap[uid]
                )
            }
        }

        val transfers = mutableListOf<TransferItem>()
        runCatching {
            db.rawQuery(
                """
                SELECT uid, fromAmount, fromCurrencyCode, toAmount, date, comment
                FROM transfer WHERE isRemoved = 0
                """.trimIndent(),
                null
            ).use { c ->
                while (c.moveToNext()) {
                    val uid = c.getString(0)
                    val fromAcc = transferFromMap[uid] ?: continue
                    val toAcc = transferToMap[uid] ?: continue
                    transfers += TransferItem(
                        uid = uid,
                        fromAccountUid = fromAcc,
                        toAccountUid = toAcc,
                        fromAmountCents = c.getLong(1),
                        toAmountCents = c.getLong(3),
                        currencyCode = c.getString(2) ?: defaultCurrency,
                        date = parseLocalDateSafe(c.getString(4)) ?: LocalDate.now(),
                        comment = c.getString(5) ?: ""
                    )
                }
            }
        }

        val recurringPayments = mutableListOf<RecurringPayment>()
        val recurringTransfers = emptyList<RecurringTransfer>()
        val reminders = mutableListOf<ReminderItem>()
        runCatching {
            db.rawQuery(
                """
                SELECT uid, title, text, period, transactionType, startDate, time, enabled, amount, remindingType, addAutomatically
                FROM reminding WHERE isRemoved = 0
                """.trimIndent(),
                null
            ).use { c ->
                while (c.moveToNext()) {
                    val uid = c.getString(0)
                    val title = c.getString(1) ?: ""
                    val text = c.getString(2) ?: ""
                    val period = RecurringPeriod.fromDb(c.getString(3))
                    val txType = TransactionType.fromDb(c.getString(4))
                    val startDate = parseLocalDateSafe(c.getString(5)) ?: LocalDate.now()
                    val time = formatTimeString(c.getString(6) ?: "09:00")
                    val enabled = c.getInt(7) != 0
                    val amount = c.getLong(8)
                    val rType = c.getString(9) ?: "reminding"
                    val autoAdd = c.getInt(10) != 0

                    if (rType.equals("regularPayments", ignoreCase = true)) {
                        val periodUid = remindingPeriodMap[uid]
                        recurringPayments += RecurringPayment(
                            uid = uid,
                            title = title,
                            comment = text,
                            period = period,
                            type = txType,
                            startDate = startDate,
                            time = time,
                            enabled = enabled,
                            amountCents = amount,
                            addAutomatically = autoAdd,
                            accountUid = remindingAccountMap[uid] ?: fallbackAccountUid,
                            categoryUid = remindingCategoryMap[uid],
                            lastExecutedDate = periodUid?.let { periodLastExec[it] }
                        )
                    } else {
                        reminders += ReminderItem(
                            uid = uid,
                            title = title.ifBlank { DefaultCopy.reminderTitle() },
                            message = text.ifBlank { DefaultCopy.reminderMessage() },
                            period = period,
                            startDate = startDate,
                            time = time,
                            enabled = enabled
                        )
                    }
                }
            }
        }

        return ImportedBundle(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            transfers = transfers,
            recurringPayments = recurringPayments,
            reminders = reminders,
            defaultCurrencyCode = defaultCurrency
        )
    }

    fun exportJson(
        outputStream: OutputStream,
        accounts: List<Account>,
        categories: List<Category>,
        transactions: List<TransactionItem>,
        transfers: List<TransferItem>,
        recurringPayments: List<RecurringPayment>,
        recurringTransfers: List<RecurringTransfer>,
        reminders: List<ReminderItem>,
        settings: AppSettings
    ) {
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", LocalDate.now().toString())
            put("defaultCurrencyCode", settings.currencyCode)
            put("accounts", JSONArray().apply {
                accounts.forEach { a ->
                    put(JSONObject().apply {
                        put("uid", a.uid)
                        put("title", a.title)
                        put("icon", a.icon)
                        put("colorArgb", a.colorArgb)
                        put("currencyCode", a.currencyCode)
                        put("comment", a.comment)
                        put("ignoreInBalance", a.ignoreInBalance)
                        put("includeInStats", a.includeInStats)
                        put("isArchived", a.isArchived)
                        put("position", a.position)
                        put("balanceCents", a.balanceCents)
                    })
                }
            })
            put("categories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("uid", c.uid)
                        put("title", c.title)
                        put("type", c.type.dbValue)
                        put("icon", c.icon)
                        put("colorArgb", c.colorArgb)
                        put("useCount", c.useCount)
                        put("limitAmountCents", c.limitAmountCents)
                        put("position", c.position)
                        put("isArchived", c.isArchived)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("uid", t.uid)
                        put("type", t.type.dbValue)
                        put("amountCents", t.amountCents)
                        put("currencyCode", t.currencyCode)
                        put("date", t.date.toString())
                        put("createdAt", t.createdAt)
                        put("comment", t.comment)
                        put("accountUid", t.accountUid)
                        put("categoryUid", t.categoryUid ?: JSONObject.NULL)
                    })
                }
            })
            put("transfers", JSONArray().apply {
                transfers.forEach { tr ->
                    put(JSONObject().apply {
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
            })
            put("recurringPayments", JSONArray().apply {
                recurringPayments.forEach { r ->
                    put(JSONObject().apply {
                        put("uid", r.uid)
                        put("title", r.title)
                        put("comment", r.comment)
                        put("period", r.period.dbValue)
                        put("type", r.type.dbValue)
                        put("startDate", r.startDate.toString())
                        put("time", r.time)
                        put("enabled", r.enabled)
                        put("amountCents", r.amountCents)
                        put("addAutomatically", r.addAutomatically)
                        put("accountUid", r.accountUid)
                        put("categoryUid", r.categoryUid ?: JSONObject.NULL)
                        put("lastExecutedDate", r.lastExecutedDate?.toString() ?: JSONObject.NULL)
                    })
                }
            })
            put("recurringTransfers", JSONArray().apply {
                recurringTransfers.forEach { rt ->
                    put(JSONObject().apply {
                        put("uid", rt.uid)
                        put("title", rt.title)
                        put("fromAccountUid", rt.fromAccountUid)
                        put("toAccountUid", rt.toAccountUid)
                        put("amountCents", rt.amountCents)
                        put("period", rt.period.dbValue)
                        put("startDate", rt.startDate.toString())
                        put("lastExecutedDate", rt.lastExecutedDate?.toString() ?: JSONObject.NULL)
                        put("enabled", rt.enabled)
                        put("addAutomatically", rt.addAutomatically)
                        put("targetGoalCents", rt.targetGoalCents)
                        put("comment", rt.comment)
                    })
                }
            })
            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("uid", r.uid)
                        put("title", r.title)
                        put("message", r.message)
                        put("period", r.period.dbValue)
                        put("startDate", r.startDate.toString())
                        put("time", r.time)
                        put("enabled", r.enabled)
                    })
                }
            })
        }
        outputStream.writer(Charsets.UTF_8).use { it.write(root.toString(2)) }
    }

    fun parseJsonBackup(inputStream: InputStream): ImportedBundle {
        val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val currency = root.optString("defaultCurrencyCode", "EUR")

        val accounts = mutableListOf<Account>()
        val accArr = root.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accArr.length()) {
            val o = accArr.getJSONObject(i)
            accounts += Account(
                uid = o.getString("uid"),
                title = o.getString("title"),
                icon = o.optString("icon", "cash"),
                colorArgb = normalizeColorArgb(o.optLong("colorArgb", 0xFF9EBC8EL)),
                currencyCode = o.optString("currencyCode", currency),
                comment = o.optString("comment", ""),
                ignoreInBalance = o.optBoolean("ignoreInBalance", false),
                includeInStats = o.optBoolean("includeInStats", true),
                isArchived = o.optBoolean("isArchived", false),
                position = o.optInt("position", i),
                balanceCents = o.optLong("balanceCents", 0L)
            )
        }

        val categories = mutableListOf<Category>()
        val catArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val o = catArr.getJSONObject(i)
            categories += Category(
                uid = o.getString("uid"),
                title = o.getString("title"),
                type = TransactionType.fromDb(o.optString("type", "Expense")),
                icon = o.optString("icon", "other"),
                colorArgb = normalizeColorArgb(o.optLong("colorArgb", 0xFF68B145L)),
                useCount = o.optInt("useCount", 0),
                limitAmountCents = o.optLong("limitAmountCents", 0L),
                position = o.optInt("position", i),
                isArchived = o.optBoolean("isArchived", false)
            )
        }

        val transactions = mutableListOf<TransactionItem>()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            transactions += TransactionItem(
                uid = o.getString("uid"),
                type = TransactionType.fromDb(o.optString("type", "Expense")),
                amountCents = o.getLong("amountCents"),
                currencyCode = o.optString("currencyCode", currency),
                date = parseLocalDateSafe(o.optString("date")) ?: LocalDate.now(),
                createdAt = o.optString("createdAt", ""),
                comment = o.optString("comment", ""),
                accountUid = o.getString("accountUid"),
                categoryUid = if (o.isNull("categoryUid")) null else o.optString("categoryUid")
            )
        }

        val transfers = mutableListOf<TransferItem>()
        val trArr = root.optJSONArray("transfers") ?: JSONArray()
        for (i in 0 until trArr.length()) {
            val o = trArr.getJSONObject(i)
            transfers += TransferItem(
                uid = o.getString("uid"),
                fromAccountUid = o.getString("fromAccountUid"),
                toAccountUid = o.getString("toAccountUid"),
                fromAmountCents = o.getLong("fromAmountCents"),
                toAmountCents = o.getLong("toAmountCents"),
                currencyCode = o.optString("currencyCode", currency),
                date = parseLocalDateSafe(o.optString("date")) ?: LocalDate.now(),
                comment = o.optString("comment", "")
            )
        }

        val recurringPayments = mutableListOf<RecurringPayment>()
        val recArr = root.optJSONArray("recurringPayments") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val o = recArr.getJSONObject(i)
            recurringPayments += RecurringPayment(
                uid = o.getString("uid"),
                title = o.getString("title"),
                comment = o.optString("comment", ""),
                period = RecurringPeriod.fromDb(o.optString("period", "Month")),
                type = TransactionType.fromDb(o.optString("type", "Expense")),
                startDate = parseLocalDateSafe(o.optString("startDate")) ?: LocalDate.now(),
                time = formatTimeString(o.optString("time", "09:00")),
                enabled = o.optBoolean("enabled", true),
                amountCents = o.getLong("amountCents"),
                addAutomatically = o.optBoolean("addAutomatically", true),
                accountUid = o.getString("accountUid"),
                categoryUid = if (o.isNull("categoryUid")) null else o.optString("categoryUid"),
                lastExecutedDate = if (o.isNull("lastExecutedDate")) null else parseLocalDateSafe(o.optString("lastExecutedDate"))
            )
        }

        val recurringTransfers = mutableListOf<RecurringTransfer>()
        val rtArr = root.optJSONArray("recurringTransfers") ?: JSONArray()
        for (i in 0 until rtArr.length()) {
            val o = rtArr.getJSONObject(i)
            recurringTransfers += RecurringTransfer(
                uid = o.getString("uid"),
                title = o.getString("title"),
                fromAccountUid = o.getString("fromAccountUid"),
                toAccountUid = o.getString("toAccountUid"),
                amountCents = o.getLong("amountCents"),
                period = RecurringPeriod.fromDb(o.optString("period", "Month")),
                startDate = parseLocalDateSafe(o.optString("startDate")) ?: LocalDate.now(),
                lastExecutedDate = if (o.isNull("lastExecutedDate")) null else parseLocalDateSafe(o.optString("lastExecutedDate")),
                enabled = o.optBoolean("enabled", true),
                addAutomatically = o.optBoolean("addAutomatically", true),
                targetGoalCents = o.optLong("targetGoalCents", 0L),
                comment = o.optString("comment", "")
            )
        }

        val reminders = mutableListOf<ReminderItem>()
        val remArr = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until remArr.length()) {
            val o = remArr.getJSONObject(i)
            reminders += ReminderItem(
                uid = o.getString("uid"),
                title = o.optString("title", DefaultCopy.reminderTitle()),
                message = o.optString("message", ""),
                period = RecurringPeriod.fromDb(o.optString("period", "Day")),
                startDate = parseLocalDateSafe(o.optString("startDate")) ?: LocalDate.now(),
                time = formatTimeString(o.optString("time", "20:00")),
                enabled = o.optBoolean("enabled", true)
            )
        }

        return ImportedBundle(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            transfers = transfers,
            recurringPayments = recurringPayments,
            recurringTransfers = recurringTransfers,
            reminders = reminders,
            defaultCurrencyCode = currency
        )
    }

    fun exportCsv(
        outputStream: OutputStream,
        accounts: List<Account>,
        categories: List<Category>,
        transactions: List<TransactionItem>
    ) {
        val accMap = accounts.associateBy { it.uid }
        val catMap = categories.associateBy { it.uid }
        outputStream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        outputStream.writer(Charsets.UTF_8).use { writer ->
            writer.appendLine(L10n.get(S.CsvHeader))
            transactions.sortedByDescending { it.date }.forEach { tx ->
                val signedCents = if (tx.type == TransactionType.EXPENSE) -tx.amountCents else tx.amountCents
                val amountStr = String.format(Locale.getDefault(), "%.2f", signedCents / 100.0)
                val typeStr = if (tx.type == TransactionType.EXPENSE) L10n.get(S.ExpenseOne) else L10n.get(S.IncomeOne)
                val accName = accMap[tx.accountUid]?.title ?: tx.accountUid
                val catName = tx.categoryUid?.let { catMap[it]?.title } ?: L10n.get(S.CsvOpening)
                val safeComment = tx.comment.replace(";", ",").replace("\n", " ")
                writer.appendLine("${tx.date};$typeStr;$amountStr;${tx.currencyCode};$accName;$catName;$safeComment")
            }
        }
    }

    private fun parseLocalDateSafe(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        return runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()
    }

    private fun formatTimeString(raw: String): String {
        val parts = raw.split(":")
        if (parts.size < 2) return "09:00"
        val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: 9
        val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: 0
        return "%02d:%02d".format(h, m)
    }

    private fun normalizeColorArgb(value: Long): Long {
        val masked = value and 0xFFFFFFFFL
        return if ((masked and 0xFF000000L) == 0L) masked or 0xFF000000L else masked
    }
}
