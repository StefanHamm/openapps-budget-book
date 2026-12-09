package de.haushaltsbuch.expressive.data

import de.haushaltsbuch.expressive.i18n.DefaultCopy
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.Locale

object BackupSerializer {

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
