package de.haushaltsbuch.expressive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.haushaltsbuch.expressive.data.ChartGranularity
import de.haushaltsbuch.expressive.data.TransactionType
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.ChartMode
import de.haushaltsbuch.expressive.ui.components.ExpressiveBalanceLineChart
import de.haushaltsbuch.expressive.ui.components.ExpressiveBarChart
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.ExpressiveWeekdayChart
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

private val IncomeAccent = Color(0xFF5FA585)
private val ExpenseAccent = Color(0xFFF5BC2C)
private val ProfitAccent = Color(0xFF6AB2F8)
private val LossAccent = Color(0xFFFF8661)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChartsScreen(viewModel: MainViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val recurringPayments by viewModel.recurringPayments.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val selectedAccountUid by viewModel.selectedAccountUid.collectAsState()

    var mode by remember { mutableStateOf(ChartMode.GENERAL) }
    var granularity by remember { mutableStateOf(ChartGranularity.MONTH) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var focusedCategoryUid by remember { mutableStateOf<String?>(null) }

    val activeAccount = remember(accounts, selectedAccountUid) {
        accounts.firstOrNull { it.uid == selectedAccountUid }
    }
    val activeCurrency = activeAccount?.currencyCode ?: settings.currencyCode
    val catMap = remember(categories) { categories.associateBy { it.uid } }
    val focusedCategory = remember(catMap, focusedCategoryUid) {
        focusedCategoryUid?.let { catMap[it] }
    }

    // Clear category drill-down if user switches to an incompatible mode
    LaunchedEffect(mode, focusedCategory) {
        if (focusedCategory != null) {
            if (mode == ChartMode.INCOME && focusedCategory.type != TransactionType.INCOME) {
                focusedCategoryUid = null
            } else if (mode == ChartMode.EXPENSE && focusedCategory.type != TransactionType.EXPENSE) {
                focusedCategoryUid = null
            }
        }
    }

    val activeType = if (mode == ChartMode.INCOME) TransactionType.INCOME else TransactionType.EXPENSE

    val entries = remember(transactions, accounts, selectedAccountUid, granularity, focusedCategoryUid) {
        viewModel.computeChartEntries(
            txs = transactions,
            accs = accounts,
            accountUid = selectedAccountUid,
            granularity = granularity,
            categoryUid = focusedCategoryUid
        )
    }
    var selectedIdx by remember(entries.size, granularity, selectedAccountUid, focusedCategoryUid) {
        mutableIntStateOf((entries.size - 1).coerceAtLeast(0))
    }
    val safeSelectedIdx = selectedIdx.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val selectedEntry = entries.getOrNull(safeSelectedIdx)
    val previousEntry = if (safeSelectedIdx > 0) entries.getOrNull(safeSelectedIdx - 1) else null

    val windowStats = remember(entries) {
        viewModel.computeChartWindowStats(entries)
    }

    val (_, topBreakdowns) = remember(selectedEntry, activeType, transactions, categories, accounts, selectedAccountUid) {
        if (selectedEntry == null) {
            0L to emptyList()
        } else {
            viewModel.computeBreakdowns(
                transactions,
                categories,
                accounts,
                selectedAccountUid,
                activeType,
                selectedEntry.startDate,
                selectedEntry.endDate
            )
        }
    }

    val previousBreakdownMap = remember(previousEntry, activeType, transactions, categories, accounts, selectedAccountUid) {
        if (previousEntry == null) {
            emptyMap()
        } else {
            viewModel.computeBreakdowns(
                transactions,
                categories,
                accounts,
                selectedAccountUid,
                activeType,
                previousEntry.startDate,
                previousEntry.endDate
            ).second.associate { it.category.uid to it.totalCents }
        }
    }

    val periodDetails = remember(
        selectedEntry, transactions, accounts, recurringPayments, selectedAccountUid, activeType, focusedCategoryUid
    ) {
        selectedEntry?.let {
            viewModel.computePeriodDetailStats(
                txs = transactions,
                accs = accounts,
                recurring = recurringPayments,
                accountUid = selectedAccountUid,
                entry = it,
                activeType = activeType,
                categoryUid = focusedCategoryUid
            )
        }
    }

    val weekdayWindowRange = remember(selectedEntry, entries) {
        if (selectedEntry != null && ChronoUnit.DAYS.between(selectedEntry.startDate, selectedEntry.endDate) >= 6L) {
            (selectedEntry.startDate to selectedEntry.endDate) to false
        } else if (entries.isNotEmpty()) {
            (entries.first().startDate to entries.last().endDate) to true
        } else {
            null
        }
    }

    val weekdayStats = remember(
        weekdayWindowRange, transactions, accounts, selectedAccountUid, activeType, focusedCategoryUid
    ) {
        weekdayWindowRange?.let { (range, _) ->
            viewModel.computeWeekdayStats(
                txs = transactions,
                accs = accounts,
                accountUid = selectedAccountUid,
                startDate = range.first,
                endDate = range.second,
                type = activeType,
                categoryUid = focusedCategoryUid
            )
        }.orEmpty()
    }

    val fixedVsVariable = remember(
        recurringPayments, accounts, selectedAccountUid, granularity, selectedEntry, mode, focusedCategoryUid
    ) {
        if (selectedEntry == null || mode == ChartMode.INCOME || focusedCategoryUid != null) {
            null
        } else {
            viewModel.computeFixedVsVariable(
                recurring = recurringPayments,
                accs = accounts,
                accountUid = selectedAccountUid,
                granularity = granularity,
                periodExpenseCents = selectedEntry.expenseCents
            )
        }
    }

    val budgetHealth = remember(categories, topBreakdowns, granularity, mode, focusedCategoryUid) {
        if (mode == ChartMode.INCOME || focusedCategoryUid != null) {
            null
        } else {
            viewModel.computeBudgetHealth(categories, topBreakdowns, granularity)
        }
    }

    val balanceTrend = remember(entries, transactions, transfers, accounts, selectedAccountUid, focusedCategoryUid) {
        if (focusedCategoryUid != null || entries.size < 2) {
            emptyList()
        } else {
            viewModel.computeBalanceTrend(
                entries = entries,
                txs = transactions,
                transfers = transfers,
                accs = accounts,
                accountUid = selectedAccountUid
            )
        }
    }

    val periodTransferFlow = remember(selectedEntry, transfers, accounts, selectedAccountUid, focusedCategoryUid) {
        if (selectedEntry == null || focusedCategoryUid != null) {
            null
        } else {
            viewModel.computePeriodTransferFlow(
                transfers = transfers,
                accs = accounts,
                accountUid = selectedAccountUid,
                startDate = selectedEntry.startDate,
                endDate = selectedEntry.endDate
            ).takeIf { it.hasActivity }
        }
    }

    val chartAverageCents = remember(windowStats, mode) {
        when (mode) {
            ChartMode.INCOME -> windowStats.avgIncomeCents
            ChartMode.EXPENSE, ChartMode.GENERAL -> windowStats.avgExpenseCents
        }.takeIf { it > 0L }
    }

    val dateShortFmt = remember(java.util.Locale.getDefault().language) { java.time.format.DateTimeFormatter.ofPattern(if (java.util.Locale.getDefault().language == "en") "MMM d" else if (java.util.Locale.getDefault().language == "fr") "d MMM" else "d. MMM", java.util.Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = s(S.ChartsTitle),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        Surface(
                            onClick = { accountMenuExpanded = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (activeAccount != null) {
                                    ExpressiveCategoryBadge(
                                        iconKey = activeAccount.icon,
                                        colorArgb = activeAccount.colorArgb,
                                        size = 20.dp,
                                        iconSize = 12.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = activeAccount?.title ?: s(S.Total),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 132.dp)
                                )
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = s(S.ChooseAccount),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = accountMenuExpanded,
                            onDismissRequest = { accountMenuExpanded = false }
                        ) {
                            val isGesamtSelected = selectedAccountUid == null
                            DropdownMenuItem(
                                modifier = Modifier.background(
                                    if (isGesamtSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                ),
                                text = {
                                    Column {
                                        Text(
                                            text = s(S.Total),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isGesamtSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        PrivacyMoneyText(
                                            cents = viewModel.computeStatsTotalBalanceCents(accounts),
                                            currencyCode = settings.currencyCode,
                                            hideBalances = settings.hideAccountBalances,
                                            compactMask = true,
                                            scrambleSeed = 711,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = if (isGesamtSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (isGesamtSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = s(S.Selected),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    viewModel.selectAccount(null)
                                    accountMenuExpanded = false
                                }
                            )
                            HorizontalDivider()
                            accounts.filter { !it.isArchived }.forEach { acc ->
                                val isAccSelected = selectedAccountUid == acc.uid
                                DropdownMenuItem(
                                    modifier = Modifier.background(
                                        if (isAccSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else Color.Transparent
                                    ),
                                    text = {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = acc.title,
                                                    fontWeight = if (isAccSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isAccSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (acc.isPot) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(
                                                        Icons.Rounded.Savings,
                                                        contentDescription = s(S.Pot),
                                                        modifier = Modifier.size(14.dp),
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                } else if (!acc.includeInStats) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(
                                                        Icons.Rounded.VisibilityOff,
                                                        contentDescription = s(S.Excluded),
                                                        modifier = Modifier.size(14.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            PrivacyMoneyText(
                                                cents = acc.balanceCents,
                                                currencyCode = acc.currencyCode,
                                                hideBalances = settings.hideAccountBalances,
                                                compactMask = true,
                                                scrambleSeed = acc.uid.hashCode(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        ExpressiveCategoryBadge(
                                            iconKey = acc.icon,
                                            colorArgb = acc.colorArgb,
                                            size = 30.dp,
                                            iconSize = 16.dp
                                        )
                                    },
                                    trailingIcon = {
                                        if (isAccSelected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = s(S.Selected),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectAccount(acc.uid)
                                        accountMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Connected ToggleButton Group: Allgemein | Ausgaben | Einkommen
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ChartMode.entries.forEachIndexed { idx, item ->
                        val shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            ChartMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = mode == item,
                            onCheckedChange = { if (it) mode = item },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shapes = shapes,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text(
                                item.localizedLabel(),
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Focused Category Drill-Down Banner
            if (focusedCategory != null) {
                item {
                    val isIncomeCat = focusedCategory.type == TransactionType.INCOME
                    val catTotal = if (isIncomeCat) windowStats.totalIncomeCents else windowStats.totalExpenseCents
                    val catAvg = if (isIncomeCat) windowStats.avgIncomeCents else windowStats.avgExpenseCents
                    val catMax = if (isIncomeCat) {
                        entries.maxOfOrNull { it.incomeCents } ?: 0L
                    } else {
                        entries.maxOfOrNull { it.expenseCents } ?: 0L
                    }
                    val catMin = if (isIncomeCat) {
                        entries.filter { it.incomeCents > 0L }.minOfOrNull { it.incomeCents } ?: 0L
                    } else {
                        entries.filter { it.expenseCents > 0L }.minOfOrNull { it.expenseCents } ?: 0L
                    }

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExpressiveCategoryBadge(
                                    iconKey = focusedCategory.icon,
                                    colorArgb = focusedCategory.colorArgb,
                                    size = 32.dp,
                                    iconSize = 17.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s(S.CategoryHistory),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = focusedCategory.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { focusedCategoryUid = null },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = s(S.ClearFilter),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniInlineStat(
                                    label = s(S.AveragePerUnit, L10n.unitSingular(granularity)),
                                    cents = catAvg,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    seed = 801,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniInlineStat(
                                    label = s(S.Min),
                                    cents = catMin,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    seed = 802,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniInlineStat(
                                    label = s(S.Max),
                                    cents = catMax,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    seed = 803,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniInlineStat(
                                    label = s(S.Total),
                                    cents = catTotal,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    seed = 804,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Main Bar Chart Card with Average Reference Line
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChartGranularity.entries.forEach { g ->
                                val selected = g == granularity
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent
                                        )
                                        .clickable { granularity = g }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = g.localizedLabel(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        ExpressiveBarChart(
                            entries = entries,
                            mode = mode,
                            selectedIndex = safeSelectedIdx,
                            onSelectIndex = { selectedIdx = it },
                            averageLineCents = chartAverageCents,
                            averageLineColor = focusedCategory?.let { Color(it.colorArgb) }
                                ?: if (mode == ChartMode.INCOME) IncomeAccent else ExpenseAccent,
                            accentColorOverride = focusedCategory?.let { Color(it.colorArgb) },
                            currencyCode = activeCurrency,
                            hideBalances = settings.hideAllAmounts
                        )
                    }
                }
            }

            // Selected Period KPI Summary Card + Vorzeitraum Trends + Daily Avg & Forecast
            if (selectedEntry != null) {
                item {
                    val savingsRate = if (focusedCategory == null && selectedEntry.incomeCents > 0L) {
                        ((selectedEntry.netCents.toDouble() / selectedEntry.incomeCents.toDouble()) * 100.0).roundToInt()
                    } else null

                    val incDelta = previousEntry?.let { computeDeltaPct(selectedEntry.incomeCents, it.incomeCents) }
                    val expDelta = previousEntry?.let { computeDeltaPct(selectedEntry.expenseCents, it.expenseCents) }
                    val netDelta = previousEntry?.let { computeDeltaPct(selectedEntry.netCents, it.netCents) }

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${selectedEntry.label} ${selectedEntry.subLabel}".trim(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (previousEntry != null) {
                                        Text(
                                            text = s(S.ComparedTo, "${previousEntry.label} ${previousEntry.subLabel}".trim()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (savingsRate != null) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (savingsRate >= 0) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = s(S.SavingsRate, savingsRate),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = if (savingsRate >= 0) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniPill(
                                    label = s(S.LegendIncome),
                                    cents = selectedEntry.incomeCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 301,
                                    accent = IncomeAccent,
                                    deltaPct = incDelta,
                                    higherIsGood = true,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = s(S.LegendExpense),
                                    cents = selectedEntry.expenseCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 302,
                                    accent = ExpenseAccent,
                                    deltaPct = expDelta,
                                    higherIsGood = false,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = if (selectedEntry.netCents >= 0) s(S.Profit) else s(S.Loss),
                                    cents = selectedEntry.netCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 303,
                                    accent = if (selectedEntry.netCents >= 0) ProfitAccent else LossAccent,
                                    deltaPct = netDelta,
                                    higherIsGood = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Daily average, per-transaction average, and ongoing forecast
                            if (periodDetails != null) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                val dailyAvg = if (mode == ChartMode.INCOME) periodDetails.dailyAvgIncomeCents
                                else periodDetails.dailyAvgExpenseCents
                                val perTxAvg = if (mode == ChartMode.INCOME) periodDetails.avgIncomePerTxCents
                                else periodDetails.avgExpensePerTxCents
                                val activeTxCount = if (mode == ChartMode.INCOME) periodDetails.incomeTxCount
                                else periodDetails.expenseTxCount

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricChipBox(
                                        label = s(S.AveragePerDay),
                                        cents = dailyAvg,
                                        subtitle = if (periodDetails.isOngoing) s(S.DayProgress, periodDetails.elapsedDays, periodDetails.daysInPeriod)
                                        else qty(periodDetails.daysInPeriod, S.DayCountOne, S.DayCountOther),
                                        currencyCode = activeCurrency,
                                        hideBalances = settings.hideAllAmounts,
                                        seed = 311,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MetricChipBox(
                                        label = s(S.AveragePerBooking),
                                        cents = perTxAvg,
                                        subtitle = qty(activeTxCount, S.BookingCountOne, S.BookingCountOther),
                                        currencyCode = activeCurrency,
                                        hideBalances = settings.hideAllAmounts,
                                        seed = 312,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (mode != ChartMode.INCOME && periodDetails.projectedExpenseCents != null) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.AutoGraph,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = s(S.Projection, L10n.unitSingular(granularity)),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                    if (periodDetails.remainingRecurringExpenseCents > 0L) {
                                                        PrivacyMoneyText(
                                                            cents = periodDetails.remainingRecurringExpenseCents,
                                                            currencyCode = activeCurrency,
                                                            hideBalances = settings.hideAllAmounts,
                                                            compactMask = true,
                                                            scrambleSeed = 314,
                                                            prefix = s(S.IncludingPrefix),
                                                            suffix = " offene Abos",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    } else {
                                                        Text(
                                                            text = s(S.ProjectedFromDays, periodDetails.elapsedDays, periodDetails.daysInPeriod),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            PrivacyMoneyText(
                                                cents = periodDetails.projectedExpenseCents,
                                                currencyCode = activeCurrency,
                                                hideBalances = settings.hideAllAmounts,
                                                compactMask = true,
                                                scrambleSeed = 313,
                                                prefix = "~ ",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            // Neutral Pot / Account Transfer Info Strip
                            if (periodTransferFlow != null) {
                                val isGlobalView = selectedAccountUid == null
                                val flowLabel = when {
                                    isGlobalView && periodTransferFlow.incomingCents > 0L && periodTransferFlow.outgoingCents == 0L ->
                                        s(S.MovedIntoPots)
                                    isGlobalView && periodTransferFlow.outgoingCents > 0L && periodTransferFlow.incomingCents == 0L ->
                                        s(S.TakenFromPots)
                                    isGlobalView -> s(S.PotTransfersNet)
                                    else -> s(S.TransfersCount, periodTransferFlow.transferCount)
                                }
                                val flowSub = if (isGlobalView) {
                                    s(S.NeutralNotExpense)
                                } else {
                                    s(S.NeutralNotIncomeOrExpense)
                                }
                                val displayCents = when {
                                    isGlobalView && periodTransferFlow.outgoingCents == 0L -> periodTransferFlow.incomingCents
                                    isGlobalView && periodTransferFlow.incomingCents == 0L -> -periodTransferFlow.outgoingCents
                                    else -> periodTransferFlow.netCents
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isGlobalView) Icons.Rounded.Savings else Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = flowLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    text = flowSub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        PrivacyMoneyText(
                                            cents = displayCents,
                                            currencyCode = activeCurrency,
                                            hideBalances = settings.hideAllAmounts,
                                            showPlusSign = !isGlobalView || periodTransferFlow.outgoingCents > 0L,
                                            compactMask = true,
                                            scrambleSeed = 319,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Period Window Averages & Min/Max Highlights
            if (entries.size > 1 && focusedCategory == null &&
                (windowStats.totalIncomeCents > 0L || windowStats.totalExpenseCents > 0L)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s(S.AverageOver, windowStats.periodCount, L10n.unitPlural(granularity)),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (windowStats.avgSavingsRatePct != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = s(S.AvgSavingsRate, windowStats.avgSavingsRatePct ?: 0),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniPill(
                                    label = s(S.AvgIncome),
                                    cents = windowStats.avgIncomeCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 321,
                                    accent = IncomeAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = s(S.AvgExpenses),
                                    cents = windowStats.avgExpenseCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 322,
                                    accent = ExpenseAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = s(S.AvgNet),
                                    cents = windowStats.avgNetCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 323,
                                    accent = if (windowStats.avgNetCents >= 0) ProfitAccent else LossAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val peakExp = windowStats.peakExpenseEntry
                            val bestNet = windowStats.bestNetEntry
                            if (peakExp != null || bestNet != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (peakExp != null) {
                                        val peakIdx = entries.indexOf(peakExp)
                                        ExtremeJumpPill(
                                            title = s(S.HighestExpenses),
                                            periodLabel = "${peakExp.label} ${peakExp.subLabel}".trim(),
                                            cents = peakExp.expenseCents,
                                            accent = LossAccent,
                                            currencyCode = activeCurrency,
                                            hideBalances = settings.hideAllAmounts,
                                            seed = 331,
                                            onClick = { if (peakIdx >= 0) selectedIdx = peakIdx },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (bestNet != null) {
                                        val bestIdx = entries.indexOf(bestNet)
                                        ExtremeJumpPill(
                                            title = s(S.BestResult),
                                            periodLabel = "${bestNet.label} ${bestNet.subLabel}".trim(),
                                            cents = bestNet.netCents,
                                            accent = IncomeAccent,
                                            currencyCode = activeCurrency,
                                            hideBalances = settings.hideAllAmounts,
                                            seed = 332,
                                            onClick = { if (bestIdx >= 0) selectedIdx = bestIdx },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Cumulative Balance / Wealth Trend Card
            if (balanceTrend.size >= 2) {
                item {
                    val selectedPt = balanceTrend.getOrNull(safeSelectedIdx) ?: balanceTrend.last()
                    val windowNetDelta = balanceTrend.last().balanceCents - balanceTrend.first().balanceCents

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s(S.BalanceTrend),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${selectedPt.label} ${selectedPt.subLabel}".trim() + ":",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        PrivacyMoneyText(
                                            cents = selectedPt.balanceCents,
                                            currencyCode = activeCurrency,
                                            hideBalances = settings.hideAccountBalances,
                                            compactMask = true,
                                            scrambleSeed = 341,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (windowNetDelta >= 0L) IncomeAccent.copy(alpha = 0.18f)
                                    else LossAccent.copy(alpha = 0.18f)
                                ) {
                                    PrivacyMoneyText(
                                        cents = windowNetDelta,
                                        currencyCode = activeCurrency,
                                        hideBalances = settings.hideAllAmounts,
                                        showPlusSign = true,
                                        compactMask = true,
                                        scrambleSeed = 342,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (windowNetDelta >= 0L) IncomeAccent else LossAccent,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            ExpressiveBalanceLineChart(
                                points = balanceTrend,
                                selectedIndex = safeSelectedIdx,
                                onSelectIndex = { selectedIdx = it }
                            )
                        }
                    }
                }
            }

            // Top Categories Section (clickable to chart category trend + Vorzeitraum delta + Budget health)
            if (topBreakdowns.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mode == ChartMode.INCOME) s(S.TopIncome) else s(S.TopExpenseCategories),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s(S.TapForHistory),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Budget Health Overview Banner (when limits exist on Month/Year)
                if (budgetHealth != null) {
                    item {
                        val budgetProgress = if (budgetHealth.totalBudgetCents > 0L) {
                            (budgetHealth.totalSpentInBudgetedCents.toFloat() / budgetHealth.totalBudgetCents.toFloat())
                                .coerceIn(0f, 1f)
                        } else 0f
                        val allWithin = budgetHealth.overLimitCount == 0

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (allWithin) MaterialTheme.colorScheme.surfaceContainerLow
                                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            if (allWithin) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = if (allWithin) IncomeAccent else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = s(S.BudgetsWithin, budgetHealth.withinLimitCount, budgetHealth.budgetedCount),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        PrivacyMoneyText(
                                            cents = budgetHealth.totalSpentInBudgetedCents,
                                            currencyCode = activeCurrency,
                                            hideBalances = settings.hideAllAmounts,
                                            compactMask = true,
                                            scrambleSeed = 351,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = " / ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        PrivacyMoneyText(
                                            cents = budgetHealth.totalBudgetCents,
                                            currencyCode = activeCurrency,
                                            hideBalances = settings.hideAllAmounts,
                                            compactMask = true,
                                            scrambleSeed = 352,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { budgetProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = if (allWithin) IncomeAccent else MaterialTheme.colorScheme.error,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                        }
                    }
                }

                itemsIndexed(topBreakdowns.take(6), key = { _, b -> b.category.uid }) { idx, b ->
                    val isFocused = focusedCategoryUid == b.category.uid
                    val prevCatCents = if (previousEntry != null) (previousBreakdownMap[b.category.uid] ?: 0L) else null
                    val catDelta = prevCatCents?.let { computeDeltaPct(b.totalCents, it) }
                    val isNewInPeriod = prevCatCents == 0L && b.totalCents > 0L
                    val budgetMultiplier = when (granularity) {
                        ChartGranularity.MONTH -> 1L
                        ChartGranularity.YEAR -> 12L
                        else -> 0L
                    }
                    val scaledLimit = if (mode != ChartMode.INCOME && budgetMultiplier > 0L) {
                        b.category.limitAmountCents * budgetMultiplier
                    } else 0L

                    Card(
                        onClick = {
                            if (isFocused) {
                                focusedCategoryUid = null
                            } else {
                                focusedCategoryUid = b.category.uid
                                if (mode == ChartMode.GENERAL) {
                                    mode = if (b.category.type == TransactionType.INCOME) ChartMode.INCOME else ChartMode.EXPENSE
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isFocused) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExpressiveCategoryBadge(
                                    iconKey = b.category.icon,
                                    colorArgb = b.category.colorArgb,
                                    size = 38.dp,
                                    iconSize = 19.dp,
                                    useExpressivePolygon = true,
                                    shapeSeed = idx
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            b.category.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isFocused) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ShowChart,
                                                contentDescription = s(S.CategoryHistory),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    val txWord = qty(b.transactionCount, S.BookingCountOne, S.BookingCountOther)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "${(b.percentage * 100).toInt()} % · ${b.transactionCount} $txWord",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (catDelta != null) {
                                            DeltaBadge(
                                                deltaPct = catDelta,
                                                higherIsGood = mode == ChartMode.INCOME
                                            )
                                        } else if (isNewInPeriod) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                                            ) {
                                                Text(
                                                    text = s(S.NewBadge),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                PrivacyMoneyText(
                                    cents = b.totalCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    compactMask = true,
                                    scrambleSeed = b.category.uid.hashCode(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (scaledLimit > 0L) {
                                val progress = (b.totalCents.toFloat() / scaledLimit.toFloat()).coerceIn(0f, 1f)
                                val over = b.totalCents > scaledLimit
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(CircleShape),
                                        color = if (over) MaterialTheme.colorScheme.error else Color(b.category.colorArgb),
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                    PrivacyMoneyText(
                                        cents = scaledLimit,
                                        currencyCode = activeCurrency,
                                        hideBalances = settings.hideAllAmounts,
                                        compactMask = true,
                                        scrambleSeed = b.category.uid.hashCode() xor 0x33,
                                        prefix = s(S.LimitPrefix),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Largest Single Transactions in Selected Period
            if (periodDetails != null && periodDetails.topTransactions.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (mode == ChartMode.INCOME) s(S.LargestIncome) else s(S.LargestBookings),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            periodDetails.topTransactions.forEachIndexed { i, tx ->
                                val cat = tx.categoryUid?.let { catMap[it] }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ExpressiveCategoryBadge(
                                        iconKey = cat?.icon ?: "other",
                                        colorArgb = cat?.colorArgb ?: 0xFF8A9A8AL,
                                        size = 34.dp,
                                        iconSize = 17.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = L10n.displayComment(tx.comment).ifBlank { cat?.title ?: s(S.BookingFallback) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = buildString {
                                            append(tx.date.format(dateShortFmt))
                                            if (tx.comment.isNotBlank() && cat != null) {
                                                append(" · ")
                                                append(cat.title)
                                            }
                                        }
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    PrivacyMoneyText(
                                        cents = tx.amountCents,
                                        currencyCode = activeCurrency,
                                        hideBalances = settings.hideAllAmounts,
                                        compactMask = true,
                                        scrambleSeed = tx.uid.hashCode(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (i < periodDetails.topTransactions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }
            }

            // Weekday Spending Pattern + No-Spend Days Card
            if (weekdayStats.any { it.totalCents > 0L }) {
                item {
                    val usingFullWindow = weekdayWindowRange?.second == true
                    val showNoSpend = mode != ChartMode.INCOME &&
                        periodDetails != null &&
                        periodDetails.elapsedDays > 1

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (mode == ChartMode.INCOME) s(S.IncomeByWeekday)
                                        else s(S.ExpenseByWeekday),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (usingFullWindow) s(S.AvgPerWeekdayWindow)
                                        else s(S.AvgPerWeekdayEntry, selectedEntry?.label.orEmpty()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (showNoSpend) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = IncomeAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = s(S.NoSpendDays, periodDetails.noSpendDays, periodDetails.elapsedDays),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = IncomeAccent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            ExpressiveWeekdayChart(
                                stats = weekdayStats,
                                accentColor = focusedCategory?.let { Color(it.colorArgb) }
                                    ?: if (mode == ChartMode.INCOME) IncomeAccent else ExpenseAccent,
                                currencyCode = activeCurrency,
                                hideBalances = settings.hideAllAmounts
                            )
                        }
                    }
                }
            }

            // Fixed vs Variable Costs Card
            if (fixedVsVariable != null) {
                item {
                    val fixedPctInt = (fixedVsVariable.fixedPercentage * 100f).roundToInt().coerceIn(0, 100)
                    val variablePctInt = (100 - fixedPctInt).coerceIn(0, 100)
                    val fixedWeight = fixedVsVariable.fixedPercentage.coerceIn(0.04f, 0.96f)

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s(S.FixedVsVariable),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                                                        Text(
                                        text = qty(fixedVsVariable.activeRecurringCount, S.ActiveSubOne, S.ActiveSubOther),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Segmented horizontal ratio bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (fixedPctInt > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(if (variablePctInt == 0) 1f else fixedWeight)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(ProfitAccent)
                                    )
                                }
                                if (variablePctInt > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(if (fixedPctInt == 0) 1f else (1f - fixedWeight))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(ExpenseAccent)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniPill(
                                    label = s(S.FixedCosts, fixedPctInt),
                                    cents = fixedVsVariable.fixedCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 361,
                                    accent = ProfitAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = s(S.VariableCosts, variablePctInt),
                                    cents = fixedVsVariable.variableCents,
                                    currencyCode = activeCurrency,
                                    hideBalances = settings.hideAllAmounts,
                                    scrambleSeed = 362,
                                    accent = ExpenseAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeDeltaPct(current: Long, previous: Long): Int? {
    if (previous == 0L) return null
    val pct = ((current - previous).toDouble() / abs(previous).toDouble() * 100.0).roundToInt()
    return pct.coerceIn(-999, 999)
}

private fun granularityUnitSingular(g: ChartGranularity): String = when (g) {
    ChartGranularity.YEAR -> L10n.unitSingular(ChartGranularity.YEAR)
    ChartGranularity.MONTH -> L10n.unitSingular(ChartGranularity.MONTH)
    ChartGranularity.WEEK -> L10n.unitSingular(ChartGranularity.WEEK)
    ChartGranularity.DAY -> L10n.unitSingular(ChartGranularity.DAY)
}

private fun granularityUnitPlural(g: ChartGranularity): String = when (g) {
    ChartGranularity.YEAR -> L10n.unitPlural(ChartGranularity.YEAR)
    ChartGranularity.MONTH -> L10n.unitPlural(ChartGranularity.MONTH)
    ChartGranularity.WEEK -> L10n.unitPlural(ChartGranularity.WEEK)
    ChartGranularity.DAY -> L10n.unitPlural(ChartGranularity.DAY)
}

@Composable
private fun DeltaBadge(
    deltaPct: Int,
    higherIsGood: Boolean
) {
    val isGood = if (higherIsGood) deltaPct >= 0 else deltaPct <= 0
    val color = when {
        deltaPct == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        isGood -> IncomeAccent
        else -> LossAccent
    }
    val prefix = when {
        deltaPct > 0 -> "+"
        else -> ""
    }
    val label = if (abs(deltaPct) >= 999) "${prefix}999+%" else "$prefix$deltaPct %"
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    cents: Long,
    currencyCode: String,
    hideBalances: Boolean,
    scrambleSeed: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    deltaPct: Int? = null,
    higherIsGood: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(3.dp))
            PrivacyMoneyText(
                cents = cents,
                currencyCode = currencyCode,
                hideBalances = hideBalances,
                compactMask = true,
                scrambleSeed = scrambleSeed,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (deltaPct != null) {
                Spacer(Modifier.height(3.dp))
                DeltaBadge(deltaPct = deltaPct, higherIsGood = higherIsGood)
            }
        }
    }
}

@Composable
private fun MetricChipBox(
    label: String,
    cents: Long,
    subtitle: String,
    currencyCode: String,
    hideBalances: Boolean,
    seed: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            PrivacyMoneyText(
                cents = cents,
                currencyCode = currencyCode,
                hideBalances = hideBalances,
                compactMask = true,
                scrambleSeed = seed,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExtremeJumpPill(
    title: String,
    periodLabel: String,
    cents: Long,
    accent: Color,
    currencyCode: String,
    hideBalances: Boolean,
    seed: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PrivacyMoneyText(
                    cents = cents,
                    currencyCode = currencyCode,
                    hideBalances = hideBalances,
                    compactMask = true,
                    scrambleSeed = seed,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MiniInlineStat(
    label: String,
    cents: Long,
    currencyCode: String,
    hideBalances: Boolean,
    seed: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            PrivacyMoneyText(
                cents = cents,
                currencyCode = currencyCode,
                hideBalances = hideBalances,
                compactMask = true,
                scrambleSeed = seed,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
