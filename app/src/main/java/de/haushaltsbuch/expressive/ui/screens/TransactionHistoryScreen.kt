package de.haushaltsbuch.expressive.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.TransactionItem
import de.haushaltsbuch.expressive.data.TransactionType
import de.haushaltsbuch.expressive.data.TransferItem
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.Formatters
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import java.time.LocalDate
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

private enum class HistoryTypeFilter {
    ALL, EXPENSE, INCOME, TRANSFERS
}

private sealed class HistoryEntry(val date: LocalDate, val key: String) {
    data class Tx(val item: TransactionItem) : HistoryEntry(item.date, "tx_${item.uid}")
    data class Tr(val item: TransferItem) : HistoryEntry(item.date, "tr_${item.uid}")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionHistoryScreen(
    viewModel: MainViewModel,
    initialCategoryUid: String?,
    onBack: () -> Unit,
    onEditTransaction: (TransactionItem) -> Unit
) {
    val transactions by viewModel.transactions.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(HistoryTypeFilter.ALL) }
    var filterCategoryUid by remember(initialCategoryUid) { mutableStateOf(initialCategoryUid) }
    var filterAccountUid by remember { mutableStateOf<String?>(null) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkCategorySheet by remember { mutableStateOf(false) }
    var inspectingTransfer by remember { mutableStateOf<TransferItem?>(null) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedUids = emptySet()
    }

    LaunchedEffect(transactions) {
        if (selectedUids.isNotEmpty()) {
            val existingIds = transactions.map { it.uid }.toSet()
            val pruned = selectedUids.intersect(existingIds)
            if (pruned.size != selectedUids.size) {
                selectedUids = pruned
            }
        }
    }

    val accMap = remember(accounts) { accounts.associateBy { it.uid } }
    val catMap = remember(categories) { categories.associateBy { it.uid } }

    val filtered = remember(transactions, query, filterMode, filterCategoryUid, filterAccountUid, catMap, accMap) {
        if (filterMode == HistoryTypeFilter.TRANSFERS) {
            emptyList()
        } else {
            val typeFilter = when (filterMode) {
                HistoryTypeFilter.EXPENSE -> TransactionType.EXPENSE
                HistoryTypeFilter.INCOME -> TransactionType.INCOME
                else -> null
            }
            transactions.filter { tx ->
                (typeFilter == null || tx.type == typeFilter) &&
                    (filterCategoryUid == null || tx.categoryUid == filterCategoryUid) &&
                    (filterAccountUid == null || tx.accountUid == filterAccountUid) &&
                    (query.isBlank() ||
                        L10n.commentMatches(tx.comment, query) ||
                        (tx.categoryUid?.let { catMap[it]?.title } ?: L10n.get(S.OpeningBalanceNote)).contains(query, ignoreCase = true) ||
                        (accMap[tx.accountUid]?.title ?: "").contains(query, ignoreCase = true))
            }
        }
    }

    val filteredTransfers = remember(transfers, query, filterMode, filterCategoryUid, filterAccountUid, accMap) {
        if (filterCategoryUid != null || filterMode == HistoryTypeFilter.EXPENSE || filterMode == HistoryTypeFilter.INCOME) {
            emptyList()
        } else {
            transfers.filter { tr ->
                (filterAccountUid == null || tr.fromAccountUid == filterAccountUid || tr.toAccountUid == filterAccountUid) &&
                    (query.isBlank() ||
                        L10n.transferQueryMatches(query) ||
                        L10n.commentMatches(tr.comment, query) ||
                        (accMap[tr.fromAccountUid]?.title ?: "").contains(query, ignoreCase = true) ||
                        (accMap[tr.toAccountUid]?.title ?: "").contains(query, ignoreCase = true))
            }
        }
    }

    val selectedTransactions = remember(transactions, selectedUids) {
        if (selectedUids.isEmpty()) emptyList()
        else transactions.filter { it.uid in selectedUids }
    }
    val selectedTypes = remember(selectedTransactions) {
        selectedTransactions.map { it.type }.toSet()
    }
    val allFilteredSelected = remember(filtered, selectedUids) {
        filtered.isNotEmpty() && filtered.all { it.uid in selectedUids }
    }

    val groupedByDate = remember(filtered, filteredTransfers) {
        val combined = buildList<HistoryEntry> {
            filtered.forEach { add(HistoryEntry.Tx(it)) }
            filteredTransfers.forEach { add(HistoryEntry.Tr(it)) }
        }
        combined.groupBy { it.date }.toSortedMap(compareByDescending { it })
    }

    Scaffold(
        topBar = {
            if (selectionMode) {
                TopAppBar(
                    title = {
                        Text(
                            text = s(S.SelectedCount, selectedUids.size),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                selectionMode = false
                                selectedUids = emptySet()
                            }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = s(S.EndSelection))
                        }
                    },
                    actions = {
                        if (filtered.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    selectedUids = if (allFilteredSelected) {
                                        selectedUids - filtered.map { it.uid }.toSet()
                                    } else {
                                        selectedUids + filtered.map { it.uid }
                                    }
                                }
                            ) {
                                Text(if (allFilteredSelected) s(S.None) else s(S.SelectAllCount, filtered.size))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text(s(S.TxHistory), fontWeight = FontWeight.Bold)
                            val countText = buildString {
                                append(L10n.get(S.HistoryCount, filtered.size))
                                if (filteredTransfers.isNotEmpty()) {
                                    append(L10n.get(S.HistoryTransferCount, filteredTransfers.size))
                                }
                            }
                            Text(
                                countText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s(S.Back))
                        }
                    },
                    actions = {
                        if (filtered.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    selectionMode = true
                                    selectedUids = emptySet()
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .height(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = s(S.Migrate),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = selectionMode,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                Surface(
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val hintText = when {
                            selectedUids.isEmpty() -> s(S.SelectToRecategorize)
                            selectedTypes.size > 1 -> s(S.SelectOneTypeOnly)
                            else -> null
                        }
                        if (hintText != null) {
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedTypes.size > 1) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Button(
                            onClick = { showBulkCategorySheet = true },
                            enabled = selectedUids.isNotEmpty() && selectedTypes.size == 1,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedUids.isEmpty()) {
                                    s(S.ChangeCategory)
                                } else {
                                    s(S.ChangeCategoryCount, selectedUids.size)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        s(S.SearchHistory),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = s(S.Clear))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterMode == HistoryTypeFilter.ALL,
                        onClick = { filterMode = HistoryTypeFilter.ALL },
                        label = { Text(s(S.All)) }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == HistoryTypeFilter.EXPENSE,
                        onClick = {
                            filterMode = if (filterMode == HistoryTypeFilter.EXPENSE) HistoryTypeFilter.ALL else HistoryTypeFilter.EXPENSE
                        },
                        label = { Text(s(S.Expenses)) }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == HistoryTypeFilter.INCOME,
                        onClick = {
                            filterMode = if (filterMode == HistoryTypeFilter.INCOME) HistoryTypeFilter.ALL else HistoryTypeFilter.INCOME
                        },
                        label = { Text(s(S.Income)) }
                    )
                }
                if (transfers.isNotEmpty() && filterCategoryUid == null) {
                    item {
                        FilterChip(
                            selected = filterMode == HistoryTypeFilter.TRANSFERS,
                            onClick = {
                                filterMode = if (filterMode == HistoryTypeFilter.TRANSFERS) HistoryTypeFilter.ALL else HistoryTypeFilter.TRANSFERS
                            },
                            label = { Text(s(S.TransfersFilter)) }
                        )
                    }
                }
                if (filterCategoryUid != null) {
                    item {
                        val catName = catMap[filterCategoryUid]?.title ?: s(S.Category)
                        InputChip(
                            selected = true,
                            onClick = { filterCategoryUid = null },
                            label = { Text(catName) },
                            trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                items(accounts.filter { !it.isArchived }) { acc ->
                    FilterChip(
                        selected = filterAccountUid == acc.uid,
                        onClick = { filterAccountUid = if (filterAccountUid == acc.uid) null else acc.uid },
                        label = { Text(acc.title) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                groupedByDate.forEach { (date, entriesForDay) ->
                    val dayNet = entriesForDay.sumOf { entry ->
                        when (entry) {
                            is HistoryEntry.Tx -> if (entry.item.type == TransactionType.INCOME) entry.item.amountCents else -entry.item.amountCents
                            is HistoryEntry.Tr -> {
                                val accUid = filterAccountUid
                                if (accUid == null) {
                                    0L
                                } else {
                                    var delta = 0L
                                    if (entry.item.toAccountUid == accUid) delta += entry.item.toAmountCents
                                    if (entry.item.fromAccountUid == accUid) delta -= entry.item.fromAmountCents
                                    delta
                                }
                            }
                        }
                    }
                    item(key = "hdr_$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatTransactionDateHeader(date),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            PrivacyMoneyText(
                                cents = dayNet,
                                currencyCode = settings.currencyCode,
                                hideBalances = settings.hideAllAmounts,
                                showPlusSign = true,
                                compactMask = true,
                                scrambleSeed = date.hashCode(),
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(entriesForDay, key = { it.key }) { entry ->
                        when (entry) {
                            is HistoryEntry.Tx -> {
                                val tx = entry.item
                                val cat = tx.categoryUid?.let { catMap[it] }
                                val acc = accMap[tx.accountUid]
                                val isSelected = selectionMode && tx.uid in selectedUids
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .combinedClickable(
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedUids = if (tx.uid in selectedUids) {
                                                        selectedUids - tx.uid
                                                    } else {
                                                        selectedUids + tx.uid
                                                    }
                                                } else {
                                                    onEditTransaction(tx)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    selectionMode = true
                                                }
                                                selectedUids = selectedUids + tx.uid
                                            }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            ExpressiveCategoryBadge(
                                                iconKey = cat?.icon ?: "bank",
                                                colorArgb = cat?.colorArgb ?: 0xFF607D8BL,
                                                size = 40.dp,
                                                iconSize = 20.dp
                                            )
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = s(S.Selected),
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cat?.title ?: s(S.OpeningOrAdjustment),
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val sub = buildString {
                                                append(acc?.title ?: s(S.AccountFallback))
                                                if (tx.comment.isNotBlank()) {
                                                    append(" · ")
                                                    append(L10n.displayComment(tx.comment))
                                                }
                                            }
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        val signed = if (tx.type == TransactionType.INCOME) tx.amountCents else -tx.amountCents
                                        PrivacyMoneyText(
                                            cents = signed,
                                            currencyCode = tx.currencyCode,
                                            hideBalances = settings.hideAllAmounts,
                                            showPlusSign = true,
                                            compactMask = true,
                                            scrambleSeed = tx.uid.hashCode(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = if (tx.type == TransactionType.INCOME)
                                                MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            is HistoryEntry.Tr -> {
                                val tr = entry.item
                                val fromTitle = accMap[tr.fromAccountUid]?.title ?: s(S.AccountFallback)
                                val toTitle = accMap[tr.toAccountUid]?.title ?: s(S.PotFallback)
                                val headline = when (filterAccountUid) {
                                    tr.toAccountUid -> s(S.TransferFrom, fromTitle)
                                    tr.fromAccountUid -> s(S.TransferTo, toTitle)
                                    else -> "$fromTitle → $toTitle"
                                }
                                val sub = buildString {
                                    append(s(S.TransferWord))
                                    if (tr.comment.isNotBlank()) {
                                        append(" · ")
                                        append(L10n.displayComment(tr.comment))
                                    }
                                }
                                val signedCents = when (filterAccountUid) {
                                    tr.toAccountUid -> tr.toAmountCents
                                    tr.fromAccountUid -> -tr.fromAmountCents
                                    else -> tr.fromAmountCents
                                }
                                val showSign = filterAccountUid != null

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(enabled = !selectionMode) { inspectingTransfer = tr }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = s(S.TransferWord),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = headline,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        PrivacyMoneyText(
                                            cents = signedCents,
                                            currencyCode = tr.currencyCode,
                                            hideBalances = settings.hideAllAmounts,
                                            showPlusSign = showSign,
                                            compactMask = true,
                                            scrambleSeed = tr.uid.hashCode(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBulkCategorySheet && selectedTypes.size == 1 && selectedUids.isNotEmpty()) {
        BulkCategoryAssignSheet(
            selectedCount = selectedUids.size,
            transactionType = selectedTypes.first(),
            categories = categories,
            onDismiss = { showBulkCategorySheet = false },
            onSelectCategory = { targetCategoryUid ->
                viewModel.reassignTransactionsCategory(selectedUids, targetCategoryUid)
                showBulkCategorySheet = false
                selectionMode = false
                selectedUids = emptySet()
            }
        )
    }

    inspectingTransfer?.let { tr ->
        val fromTitle = accMap[tr.fromAccountUid]?.title ?: s(S.AccountFallback)
        val toTitle = accMap[tr.toAccountUid]?.title ?: s(S.PotFallback)
        AlertDialog(
            onDismissRequest = { inspectingTransfer = null },
            title = { Text(s(S.TransferWord)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$fromTitle → $toTitle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    PrivacyMoneyText(
                        cents = tr.fromAmountCents,
                        currencyCode = tr.currencyCode,
                        hideBalances = settings.hideAllAmounts,
                        compactMask = false,
                        scrambleSeed = tr.uid.hashCode(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${s(S.Date)}: ${Formatters.formatTransactionDateHeader(tr.date)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tr.comment.isNotBlank()) {
                        Text(
                            text = s(S.NotePrefix, L10n.displayComment(tr.comment)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Text(
                        text = s(S.TransferNeutralBody),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingTransfer = null }) { Text(s(S.Close)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransfer(tr.uid)
                        inspectingTransfer = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s(S.Delete))
                }
            }
        )
    }
}
