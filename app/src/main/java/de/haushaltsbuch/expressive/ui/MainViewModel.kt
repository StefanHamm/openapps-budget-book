package de.haushaltsbuch.expressive.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.haushaltsbuch.expressive.data.*
import de.haushaltsbuch.expressive.ui.components.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.roundToLong

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = HaushaltsbuchRepository(application)

    val accounts: StateFlow<List<Account>> = repo.accounts
    val categories: StateFlow<List<Category>> = repo.categories
    val transactions: StateFlow<List<TransactionItem>> = repo.transactions
    val transfers: StateFlow<List<TransferItem>> = repo.transfers
    val recurringPayments: StateFlow<List<RecurringPayment>> = repo.recurringPayments
    val recurringTransfers: StateFlow<List<RecurringTransfer>> = repo.recurringTransfers
    val reminders: StateFlow<List<ReminderItem>> = repo.reminders
    val settings: StateFlow<AppSettings> = repo.settings

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repo.processDueRecurringTransfers()
            if (count > 0) {
                _snackbarMessage.tryEmit(
                    if (count == 1) "1 automatisches Auto-Budget umgebucht"
                    else "$count automatische Auto-Budgets umgebucht"
                )
            }
        }
    }

    // Overview UI filters
    private val _selectedAccountUid = MutableStateFlow<String?>(null) // null = Gesamt
    val selectedAccountUid: StateFlow<String?> = _selectedAccountUid.asStateFlow()

    private val _selectedType = MutableStateFlow(TransactionType.EXPENSE)
    val selectedType: StateFlow<TransactionType> = _selectedType.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(PeriodFilter.WEEK)
    val selectedPeriod: StateFlow<PeriodFilter> = _selectedPeriod.asStateFlow()

    private val _anchorDate = MutableStateFlow(LocalDate.now())
    val anchorDate: StateFlow<LocalDate> = _anchorDate.asStateFlow()

    private val _customStartDate = MutableStateFlow(LocalDate.now().withDayOfMonth(1))
    val customStartDate: StateFlow<LocalDate> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow(LocalDate.now())
    val customEndDate: StateFlow<LocalDate> = _customEndDate.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun selectAccount(uid: String?) {
        _selectedAccountUid.value = uid
    }

    fun selectType(type: TransactionType) {
        _selectedType.value = type
    }

    fun selectPeriod(period: PeriodFilter) {
        _selectedPeriod.value = period
    }

    fun shiftPeriod(step: Long) {
        _anchorDate.value = Formatters.shiftAnchor(_selectedPeriod.value, _anchorDate.value, step)
    }

    fun resetAnchorToToday() {
        _anchorDate.value = LocalDate.now()
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        _customStartDate.value = start
        _customEndDate.value = end
        _selectedPeriod.value = PeriodFilter.CUSTOM
    }

    fun computeTotalBalanceCents(accountUid: String?, includeIgnored: Boolean = false): Long {
        val list = accounts.value.filter { !it.isArchived }
        return if (accountUid != null) {
            list.firstOrNull { it.uid == accountUid }?.balanceCents ?: 0L
        } else {
            list.filter { includeIgnored || !it.ignoreInBalance }.sumOf { it.balanceCents }
        }
    }

    fun computePotsBalanceCents(accs: List<Account> = accounts.value): Long =
        accs.filter { !it.isArchived && it.isPot }.sumOf { it.balanceCents }

    fun computeStatsTotalBalanceCents(accs: List<Account> = accounts.value): Long =
        accs.filter { !it.isArchived && it.includeInStats }.sumOf { it.balanceCents }

    private fun statsAccountUids(accs: List<Account>, accountUid: String?): Set<String> =
        if (accountUid != null) {
            setOf(accountUid)
        } else {
            accs.filter { it.includeInStats && !it.isArchived }.map { it.uid }.toSet()
        }

    fun computeBreakdowns(
        txs: List<TransactionItem>,
        cats: List<Category>,
        accs: List<Account>,
        accountUid: String?,
        type: TransactionType,
        start: LocalDate,
        end: LocalDate
    ): Pair<Long, List<CategoryBreakdown>> {
        val visibleAccounts = statsAccountUids(accs, accountUid)
        val filtered = txs.filter { tx ->
            tx.type == type &&
                tx.accountUid in visibleAccounts &&
                !tx.date.isBefore(start) &&
                !tx.date.isAfter(end) &&
                tx.categoryUid != null
        }
        val total = filtered.sumOf { it.amountCents }
        if (total <= 0L) return 0L to emptyList()

        val catMap = cats.associateBy { it.uid }
        val grouped = filtered.groupBy { it.categoryUid!! }
        val breakdowns = grouped.mapNotNull { (catUid, items) ->
            val cat = catMap[catUid] ?: return@mapNotNull null
            val sum = items.sumOf { it.amountCents }
            CategoryBreakdown(
                category = cat,
                totalCents = sum,
                transactionCount = items.size,
                percentage = sum.toFloat() / total.toFloat()
            )
        }.sortedByDescending { it.totalCents }
        return total to breakdowns
    }

    fun computeChartEntries(
        txs: List<TransactionItem>,
        accs: List<Account>,
        accountUid: String?,
        granularity: ChartGranularity,
        categoryUid: String? = null
    ): List<PeriodChartEntry> {
        val visibleAccounts = statsAccountUids(accs, accountUid)
        val filtered = txs.filter { tx ->
            tx.accountUid in visibleAccounts &&
                if (categoryUid != null) tx.categoryUid == categoryUid else tx.categoryUid != null
        }
        val today = LocalDate.now()
        val localeDe = Locale.GERMANY

        return when (granularity) {
            ChartGranularity.MONTH -> {
                val monthFmt = DateTimeFormatter.ofPattern("MMM", localeDe)
                (11 downTo 0).map { offset ->
                    val ym = YearMonth.from(today).minusMonths(offset.toLong())
                    val s = ym.atDay(1)
                    val e = ym.atEndOfMonth()
                    val slice = filtered.filter { !it.date.isBefore(s) && !it.date.isAfter(e) }
                    PeriodChartEntry(
                        label = s.format(monthFmt).trimEnd('.').replaceFirstChar { it.titlecase(localeDe) },
                        subLabel = ym.year.toString(),
                        startDate = s,
                        endDate = e,
                        incomeCents = slice.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                        expenseCents = slice.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
                    )
                }.dropWhile { it.incomeCents == 0L && it.expenseCents == 0L }.ifEmpty {
                    listOf(
                        PeriodChartEntry(
                            label = today.format(monthFmt).trimEnd('.'),
                            subLabel = today.year.toString(),
                            startDate = today.withDayOfMonth(1),
                            endDate = today.withDayOfMonth(today.lengthOfMonth()),
                            incomeCents = 0L,
                            expenseCents = 0L
                        )
                    )
                }
            }
            ChartGranularity.YEAR -> {
                val minYear = filtered.minOfOrNull { it.date.year } ?: today.year
                val startYear = minOf(minYear, today.year - 2)
                (startYear..today.year).map { year ->
                    val s = LocalDate.of(year, 1, 1)
                    val e = LocalDate.of(year, 12, 31)
                    val slice = filtered.filter { it.date.year == year }
                    PeriodChartEntry(
                        label = year.toString(),
                        subLabel = "",
                        startDate = s,
                        endDate = e,
                        incomeCents = slice.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                        expenseCents = slice.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
                    )
                }
            }
            ChartGranularity.WEEK -> {
                val fmt = DateTimeFormatter.ofPattern("d.M", localeDe)
                val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                (9 downTo 0).map { offset ->
                    val s = thisMonday.minusWeeks(offset.toLong())
                    val e = s.plusDays(6)
                    val slice = filtered.filter { !it.date.isBefore(s) && !it.date.isAfter(e) }
                    PeriodChartEntry(
                        label = s.format(fmt),
                        subLabel = "KW",
                        startDate = s,
                        endDate = e,
                        incomeCents = slice.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                        expenseCents = slice.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
                    )
                }
            }
            ChartGranularity.DAY -> {
                val fmt = DateTimeFormatter.ofPattern("d.M", localeDe)
                val dayFmt = DateTimeFormatter.ofPattern("EE", localeDe)
                (13 downTo 0).map { offset ->
                    val d = today.minusDays(offset.toLong())
                    val slice = filtered.filter { it.date == d }
                    PeriodChartEntry(
                        label = d.format(fmt),
                        subLabel = d.format(dayFmt).trimEnd('.'),
                        startDate = d,
                        endDate = d,
                        incomeCents = slice.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                        expenseCents = slice.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
                    )
                }
            }
        }
    }

    fun computeChartWindowStats(entries: List<PeriodChartEntry>): ChartWindowStats {
        if (entries.isEmpty()) {
            return ChartWindowStats(
                periodCount = 0,
                totalIncomeCents = 0L,
                totalExpenseCents = 0L,
                totalNetCents = 0L,
                avgIncomeCents = 0L,
                avgExpenseCents = 0L,
                avgNetCents = 0L,
                avgSavingsRatePct = null,
                peakExpenseEntry = null,
                minExpenseEntry = null,
                bestNetEntry = null
            )
        }
        val count = entries.size.toLong()
        val totalInc = entries.sumOf { it.incomeCents }
        val totalExp = entries.sumOf { it.expenseCents }
        val totalNet = totalInc - totalExp
        val avgSavings = if (totalInc > 0L) {
            ((totalNet.toDouble() / totalInc.toDouble()) * 100.0).roundToInt()
        } else null
        val nonZeroExp = entries.filter { it.expenseCents > 0L }
        val hasActivity = entries.any { it.incomeCents > 0L || it.expenseCents > 0L }
        return ChartWindowStats(
            periodCount = entries.size,
            totalIncomeCents = totalInc,
            totalExpenseCents = totalExp,
            totalNetCents = totalNet,
            avgIncomeCents = totalInc / count,
            avgExpenseCents = totalExp / count,
            avgNetCents = totalNet / count,
            avgSavingsRatePct = avgSavings,
            peakExpenseEntry = nonZeroExp.maxByOrNull { it.expenseCents },
            minExpenseEntry = nonZeroExp.minByOrNull { it.expenseCents },
            bestNetEntry = if (hasActivity) entries.maxByOrNull { it.netCents } else null
        )
    }

    fun computePeriodDetailStats(
        txs: List<TransactionItem>,
        accs: List<Account>,
        recurring: List<RecurringPayment>,
        accountUid: String?,
        entry: PeriodChartEntry,
        activeType: TransactionType,
        categoryUid: String? = null
    ): PeriodDetailStats {
        val visibleAccounts = statsAccountUids(accs, accountUid)
        val slice = txs.filter { tx ->
            tx.accountUid in visibleAccounts &&
                !tx.date.isBefore(entry.startDate) &&
                !tx.date.isAfter(entry.endDate) &&
                if (categoryUid != null) tx.categoryUid == categoryUid else tx.categoryUid != null
        }
        val expTxs = slice.filter { it.type == TransactionType.EXPENSE }
        val incTxs = slice.filter { it.type == TransactionType.INCOME }
        val expSum = expTxs.sumOf { it.amountCents }
        val incSum = incTxs.sumOf { it.amountCents }

        val today = LocalDate.now()
        val daysInPeriod = (ChronoUnit.DAYS.between(entry.startDate, entry.endDate) + 1L)
            .toInt().coerceAtLeast(1)
        val isOngoing = !today.isBefore(entry.startDate) && !today.isAfter(entry.endDate) && daysInPeriod > 1
        val elapsedDays = when {
            isOngoing -> (ChronoUnit.DAYS.between(entry.startDate, today) + 1L).toInt().coerceAtLeast(1)
            today.isBefore(entry.startDate) -> 0
            else -> daysInPeriod
        }
        val effectiveEnd = if (isOngoing) today else entry.endDate
        val expenseDates = expTxs.filter { !it.date.isAfter(effectiveEnd) }.map { it.date }.toSet()
        val noSpendDays = (elapsedDays - expenseDates.size).coerceAtLeast(0)

        var remainingRecurringCents = 0L
        if (isOngoing && categoryUid == null && today.isBefore(entry.endDate)) {
            val tomorrow = today.plusDays(1)
            recurring.filter {
                it.enabled && it.type == TransactionType.EXPENSE && it.accountUid in visibleAccounts
            }.forEach { item ->
                var occ = item.nextOccurrenceDate(tomorrow)
                var guard = 0
                while (!occ.isAfter(entry.endDate) && guard < 64) {
                    remainingRecurringCents += item.amountCents
                    occ = item.advance(occ)
                    guard++
                }
            }
        }

        val projectedExpenseCents = if (isOngoing && elapsedDays in 1 until daysInPeriod && (expSum > 0L || remainingRecurringCents > 0L)) {
            val linearPace = (expSum.toDouble() / elapsedDays.toDouble() * daysInPeriod.toDouble()).roundToLong()
            maxOf(linearPace, expSum + remainingRecurringCents)
        } else null

        val denom = elapsedDays.coerceAtLeast(1).toLong()
        val topTransactions = slice
            .filter { it.type == activeType }
            .sortedByDescending { it.amountCents }
            .take(5)

        return PeriodDetailStats(
            txCount = slice.size,
            expenseTxCount = expTxs.size,
            incomeTxCount = incTxs.size,
            avgExpensePerTxCents = if (expTxs.isNotEmpty()) expSum / expTxs.size else 0L,
            avgIncomePerTxCents = if (incTxs.isNotEmpty()) incSum / incTxs.size else 0L,
            daysInPeriod = daysInPeriod,
            elapsedDays = elapsedDays,
            isOngoing = isOngoing,
            dailyAvgExpenseCents = expSum / denom,
            dailyAvgIncomeCents = incSum / denom,
            noSpendDays = noSpendDays,
            projectedExpenseCents = projectedExpenseCents,
            remainingRecurringExpenseCents = remainingRecurringCents,
            topTransactions = topTransactions
        )
    }

    fun computeWeekdayStats(
        txs: List<TransactionItem>,
        accs: List<Account>,
        accountUid: String?,
        startDate: LocalDate,
        endDate: LocalDate,
        type: TransactionType,
        categoryUid: String? = null
    ): List<WeekdaySpendingStat> {
        val visibleAccounts = statsAccountUids(accs, accountUid)
        val today = LocalDate.now()
        val effectiveEnd = if (endDate.isAfter(today)) today else endDate
        if (effectiveEnd.isBefore(startDate)) return emptyList()

        val filtered = txs.filter { tx ->
            tx.type == type &&
                tx.accountUid in visibleAccounts &&
                !tx.date.isBefore(startDate) &&
                !tx.date.isAfter(effectiveEnd) &&
                if (categoryUid != null) tx.categoryUid == categoryUid else tx.categoryUid != null
        }

        val occurrences = mutableMapOf<DayOfWeek, Int>()
        var cursor = startDate
        while (!cursor.isAfter(effectiveEnd)) {
            occurrences[cursor.dayOfWeek] = (occurrences[cursor.dayOfWeek] ?: 0) + 1
            cursor = cursor.plusDays(1)
        }

        val labels = mapOf(
            DayOfWeek.MONDAY to "Mo",
            DayOfWeek.TUESDAY to "Di",
            DayOfWeek.WEDNESDAY to "Mi",
            DayOfWeek.THURSDAY to "Do",
            DayOfWeek.FRIDAY to "Fr",
            DayOfWeek.SATURDAY to "Sa",
            DayOfWeek.SUNDAY to "So"
        )

        val grouped = filtered.groupBy { it.date.dayOfWeek }
        val raw = DayOfWeek.entries.map { dow ->
            val items = grouped[dow].orEmpty()
            val total = items.sumOf { it.amountCents }
            val occ = (occurrences[dow] ?: 1).coerceAtLeast(1)
            WeekdaySpendingStat(
                dayOfWeek = dow,
                shortLabel = labels[dow] ?: dow.name.take(2),
                totalCents = total,
                avgPerDayCents = total / occ.toLong(),
                txCount = items.size,
                isPeak = false
            )
        }
        val peakAvg = raw.maxOfOrNull { it.avgPerDayCents } ?: 0L
        return if (peakAvg > 0L) {
            var marked = false
            raw.map { s ->
                if (!marked && s.avgPerDayCents == peakAvg) {
                    marked = true
                    s.copy(isPeak = true)
                } else s
            }
        } else raw
    }

    fun computeFixedVsVariable(
        recurring: List<RecurringPayment>,
        accs: List<Account>,
        accountUid: String?,
        granularity: ChartGranularity,
        periodExpenseCents: Long
    ): FixedVsVariableStats? {
        val visibleAccounts = statsAccountUids(accs, accountUid)
        val active = recurring.filter {
            it.enabled && it.type == TransactionType.EXPENSE && it.accountUid in visibleAccounts
        }
        if (active.isEmpty()) return null
        val monthlyFixed = active.sumOf { it.monthlyEquivalentCents() }
        if (monthlyFixed <= 0L) return null

        val scaledFixed = when (granularity) {
            ChartGranularity.MONTH -> monthlyFixed
            ChartGranularity.YEAR -> monthlyFixed * 12L
            ChartGranularity.WEEK -> (monthlyFixed * 12L) / 52L
            ChartGranularity.DAY -> monthlyFixed / 30L
        }
        val total = maxOf(periodExpenseCents, scaledFixed)
        val variable = (total - scaledFixed).coerceAtLeast(0L)
        val fixedPct = if (total > 0L) (scaledFixed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        return FixedVsVariableStats(
            fixedCents = scaledFixed,
            variableCents = variable,
            totalCents = total,
            fixedPercentage = fixedPct,
            activeRecurringCount = active.size
        )
    }

    fun computeBudgetHealth(
        cats: List<Category>,
        breakdowns: List<CategoryBreakdown>,
        granularity: ChartGranularity
    ): BudgetHealthStats? {
        val multiplier = when (granularity) {
            ChartGranularity.MONTH -> 1L
            ChartGranularity.YEAR -> 12L
            else -> return null
        }
        val budgetedCats = cats.filter { !it.isArchived && it.type == TransactionType.EXPENSE && it.limitAmountCents > 0L }
        if (budgetedCats.isEmpty()) return null

        val spentByCat = breakdowns.associate { it.category.uid to it.totalCents }
        var within = 0
        var over = 0
        var totalBudget = 0L
        var totalSpent = 0L
        budgetedCats.forEach { cat ->
            val limit = cat.limitAmountCents * multiplier
            val spent = spentByCat[cat.uid] ?: 0L
            totalBudget += limit
            totalSpent += spent
            if (spent <= limit) within++ else over++
        }
        return BudgetHealthStats(
            budgetedCount = budgetedCats.size,
            withinLimitCount = within,
            overLimitCount = over,
            totalBudgetCents = totalBudget,
            totalSpentInBudgetedCents = totalSpent
        )
    }

    fun computeBalanceTrend(
        entries: List<PeriodChartEntry>,
        txs: List<TransactionItem>,
        transfers: List<TransferItem>,
        accs: List<Account>,
        accountUid: String?
    ): List<BalanceTrendPoint> {
        if (entries.isEmpty()) return emptyList()
        val visibleAccounts = statsAccountUids(accs, accountUid)
        val relevantTxs = txs.filter { it.accountUid in visibleAccounts }
        val relevantTransfers = transfers.filter {
            it.fromAccountUid in visibleAccounts || it.toAccountUid in visibleAccounts
        }
        var prevBalance: Long? = null
        return entries.map { entry ->
            var bal = 0L
            for (tx in relevantTxs) {
                if (!tx.date.isAfter(entry.endDate)) {
                    if (tx.type == TransactionType.INCOME) bal += tx.amountCents else bal -= tx.amountCents
                }
            }
            for (tr in relevantTransfers) {
                if (!tr.date.isAfter(entry.endDate)) {
                    if (tr.toAccountUid in visibleAccounts) bal += tr.toAmountCents
                    if (tr.fromAccountUid in visibleAccounts) bal -= tr.fromAmountCents
                }
            }
            val delta = prevBalance?.let { bal - it } ?: entry.netCents
            prevBalance = bal
            BalanceTrendPoint(
                label = entry.label,
                subLabel = entry.subLabel,
                balanceCents = bal,
                netChangeCents = delta
            )
        }
    }

    fun computePeriodTransferFlow(
        transfers: List<TransferItem>,
        accs: List<Account>,
        accountUid: String?,
        startDate: LocalDate,
        endDate: LocalDate
    ): PeriodTransferFlow {
        val inPeriod = transfers.filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        if (inPeriod.isEmpty()) return PeriodTransferFlow(0L, 0L, 0)

        return if (accountUid != null) {
            var incoming = 0L
            var outgoing = 0L
            var count = 0
            for (tr in inPeriod) {
                var matched = false
                if (tr.toAccountUid == accountUid) {
                    incoming += tr.toAmountCents
                    matched = true
                }
                if (tr.fromAccountUid == accountUid) {
                    outgoing += tr.fromAmountCents
                    matched = true
                }
                if (matched) count++
            }
            PeriodTransferFlow(incomingCents = incoming, outgoingCents = outgoing, transferCount = count)
        } else {
            val potUids = accs.filter { !it.isArchived && it.isPot }.map { it.uid }.toSet()
            val regularUids = accs.filter { !it.isArchived && !it.ignoreInBalance && it.includeInStats }.map { it.uid }.toSet()
            var intoPots = 0L
            var outOfPots = 0L
            var count = 0
            for (tr in inPeriod) {
                if (tr.fromAccountUid in regularUids && tr.toAccountUid in potUids) {
                    intoPots += tr.toAmountCents
                    count++
                } else if (tr.fromAccountUid in potUids && tr.toAccountUid in regularUids) {
                    outOfPots += tr.fromAmountCents
                    count++
                }
            }
            PeriodTransferFlow(incomingCents = intoPots, outgoingCents = outOfPots, transferCount = count)
        }
    }

    fun detectTransferPairs(
        txs: List<TransactionItem>,
        accs: List<Account>
    ): List<TransferPairCandidate> {
        val activeAccountUids = accs.filter { !it.isArchived }.map { it.uid }.toSet()
        if (activeAccountUids.size < 2) return emptyList()

        val expenses = txs.filter {
            it.type == TransactionType.EXPENSE &&
                it.categoryUid != null &&
                it.amountCents > 0L &&
                it.accountUid in activeAccountUids
        }.sortedByDescending { it.date }

        val incomes = txs.filter {
            it.type == TransactionType.INCOME &&
                it.categoryUid != null &&
                it.amountCents > 0L &&
                it.accountUid in activeAccountUids
        }.sortedByDescending { it.date }

        if (expenses.isEmpty() || incomes.isEmpty()) return emptyList()

        val usedIncomeUids = mutableSetOf<String>()
        val result = mutableListOf<TransferPairCandidate>()

        for (exp in expenses) {
            val match = incomes.firstOrNull { inc ->
                inc.uid !in usedIncomeUids &&
                    inc.accountUid != exp.accountUid &&
                    inc.amountCents == exp.amountCents &&
                    inc.currencyCode == exp.currencyCode &&
                    inc.date == exp.date
            } ?: incomes.firstOrNull { inc ->
                inc.uid !in usedIncomeUids &&
                    inc.accountUid != exp.accountUid &&
                    inc.amountCents == exp.amountCents &&
                    inc.currencyCode == exp.currencyCode &&
                    kotlin.math.abs(ChronoUnit.DAYS.between(exp.date, inc.date)) <= 1L
            }
            if (match != null) {
                usedIncomeUids += match.uid
                result += TransferPairCandidate(expenseTx = exp, incomeTx = match)
            }
        }
        return result
    }

    fun convertTransferPairs(pairs: List<TransferPairCandidate>) {
        if (pairs.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val catTitles = categories.value.associate { it.uid to it.title }
            val count = repo.convertTransactionPairsToTransfers(pairs, catTitles)
            if (count > 0) {
                _snackbarMessage.tryEmit(
                    if (count == 1) "1 Buchungspaar in eine echte Umbuchung umgewandelt"
                    else "$count Buchungspaare in echte Umbuchungen umgewandelt"
                )
            }
        }
    }

    // --- CRUD ---
    fun saveTransaction(
        existingUid: String?,
        type: TransactionType,
        amountCents: Long,
        date: LocalDate,
        accountUid: String,
        categoryUid: String?,
        comment: String
    ) {
        if (amountCents <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            val item = TransactionItem(
                uid = existingUid ?: UUID.randomUUID().toString(),
                type = type,
                amountCents = amountCents,
                currencyCode = settings.value.currencyCode,
                date = date,
                createdAt = Instant.now().toString(),
                comment = comment.trim(),
                accountUid = accountUid,
                categoryUid = categoryUid
            )
            repo.upsertTransaction(item)
            _snackbarMessage.tryEmit(
                if (existingUid == null) "Buchung gespeichert" else "Buchung aktualisiert"
            )
        }
    }

    fun deleteTransaction(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteTransaction(uid)
            _snackbarMessage.tryEmit("Buchung gelöscht")
        }
    }

    fun saveAccount(
        existingUid: String?,
        title: String,
        icon: String,
        colorArgb: Long,
        ignoreInBalance: Boolean,
        includeInStats: Boolean,
        targetBalanceCents: Long?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = accounts.value.firstOrNull { it.uid == existingUid }
            val acc = Account(
                uid = existingUid ?: UUID.randomUUID().toString(),
                title = title.trim(),
                icon = icon,
                colorArgb = colorArgb,
                currencyCode = settings.value.currencyCode,
                ignoreInBalance = ignoreInBalance,
                includeInStats = includeInStats,
                position = existing?.position ?: accounts.value.size,
                balanceCents = existing?.balanceCents ?: 0L
            )
            repo.upsertAccount(acc, initialBalanceCents = targetBalanceCents)
            _snackbarMessage.tryEmit("Konto „${acc.title}“ gespeichert")
        }
    }

    fun deleteAccount(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteAccount(uid)
            if (_selectedAccountUid.value == uid) _selectedAccountUid.value = null
            _snackbarMessage.tryEmit("Konto gelöscht")
        }
    }

    fun createTransfer(
        fromUid: String,
        toUid: String,
        amountCents: Long,
        date: LocalDate,
        comment: String
    ) {
        if (fromUid == toUid || amountCents <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            repo.addTransfer(
                TransferItem(
                    uid = UUID.randomUUID().toString(),
                    fromAccountUid = fromUid,
                    toAccountUid = toUid,
                    fromAmountCents = amountCents,
                    toAmountCents = amountCents,
                    currencyCode = settings.value.currencyCode,
                    date = date,
                    comment = comment.trim()
                )
            )
            _snackbarMessage.tryEmit("Überweisung ausgeführt")
        }
    }

    fun deleteTransfer(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteTransfer(uid)
            _snackbarMessage.tryEmit("Überweisung gelöscht")
        }
    }

    fun saveCategory(
        existingUid: String?,
        title: String,
        type: TransactionType,
        icon: String,
        colorArgb: Long,
        limitAmountCents: Long
    ): Boolean {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return false
        val duplicateExists = categories.value.any {
            !it.isArchived &&
                it.type == type &&
                it.uid != existingUid &&
                it.title.trim().equals(trimmedTitle, ignoreCase = true)
        }
        if (duplicateExists) {
            _snackbarMessage.tryEmit("Kategorie „$trimmedTitle“ existiert bereits")
            return false
        }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = categories.value.firstOrNull { it.uid == existingUid }
            val cat = Category(
                uid = existingUid ?: UUID.randomUUID().toString(),
                title = trimmedTitle,
                type = type,
                icon = icon,
                colorArgb = colorArgb,
                useCount = existing?.useCount ?: 0,
                limitAmountCents = limitAmountCents.coerceAtLeast(0L),
                position = existing?.position ?: (categories.value.count { it.type == type } + 1)
            )
            val saved = repo.upsertCategory(cat)
            _snackbarMessage.tryEmit(
                if (saved) "Kategorie „${cat.title}“ gespeichert"
                else "Kategorie „${cat.title}“ existiert bereits"
            )
        }
        return true
    }

    fun deleteCategory(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteCategory(uid)
            _snackbarMessage.tryEmit("Kategorie gelöscht")
        }
    }

    fun deleteUnusedCategories(type: TransactionType? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repo.deleteUnusedCategories(type)
            val msg = when (count) {
                0 -> "Keine unbenutzten Kategorien vorhanden"
                1 -> "1 unbenutzte Kategorie gelöscht"
                else -> "$count unbenutzte Kategorien gelöscht"
            }
            _snackbarMessage.tryEmit(msg)
        }
    }

    fun migrateCategory(
        sourceCategoryUid: String,
        targetCategoryUid: String,
        transactionUids: Set<String>? = null,
        includeRecurringPayments: Boolean = true,
        deleteSourceCategory: Boolean = false
    ) {
        if (sourceCategoryUid == targetCategoryUid) return
        viewModelScope.launch(Dispatchers.IO) {
            val sourceTitle = categories.value.firstOrNull { it.uid == sourceCategoryUid }?.title
            val targetTitle = categories.value.firstOrNull { it.uid == targetCategoryUid }?.title ?: "Zielkategorie"
            val result = repo.migrateCategory(
                sourceCategoryUid = sourceCategoryUid,
                targetCategoryUid = targetCategoryUid,
                transactionUids = transactionUids,
                includeRecurringPayments = includeRecurringPayments,
                deleteSourceCategory = deleteSourceCategory
            )
            val parts = buildList {
                if (result.migratedTransactions > 0) {
                    add(
                        if (result.migratedTransactions == 1) "1 Buchung"
                        else "${result.migratedTransactions} Buchungen"
                    )
                }
                if (result.migratedRecurringPayments > 0) {
                    add(
                        if (result.migratedRecurringPayments == 1) "1 regelmäßige Zahlung"
                        else "${result.migratedRecurringPayments} regelmäßige Zahlungen"
                    )
                }
            }
            val msg = when {
                parts.isNotEmpty() && result.deletedSourceCategory && sourceTitle != null ->
                    "${parts.joinToString(" & ")} nach „$targetTitle“ migriert · „$sourceTitle“ gelöscht"
                parts.isNotEmpty() ->
                    "${parts.joinToString(" & ")} nach „$targetTitle“ migriert"
                result.deletedSourceCategory && sourceTitle != null ->
                    "Kategorie „$sourceTitle“ gelöscht"
                else -> "Keine passenden Buchungen zum Migrieren gefunden"
            }
            _snackbarMessage.tryEmit(msg)
        }
    }

    fun reassignTransactionsCategory(
        transactionUids: Set<String>,
        targetCategoryUid: String
    ) {
        if (transactionUids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val targetTitle = categories.value.firstOrNull { it.uid == targetCategoryUid }?.title ?: "Zielkategorie"
            val count = repo.reassignTransactionsCategory(transactionUids, targetCategoryUid)
            val msg = when (count) {
                0 -> "Keine Buchungen geändert"
                1 -> "1 Buchung nach „$targetTitle“ verschoben"
                else -> "$count Buchungen nach „$targetTitle“ verschoben"
            }
            _snackbarMessage.tryEmit(msg)
        }
    }

    fun saveRecurringPayment(item: RecurringPayment) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertRecurringPayment(item)
            _snackbarMessage.tryEmit("Regelmäßige Zahlung gespeichert")
        }
    }

    fun toggleRecurringPayment(item: RecurringPayment, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertRecurringPayment(item.copy(enabled = enabled))
        }
    }

    fun executeRecurringNow(item: RecurringPayment) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.executeRecurringNow(item)
            _snackbarMessage.tryEmit("„${item.title}“ gebucht")
        }
    }

    fun deleteRecurringPayment(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteRecurringPayment(uid)
            _snackbarMessage.tryEmit("Regelmäßige Zahlung gelöscht")
        }
    }

    fun saveRecurringTransfer(item: RecurringTransfer) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertRecurringTransfer(item)
            val ran = repo.processDueRecurringTransfers()
            _snackbarMessage.tryEmit(
                if (ran > 0) "Auto-Budget „${item.title}“ gespeichert & direkt umgebucht"
                else "Auto-Budget „${item.title}“ gespeichert"
            )
        }
    }

    fun toggleRecurringTransfer(item: RecurringTransfer, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertRecurringTransfer(item.copy(enabled = enabled))
        }
    }

    fun executeRecurringTransferNow(item: RecurringTransfer) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.executeRecurringTransferNow(item)
            _snackbarMessage.tryEmit("„${item.title}“ umgebucht")
        }
    }

    fun deleteRecurringTransfer(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteRecurringTransfer(uid)
            _snackbarMessage.tryEmit("Auto-Budget gelöscht")
        }
    }

    fun saveReminder(item: ReminderItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertReminder(item)
            _snackbarMessage.tryEmit("Erinnerung gespeichert")
        }
    }

    fun toggleReminder(item: ReminderItem, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertReminder(item.copy(enabled = enabled))
        }
    }

    fun deleteReminder(uid: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteReminder(uid)
            _snackbarMessage.tryEmit("Erinnerung gelöscht")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings.value)
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateSettings(next)
        }
    }

    fun togglePrivacyMode(fromShake: Boolean = false) {
        val current = settings.value
        val nextHidden = !current.hideBalances
        val next = current.copy(hideBalances = nextHidden)
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateSettings(next)
        }
        val msg = when {
            nextHidden && fromShake -> "Privatsphäre-Modus aktiviert (Schütteln)"
            nextHidden -> "Privatsphäre-Modus aktiviert"
            fromShake -> "Privatsphäre-Modus deaktiviert (Schütteln)"
            else -> "Privatsphäre-Modus deaktiviert"
        }
        _snackbarMessage.tryEmit(msg)
    }

    fun recalculateBalances() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.recalculateBalances()
            _snackbarMessage.tryEmit("Bilanzen neu berechnet")
        }
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllData()
            _selectedAccountUid.value = null
            _snackbarMessage.tryEmit("Alle Daten zurückgesetzt")
        }
    }

    // --- Backup & Import ---
    fun importMmBackupFile(file: java.io.File) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    file.inputStream().use { stream -> repo.importMmBackup(stream) }
                }.also { file.delete() }
            }
            result.onSuccess { s ->
                _selectedAccountUid.value = null
                _snackbarMessage.tryEmit(
                    "Import erfolgreich: ${s.accounts} Konten, ${s.categories} Kategorien, ${s.transactions} Buchungen, ${s.recurringPayments} Abos"
                )
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Import fehlgeschlagen: ${err.message}")
            }
        }
    }

    fun importMmBackupUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        repo.importMmBackup(stream)
                    } ?: error("Datei konnte nicht geöffnet werden")
                }
            }
            result.onSuccess { s ->
                _selectedAccountUid.value = null
                _snackbarMessage.tryEmit(
                    "Import erfolgreich: ${s.accounts} Konten, ${s.categories} Kategorien, ${s.transactions} Buchungen, ${s.recurringPayments} Abos"
                )
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Import fehlgeschlagen: ${err.message}")
            }
        }
    }

    fun importJsonUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        repo.importJsonBackup(stream)
                    } ?: error("Datei konnte nicht geöffnet werden")
                }
            }
            result.onSuccess { s ->
                _selectedAccountUid.value = null
                _snackbarMessage.tryEmit("JSON wiederhergestellt: ${s.transactions} Buchungen")
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Wiederherstellung fehlgeschlagen: ${err.message}")
            }
        }
    }

    fun exportJsonUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        repo.exportJsonBackup(out)
                    } ?: error("Speicherort konnte nicht geöffnet werden")
                }
            }
            result.onSuccess {
                _snackbarMessage.tryEmit("JSON-Sicherheitskopie gespeichert")
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Export fehlgeschlagen: ${err.message}")
            }
        }
    }

    fun exportCsvUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        repo.exportCsv(out)
                    } ?: error("Speicherort konnte nicht geöffnet werden")
                }
            }
            result.onSuccess {
                _snackbarMessage.tryEmit("CSV-Export gespeichert")
            }.onFailure { err ->
                _snackbarMessage.tryEmit("CSV-Export fehlgeschlagen: ${err.message}")
            }
        }
    }
}
