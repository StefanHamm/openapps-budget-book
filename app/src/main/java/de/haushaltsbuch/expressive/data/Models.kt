package de.haushaltsbuch.expressive.data

import java.time.DayOfWeek
import java.time.LocalDate

enum class TransactionType(val dbValue: String) {
    EXPENSE("Expense"),
    INCOME("Income");

    companion object {
        fun fromDb(value: String?): TransactionType =
            if (value.equals("Income", ignoreCase = true)) INCOME else EXPENSE
    }
}

enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("", ""),
    GERMAN("de", "Deutsch"),
    ENGLISH("en", "English"),
    FRENCH("fr", "Français");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank() || tag.equals("system", ignoreCase = true)) return SYSTEM
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: SYSTEM
        }
    }
}

enum class RecurringPeriod(val dbValue: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year");

    companion object {
        fun fromDb(value: String?): RecurringPeriod = when (value?.lowercase()) {
            "day" -> DAY
            "week" -> WEEK
            "year" -> YEAR
            else -> MONTH
        }
    }
}

enum class PeriodFilter {
    DAY, WEEK, MONTH, YEAR, CUSTOM
}

enum class ChartGranularity {
    YEAR, MONTH, WEEK, DAY
}

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

enum class PrivacyScope {
    MAIN_BALANCE, ALL_AMOUNTS
}

data class Account(
    val uid: String,
    val title: String,
    val icon: String = "cash",
    val colorArgb: Long = 0xFF9EBC8EL,
    val currencyCode: String = "EUR",
    val comment: String = "",
    val ignoreInBalance: Boolean = false,
    val includeInStats: Boolean = true,
    val isArchived: Boolean = false,
    val position: Int = 0,
    val balanceCents: Long = 0L
) {
    val isPot: Boolean get() = ignoreInBalance && includeInStats
}

data class Category(
    val uid: String,
    val title: String,
    val type: TransactionType,
    val icon: String = "other",
    val colorArgb: Long = 0xFF66B266L,
    val useCount: Int = 0,
    val limitAmountCents: Long = 0L,
    val position: Int = 0,
    val isArchived: Boolean = false
)

data class TransactionItem(
    val uid: String,
    val type: TransactionType,
    val amountCents: Long,
    val currencyCode: String = "EUR",
    val date: LocalDate,
    val createdAt: String,
    val comment: String = "",
    val accountUid: String,
    val categoryUid: String?
)

data class TransferItem(
    val uid: String,
    val fromAccountUid: String,
    val toAccountUid: String,
    val fromAmountCents: Long,
    val toAmountCents: Long,
    val currencyCode: String = "EUR",
    val date: LocalDate,
    val comment: String = ""
)

data class RecurringPayment(
    val uid: String,
    val title: String,
    val comment: String = "",
    val period: RecurringPeriod = RecurringPeriod.MONTH,
    val type: TransactionType = TransactionType.EXPENSE,
    val startDate: LocalDate,
    val time: String = "09:00",
    val enabled: Boolean = true,
    val amountCents: Long,
    val addAutomatically: Boolean = true,
    val accountUid: String,
    val categoryUid: String?,
    val lastExecutedDate: LocalDate? = null
) {
    fun nextOccurrenceDate(reference: LocalDate = LocalDate.now()): LocalDate {
        val anchor = lastExecutedDate?.let { advance(it) } ?: startDate
        var candidate = anchor
        var guard = 0
        while (candidate.isBefore(reference) && guard < 1000) {
            candidate = advance(candidate)
            guard++
        }
        return candidate
    }

    fun advance(from: LocalDate): LocalDate = when (period) {
        RecurringPeriod.DAY -> from.plusDays(1)
        RecurringPeriod.WEEK -> from.plusWeeks(1)
        RecurringPeriod.MONTH -> from.plusMonths(1)
        RecurringPeriod.YEAR -> from.plusYears(1)
    }

    fun monthlyEquivalentCents(): Long = when (period) {
        RecurringPeriod.DAY -> amountCents * 30
        RecurringPeriod.WEEK -> (amountCents * 52) / 12
        RecurringPeriod.MONTH -> amountCents
        RecurringPeriod.YEAR -> amountCents / 12
    }
}

data class ReminderItem(
    val uid: String,
    val title: String,
    val message: String,
    val period: RecurringPeriod = RecurringPeriod.DAY,
    val startDate: LocalDate = LocalDate.now(),
    val time: String = "20:00",
    val enabled: Boolean = true
)

