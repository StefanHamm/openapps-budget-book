package de.haushaltsbuch.expressive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.Account
import de.haushaltsbuch.expressive.data.Category
import de.haushaltsbuch.expressive.data.RecurringTransfer
import de.haushaltsbuch.expressive.data.TransferPairCandidate
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.AutoBudgetCard
import de.haushaltsbuch.expressive.ui.components.AutoIconPicker
import de.haushaltsbuch.expressive.ui.components.CategoryIcons
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.Formatters
import de.haushaltsbuch.expressive.ui.components.IconContext
import de.haushaltsbuch.expressive.ui.components.IconRecommender
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import de.haushaltsbuch.expressive.ui.components.RecurringTransferEditorDialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(viewModel: MainViewModel) {
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val recurringTransfers by viewModel.recurringTransfers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val clipboard = LocalClipboardManager.current

    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showCreateAccount by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showTransferHistory by remember { mutableStateOf(false) }
    var showCreateAutoBudget by remember { mutableStateOf(false) }
    var editingAutoBudget by remember { mutableStateOf<RecurringTransfer?>(null) }
    var showConvertPairsDialog by remember { mutableStateOf(false) }
    val accMap = remember(accounts) { accounts.associateBy { it.uid } }
    val catMap = remember(categories) { categories.associateBy { it.uid } }

    val mainTotal = remember(accounts) { viewModel.computeTotalBalanceCents(null, includeIgnored = false) }
    val statsTotal = remember(accounts) { viewModel.computeStatsTotalBalanceCents(accounts) }
    val hasPots = remember(accounts) { accounts.any { !it.isArchived && it.isPot } }
    val detectedPairs = remember(transactions, accounts) {
        viewModel.detectTransferPairs(transactions, accounts)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s(S.NavAccounts), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { viewModel.togglePrivacyMode() }) {
                        Icon(
                            imageVector = if (settings.hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (settings.hideBalances) s(S.PrivacyOff) else s(S.PrivacyOn)
                        )
                    }
                    Button(
                        onClick = { showCreateAccount = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .height(36.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = s(S.Account),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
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
            // Expressive Balance Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (hasPots) s(S.Available) else s(S.Total),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PrivacyMoneyText(
                                cents = mainTotal,
                                currencyCode = settings.currencyCode,
                                hideBalances = settings.hideAccountBalances,
                                compactMask = false,
                                scrambleSeed = 101,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.togglePrivacyMode() }
                                    .padding(horizontal = 6.dp)
                            )
                            if (!settings.hideAccountBalances) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(
                                            AnnotatedString(Formatters.formatMoney(mainTotal, settings.currencyCode))
                                        )
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = s(S.CopyAmount),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        if (statsTotal != mainTotal) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Savings,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    PrivacyMoneyText(
                                        cents = statsTotal,
                                        currencyCode = settings.currencyCode,
                                        hideBalances = settings.hideAccountBalances,
                                        compactMask = true,
                                        scrambleSeed = 202,
                                        prefix = s(S.IncludingPots),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Action Tiles: Transferverlauf, Neue Überweisung, Auto-Budget
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        onClick = { showTransferHistory = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = s(S.History),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Card(
                        onClick = { if (accounts.size >= 2) showTransferDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = s(S.TransferAction),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Card(
                        onClick = { if (accounts.size >= 2) showCreateAutoBudget = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AutoMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = s(S.AutoBudget),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Banner when old book-out / book-in transfer pairs are detected
            if (detectedPairs.isNotEmpty()) {
                item {
                    Card(
                        onClick = { showConvertPairsDialog = true },
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (detectedPairs.size == 1) "1 doppelte Topf-Buchung erkannt"
                                    else "${detectedPairs.size} doppelte Topf-Buchungen erkannt",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = s(S.MergeHint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Section Header: Konten & Töpfe
            item {
                Text(
                    text = s(S.AccountsAndPots),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                )
            }

            // Account Cards
            items(accounts.filter { !it.isArchived }, key = { it.uid }) { account ->
                Card(
                    onClick = { editingAccount = account },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveCategoryBadge(
                            iconKey = account.icon,
                            colorArgb = account.colorArgb,
                            size = 44.dp,
                            iconSize = 23.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val statusSubtitle = when {
                                account.isPot -> s(S.PotInStats)
                                !account.includeInStats && account.ignoreInBalance -> s(S.ExcludedBalanceAndStats)
                                !account.includeInStats -> s(S.ExcludedFromStats)
                                else -> null
                            }
                            if (statusSubtitle != null) {
                                Text(
                                    text = statusSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (account.isPot) {
                            Icon(
                                Icons.Rounded.Savings,
                                contentDescription = s(S.Pot),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp)
                            )
                        } else if (!account.includeInStats) {
                            Icon(
                                Icons.Rounded.VisibilityOff,
                                contentDescription = s(S.Excluded),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp)
                            )
                        }
                        PrivacyMoneyText(
                            cents = account.balanceCents,
                            currencyCode = account.currencyCode,
                            hideBalances = settings.hideAccountBalances,
                            compactMask = true,
                            scrambleSeed = account.uid.hashCode(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Auto-Budgets (Automatic Pot-to-Pot Transfers) Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s(S.AutoBudgetsTitle),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (accounts.size >= 2) {
                        TextButton(onClick = { showCreateAutoBudget = true }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s(S.New))
                        }
                    }
                }
            }

            if (recurringTransfers.isEmpty()) {
                item {
                    Card(
                        onClick = { if (accounts.size >= 2) showCreateAutoBudget = true },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s(S.SetupAutoBudget),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = s(S.SetupAutoBudgetBody),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            } else {
                items(recurringTransfers, key = { it.uid }) { rt ->
                    AutoBudgetCard(
                        item = rt,
                        fromAccount = accMap[rt.fromAccountUid],
                        toAccount = accMap[rt.toAccountUid],
                        currencyCode = settings.currencyCode,
                        hideBalances = settings.hideAllAmounts,
                        hideAccountBalance = settings.hideAccountBalances,
                        onClick = { editingAutoBudget = rt },
                        onToggle = { viewModel.toggleRecurringTransfer(rt, it) },
                        onExecuteNow = { viewModel.executeRecurringTransferNow(rt) }
                    )
                }
            }
        }
    }

    if ((showCreateAutoBudget || editingAutoBudget != null) && accounts.size >= 2) {
        RecurringTransferEditorDialog(
            existing = editingAutoBudget,
            accounts = accounts,
            onDismiss = {
                showCreateAutoBudget = false
                editingAutoBudget = null
            },
            onSave = { saved ->
                viewModel.saveRecurringTransfer(saved)
                showCreateAutoBudget = false
                editingAutoBudget = null
            },
            onDelete = editingAutoBudget?.let { rt ->
                {
                    viewModel.deleteRecurringTransfer(rt.uid)
                    editingAutoBudget = null
                }
            }
        )
    }

    if (showCreateAccount || editingAccount != null) {
        AccountEditorDialog(
            account = editingAccount,
            onDismiss = {
                showCreateAccount = false
                editingAccount = null
            },
            onSave = { title, icon, color, ignore, includeStats, balance ->
                viewModel.saveAccount(
                    existingUid = editingAccount?.uid,
                    title = title,
                    icon = icon,
                    colorArgb = color,
                    ignoreInBalance = ignore,
                    includeInStats = includeStats,
                    targetBalanceCents = balance
                )
                showCreateAccount = false
                editingAccount = null
            },
            onDelete = editingAccount?.takeIf { accounts.size > 1 }?.let { acc ->
                {
                    viewModel.deleteAccount(acc.uid)
                    editingAccount = null
                }
            }
        )
    }

    if (showTransferDialog && accounts.size >= 2) {
        NewTransferDialog(
            accounts = accounts.filter { !it.isArchived },
            onDismiss = { showTransferDialog = false },
            onConfirm = { fromUid, toUid, amountCents, date, comment ->
                viewModel.createTransfer(fromUid, toUid, amountCents, date, comment)
                showTransferDialog = false
            }
        )
    }

    if (showConvertPairsDialog && detectedPairs.isNotEmpty()) {
        ConvertTransferPairsDialog(
            pairs = detectedPairs,
            accMap = accMap,
            catMap = catMap,
            hideBalances = settings.hideAllAmounts,
            onDismiss = { showConvertPairsDialog = false },
            onConfirm = { selected ->
                viewModel.convertTransferPairs(selected)
                showConvertPairsDialog = false
            }
        )
    }

    if (showTransferHistory) {
        ModalBottomSheet(onDismissRequest = { showTransferHistory = false }) {
            val accMap = accounts.associateBy { it.uid }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(s(S.History), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                if (transfers.isEmpty()) {
                    Text(
                        s(S.NoTransfersYet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    transfers.forEach { tr ->
                        ListItem(
                            headlineContent = {
                                Text("${accMap[tr.fromAccountUid]?.title ?: "?"} → ${accMap[tr.toAccountUid]?.title ?: "?"}")
                            },
                            supportingContent = {
                                Text("${tr.date}${if (tr.comment.isNotBlank()) " · ${tr.comment}" else ""}")
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PrivacyMoneyText(
                                        cents = tr.fromAmountCents,
                                        currencyCode = tr.currencyCode,
                                        hideBalances = settings.hideAllAmounts,
                                        compactMask = true,
                                        scrambleSeed = tr.uid.hashCode(),
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { viewModel.deleteTransfer(tr.uid) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = s(S.Delete))
                                    }
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AccountEditorDialog(
    account: Account?,
    onDismiss: () -> Unit,
    onSave: (title: String, icon: String, colorArgb: Long, ignoreInBalance: Boolean, includeInStats: Boolean, balanceCents: Long?) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember(account?.uid) { mutableStateOf(account?.title ?: "") }
    var autoSelectIcon by remember(account?.uid) { mutableStateOf(account == null) }
    var autoSelectColor by remember(account?.uid) { mutableStateOf(account == null) }
    var icon by remember(account?.uid) {
        mutableStateOf(account?.icon ?: IconRecommender.defaultIconKey(IconContext.ACCOUNT))
    }
    var colorArgb by remember(account?.uid) { mutableStateOf(account?.colorArgb ?: 0xFF9EBC8EL) }
    var ignoreInBalance by remember(account?.uid) { mutableStateOf(account?.ignoreInBalance ?: false) }
    var includeInStats by remember(account?.uid) { mutableStateOf(account?.includeInStats ?: true) }
    var balanceText by remember(account?.uid) {
        mutableStateOf(
            if (account != null) Formatters.formatEditableAmount(account.balanceCents)
            else "0,00"
        )
    }

    val recommendation = remember(title) {
        IconRecommender.recommend(title, IconContext.ACCOUNT)
    }

    LaunchedEffect(recommendation.bestMatch?.key, autoSelectIcon, autoSelectColor) {
        val best = recommendation.bestMatch
        if (autoSelectIcon) {
            icon = best?.key ?: IconRecommender.defaultIconKey(IconContext.ACCOUNT)
        }
        if (autoSelectColor && best != null) {
            colorArgb = best.defaultColorArgb
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (account == null) s(S.NewAccount) else s(S.EditAccount),
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = s(S.Delete))
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveCategoryBadge(
                        iconKey = icon,
                        colorArgb = colorArgb,
                        size = 52.dp,
                        iconSize = 26.dp,
                        animateChanges = true
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(s(S.AccountName)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text(if (account == null) s(S.OpeningBalanceField) else s(S.AdjustBalanceField)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                AutoIconPicker(
                    recommendation = recommendation,
                    selectedIconKey = icon,
                    labelsForAccount = true,
                    colorArgb = colorArgb,
                    autoSelectEnabled = autoSelectIcon,
                    onSelectIcon = { entry ->
                        icon = entry.key
                        autoSelectIcon = false
                        if (autoSelectColor) {
                            colorArgb = entry.defaultColorArgb
                        }
                    },
                    onEnableAutoSelect = {
                        autoSelectIcon = true
                        recommendation.bestMatch?.let { match ->
                            icon = match.key
                            if (autoSelectColor) {
                                colorArgb = match.defaultColorArgb
                            }
                        }
                    }
                )

                Text(s(S.Color), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CategoryIcons.colorPalette) { c ->
                        val selected = c == colorArgb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable {
                                    colorArgb = c
                                    autoSelectColor = false
                                }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s(S.TrackAsPot),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            s(S.TrackAsPotBody),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = ignoreInBalance, onCheckedChange = { ignoreInBalance = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s(S.IncludeInStats),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            s(S.IncludeInStatsBody),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = includeInStats, onCheckedChange = { includeInStats = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = balanceText.replace(".", "").replace(",", ".").toDoubleOrNull()
                    val cents = parsed?.let { (it * 100.0).roundToLong() }
                    val changed = account == null || cents != account.balanceCents
                    onSave(title, icon, colorArgb, ignoreInBalance, includeInStats, if (changed) cents else null)
                },
                enabled = title.isNotBlank()
            ) { Text(s(S.Save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewTransferDialog(
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onConfirm: (fromUid: String, toUid: String, amountCents: Long, date: LocalDate, comment: String) -> Unit
) {
    var fromUid by remember { mutableStateOf(accounts.first().uid) }
    var toUid by remember { mutableStateOf(accounts.getOrElse(1) { accounts.first() }.uid) }
    var amountText by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFmt = remember(java.util.Locale.getDefault().language) { java.time.format.DateTimeFormatter.ofPattern(if (java.util.Locale.getDefault().language == "en") "MMM d, yyyy" else if (java.util.Locale.getDefault().language == "fr") "d MMM yyyy" else "d. MMM yyyy", java.util.Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s(S.NewTransfer)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    s(S.TransferExplainer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(s(S.FromAccount), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(accounts) { acc ->
                        FilterChip(
                            selected = acc.uid == fromUid,
                            onClick = { fromUid = acc.uid },
                            label = { Text(acc.title) }
                        )
                    }
                }
                Text(s(S.ToAccount), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(accounts) { acc ->
                        FilterChip(
                            selected = acc.uid == toUid,
                            onClick = { toUid = acc.uid },
                            label = { Text(acc.title) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(s(S.AmountEuro)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s(S.Date), style = MaterialTheme.typography.labelLarge)
                        Text(
                            date.format(dateFmt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s(S.Change))
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(s(S.CommentOptional)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val cents = amountText.replace(".", "").replace(",", ".").toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
            Button(
                onClick = { onConfirm(fromUid, toUid, cents, date, comment) },
                enabled = fromUid != toUid && cents > 0L
            ) { Text(s(S.Transfer)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text(s(S.Ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(s(S.Cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun ConvertTransferPairsDialog(
    pairs: List<TransferPairCandidate>,
    accMap: Map<String, Account>,
    catMap: Map<String, Category>,
    hideBalances: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<TransferPairCandidate>) -> Unit
) {
    var selectedKeys by remember(pairs) {
        mutableStateOf(pairs.map { "${it.expenseTx.uid}:${it.incomeTx.uid}" }.toSet())
    }
    val dateFmt = remember(java.util.Locale.getDefault().language) { java.time.format.DateTimeFormatter.ofPattern(if (java.util.Locale.getDefault().language == "en") "MMM d, yyyy" else if (java.util.Locale.getDefault().language == "fr") "d MMM yyyy" else "d. MMM yyyy", java.util.Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = s(S.ConvertToTransfers),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    s(S.ConvertExplainer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                pairs.forEach { pair ->
                    val key = "${pair.expenseTx.uid}:${pair.incomeTx.uid}"
                    val checked = key in selectedKeys
                    val fromTitle = accMap[pair.expenseTx.accountUid]?.title ?: s(S.AccountFallback)
                    val toTitle = accMap[pair.incomeTx.accountUid]?.title ?: s(S.PotFallback)
                    val expCat = pair.expenseTx.categoryUid?.let { catMap[it]?.title }
                    val incCat = pair.incomeTx.categoryUid?.let { catMap[it]?.title }

                    Surface(
                        onClick = {
                            selectedKeys = if (checked) selectedKeys - key else selectedKeys + key
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedKeys = if (isChecked) selectedKeys + key else selectedKeys - key
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$fromTitle → $toTitle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detail = buildString {
                                    append(pair.expenseTx.date.format(dateFmt))
                                    val catHint = listOfNotNull(expCat, incCat).distinct().joinToString(" / ")
                                    if (catHint.isNotBlank()) {
                                        append(" · ")
                                        append(catHint)
                                    }
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            PrivacyMoneyText(
                                cents = pair.expenseTx.amountCents,
                                currencyCode = pair.expenseTx.currencyCode,
                                hideBalances = hideBalances,
                                compactMask = true,
                                scrambleSeed = pair.expenseTx.uid.hashCode(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val chosen = pairs.filter { "${it.expenseTx.uid}:${it.incomeTx.uid}" in selectedKeys }
            Button(
                onClick = { onConfirm(chosen) },
                enabled = chosen.isNotEmpty()
            ) {
                Text(s(S.ConvertCount, chosen.size))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )
}
