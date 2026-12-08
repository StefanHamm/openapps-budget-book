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
                title = { Text("Konten", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { viewModel.togglePrivacyMode() }) {
                        Icon(
                            imageVector = if (settings.hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (settings.hideBalances) "Privatsphäre-Modus aus" else "Privatsphäre-Modus an"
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
                            text = "Konto",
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
                            text = if (hasPots) "Verfügbar" else "Gesamt",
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
                                        contentDescription = "Betrag kopieren",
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
                                        prefix = "Inkl. Töpfe: ",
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
                                text = "Verlauf",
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
                                text = "Überweisen",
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
                                text = "Auto-Budget",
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
                                    text = "Aus-/Einbuchungen als echte Umbuchungen zusammenführen, damit deine Statistik stimmt.",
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
                    text = "Konten & Töpfe",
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
                                account.isPot -> "Topf · in Statistiken enthalten"
                                !account.includeInStats && account.ignoreInBalance -> "Aus Saldo & Statistik ausgenommen"
                                !account.includeInStats -> "Aus Statistik ausgenommen"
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
                                contentDescription = "Topf",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp)
                            )
                        } else if (!account.includeInStats) {
                            Icon(
                                Icons.Rounded.VisibilityOff,
                                contentDescription = "Ausgenommen",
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
                        text = "Auto-Budgets (Topf → Topf)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (accounts.size >= 2) {
                        TextButton(onClick = { showCreateAutoBudget = true }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Neu")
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
                                    text = "Automatisches Topf-Budget einrichten",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Verschiebe z.B. jeden Monat automatisch 250 € vom Hauptkonto in deinen Urlaubstopf.",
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
                Text("Transferverlauf", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                if (transfers.isEmpty()) {
                    Text(
                        "Noch keine Überweisungen zwischen Konten vorhanden.",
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
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Löschen")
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
            if (account != null) String.format(java.util.Locale.GERMANY, "%.2f", account.balanceCents / 100.0)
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
                    text = if (account == null) "Neues Konto" else "Konto bearbeiten",
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Löschen")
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
                        label = { Text("Kontoname") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text(if (account == null) "Startsaldo (€)" else "Kontostand anpassen (€)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                AutoIconPicker(
                    recommendation = recommendation,
                    selectedIconKey = icon,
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

                Text("Farbe", style = MaterialTheme.typography.labelLarge)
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
                            "Als Topf / Sparziel führen",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Separat vom verfügbaren Hauptsaldo anzeigen (z. B. Urlaubstopf)",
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
                            "In Statistiken einbeziehen",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Echte Ausgaben & Einnahmen zählen in Gesamt-Diagrammen mit; Umbuchungen bleiben neutral",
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
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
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
    val dateFmt = remember { DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMANY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Neue Überweisung") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Verschiebt Geld zwischen Konten oder Töpfen, ohne Ausgaben- oder Einkommensstatistiken zu verfälschen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Von Konto", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(accounts) { acc ->
                        FilterChip(
                            selected = acc.uid == fromUid,
                            onClick = { fromUid = acc.uid },
                            label = { Text(acc.title) }
                        )
                    }
                }
                Text("Auf Konto", style = MaterialTheme.typography.labelLarge)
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
                    label = { Text("Betrag (€)") },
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
                        Text("Datum", style = MaterialTheme.typography.labelLarge)
                        Text(
                            date.format(dateFmt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ändern")
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Kommentar (optional)") },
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
            ) { Text("Überweisen") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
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
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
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
    val dateFmt = remember { DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMANY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "In Umbuchungen umwandeln",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Diese Aus- und Einbuchungen haben denselben Betrag am selben Tag zwischen zwei Konten. " +
                        "Nach der Umwandlung bleiben alle Kontostände exakt gleich – nur doppelte Ausgaben und Schein-Einnahmen verschwinden aus den Statistiken.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                pairs.forEach { pair ->
                    val key = "${pair.expenseTx.uid}:${pair.incomeTx.uid}"
                    val checked = key in selectedKeys
                    val fromTitle = accMap[pair.expenseTx.accountUid]?.title ?: "Konto"
                    val toTitle = accMap[pair.incomeTx.accountUid]?.title ?: "Topf"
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
                Text("Umwandeln (${chosen.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}