data class RecurringTransfer(
    val uid: String,
    val title: String,
    val fromAccountUid: String,
    val toAccountUid: String,
    val amountCents: Long,
    val period: RecurringPeriod = RecurringPeriod.MONTH,
    val startDate: LocalDate = LocalDate.now(),
    val lastExecutedDate: LocalDate? = null,
    val enabled: Boolean = true,
    val addAutomatically: Boolean = true,
    val targetGoalCents: Long = 0L,
    val comment: String = ""
) {
    fun advance(from: LocalDate): LocalDate = when (period) {
        RecurringPeriod.DAY -> from.plusDays(1)
        RecurringPeriod.WEEK -> from.plusWeeks(1)
        RecurringPeriod.MONTH -> from.plusMonths(1)
        RecurringPeriod.YEAR -> from.plusYears(1)
    }

    fun nextDueDate(): LocalDate = lastExecutedDate?.let { advance(it) } ?: startDate

    fun nextOccurrenceDate(reference: LocalDate = LocalDate.now()): LocalDate {
        var candidate = nextDueDate()
        var guard = 0
        while (candidate.isBefore(reference) && guard < 1000) {
            candidate = advance(candidate)
            guard++
        }
        return candidate
    }

    fun monthlyEquivalentCents(): Long = when (period) {
        RecurringPeriod.DAY -> amountCents * 30
        RecurringPeriod.WEEK -> (amountCents * 52) / 12
        RecurringPeriod.MONTH -> amountCents
        RecurringPeriod.YEAR -> amountCents / 12
    }
}

data class AppSettings(
    val dynamicColor: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val currencyCode: String = "EUR",
    val hideBalances: Boolean = false,
    val shakeToHideEnabled: Boolean = true,
    val privacyScope: PrivacyScope = PrivacyScope.MAIN_BALANCE,
    val secureScreenInPrivacyMode: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM
) {
    val hideAccountBalances: Boolean get() = hideBalances
    val hideAllAmounts: Boolean get() = hideBalances && privacyScope == PrivacyScope.ALL_AMOUNTS
}

data class CategoryBreakdown(
    val category: Category,
    val totalCents: Long,
    val transactionCount: Int,
    val percentage: Float
)

data class PeriodChartEntry(
    val label: String,
    val subLabel: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val incomeCents: Long,
    val expenseCents: Long
) {
    val netCents: Long get() = incomeCents - expenseCents
}

data class ChartWindowStats(
    val periodCount: Int,
    val totalIncomeCents: Long,
    val totalExpenseCents: Long,
    val totalNetCents: Long,
    val avgIncomeCents: Long,
    val avgExpenseCents: Long,
    val avgNetCents: Long,
    val avgSavingsRatePct: Int?,
    val peakExpenseEntry: PeriodChartEntry?,
    val minExpenseEntry: PeriodChartEntry?,
    val bestNetEntry: PeriodChartEntry?
)

data class PeriodDetailStats(
    val txCount: Int,
    val expenseTxCount: Int,
    val incomeTxCount: Int,
    val avgExpensePerTxCents: Long,
    val avgIncomePerTxCents: Long,
    val daysInPeriod: Int,
    val elapsedDays: Int,
    val isOngoing: Boolean,
    val dailyAvgExpenseCents: Long,
    val dailyAvgIncomeCents: Long,
    val noSpendDays: Int,
    val projectedExpenseCents: Long?,
    val remainingRecurringExpenseCents: Long,
    val topTransactions: List<TransactionItem>
)

data class WeekdaySpendingStat(
    val dayOfWeek: DayOfWeek,
    val shortLabel: String,
    val totalCents: Long,
    val avgPerDayCents: Long,
    val txCount: Int,
    val isPeak: Boolean
)

data class FixedVsVariableStats(
    val fixedCents: Long,
    val variableCents: Long,
    val totalCents: Long,
    val fixedPercentage: Float,
    val activeRecurringCount: Int
)

data class BudgetHealthStats(
    val budgetedCount: Int,
    val withinLimitCount: Int,
    val overLimitCount: Int,
    val totalBudgetCents: Long,
    val totalSpentInBudgetedCents: Long
)

data class BalanceTrendPoint(
    val label: String,
    val subLabel: String,
    val balanceCents: Long,
    val netChangeCents: Long
)

data class ImportSummary(
    val accounts: Int,
    val categories: Int,
    val transactions: Int,
    val transfers: Int,
    val recurringPayments: Int,
    val reminders: Int
)

data class CategoryMigrationResult(
    val migratedTransactions: Int,
    val migratedRecurringPayments: Int,
    val deletedSourceCategory: Boolean
)

data class TransferPairCandidate(
    val expenseTx: TransactionItem,
    val incomeTx: TransactionItem
)

data class PeriodTransferFlow(
    val incomingCents: Long,
    val outgoingCents: Long,
    val transferCount: Int
) {
    val hasActivity: Boolean get() = transferCount > 0 && (incomingCents > 0L || outgoingCents > 0L)
    val netCents: Long get() = incomingCents - outgoingCents
}
