package de.haushaltsbuch.expressive.ui.screens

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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.*
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.AutoBudgetCard
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.Formatters
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import de.haushaltsbuch.expressive.ui.components.RecurringTransferEditorDialog
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToLong
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlanningScreen(viewModel: MainViewModel) {
    val recurring by viewModel.recurringPayments.collectAsState()
    val recurringTransfers by viewModel.recurringTransfers.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Zahlungen, 1 = Auto-Budgets, 2 = Erinnerungen
    var searchQuery by remember { mutableStateOf("") }
    var editingRecurring by remember { mutableStateOf<RecurringPayment?>(null) }
    var showCreateRecurring by remember { mutableStateOf(false) }
    var editingTransfer by remember { mutableStateOf<RecurringTransfer?>(null) }
    var showCreateTransfer by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }
    var showCreateReminder by remember { mutableStateOf(false) }

    val accMap = remember(accounts) { accounts.associateBy { it.uid } }
    val catMap = remember(categories) { categories.associateBy { it.uid } }

    val filteredRecurring = remember(recurring, searchQuery) {
        recurring.filter {
            searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true)
        }.sortedBy { it.nextOccurrenceDate() }
    }

    val monthlyExpenseTotal = remember(recurring) {
        recurring.filter { it.enabled && it.type == TransactionType.EXPENSE }
            .sumOf { it.monthlyEquivalentCents() }
    }
    val monthlyIncomeTotal = remember(recurring) {
        recurring.filter { it.enabled && it.type == TransactionType.INCOME }
            .sumOf { it.monthlyEquivalentCents() }
    }
    val monthlyBudgetMoveTotal = remember(recurringTransfers) {
        recurringTransfers.filter { it.enabled }.sumOf { it.monthlyEquivalentCents() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s(S.PlanningTitle), fontWeight = FontWeight.Bold) },
                actions = {
                    val addLabel = when (tabIndex) {
                        0 -> s(S.AddPayment)
                        1 -> s(S.AddAutoBudget)
                        else -> s(S.AddReminder)
                    }
                    Button(
                        onClick = {
                            when (tabIndex) {
                                0 -> showCreateRecurring = true
                                1 -> if (accounts.size >= 2) showCreateTransfer = true
                                else -> showCreateReminder = true
                            }
                        },
                        enabled = tabIndex != 1 || accounts.size >= 2,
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
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = addLabel,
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ToggleButton(
                        checked = tabIndex == 0,
                        onCheckedChange = { if (it) tabIndex = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(s(S.Payments), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    ToggleButton(
                        checked = tabIndex == 1,
                        onCheckedChange = { if (it) tabIndex = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(s(S.Budgets), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    ToggleButton(
                        checked = tabIndex == 2,
                        onCheckedChange = { if (it) tabIndex = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(s(S.ReminderTab), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (tabIndex == 0) {
                // Monthly Fixkosten Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s(S.MonthlyFixed),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                PrivacyMoneyText(
                                    cents = monthlyExpenseTotal,
                                    currencyCode = settings.currencyCode,
                                    hideBalances = settings.hideAllAmounts,
                                    compactMask = true,
                                    scrambleSeed = 401,
                                    prefix = "- ",
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (monthlyIncomeTotal > 0L) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                                ) {
                                    PrivacyMoneyText(
                                        cents = monthlyIncomeTotal,
                                        currencyCode = settings.currencyCode,
                                        hideBalances = settings.hideAllAmounts,
                                        compactMask = true,
                                        scrambleSeed = 402,
                                        prefix = "+ ",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                s(S.SearchPayments),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(filteredRecurring, key = { it.uid }) { item ->
                    val nextDate = item.nextOccurrenceDate()
                    val cat = item.categoryUid?.let { catMap[it] }
                    val acc = accMap[item.accountUid]

                    Card(
                        onClick = { editingRecurring = item },
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (cat != null) {
                                    ExpressiveCategoryBadge(
                                        iconKey = cat.icon,
                                        colorArgb = cat.colorArgb,
                                        size = 40.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (item.addAutomatically) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = s(S.Auto),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val signed = if (item.type == TransactionType.EXPENSE) -item.amountCents else item.amountCents
                                    PrivacyMoneyText(
                                        cents = signed,
                                        currencyCode = settings.currencyCode,
                                        hideBalances = settings.hideAllAmounts,
                                        showPlusSign = true,
                                        compactMask = true,
                                        scrambleSeed = item.uid.hashCode(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (item.type == TransactionType.INCOME)
                                            MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = item.enabled,
                                    onCheckedChange = { viewModel.toggleRecurringPayment(item, it) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.EventRepeat,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.formatRecurringDate(nextDate, item.time),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (acc != null) {
                                        Text(
                                            text = "${acc.title} · ${item.period.localizedLabel()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(10.dp))

                                FilledTonalButton(
                                    onClick = { viewModel.executeRecurringNow(item) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(
                                        s(S.BookNow),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (tabIndex == 1) {
                // Auto-Budgets (Pot-to-Pot Automatic Transfers) Tab
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = s(S.MonthlyPotMoves),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                            PrivacyMoneyText(
                                cents = monthlyBudgetMoveTotal,
                                currencyCode = settings.currencyCode,
                                hideBalances = settings.hideAllAmounts,
                                compactMask = true,
                                scrambleSeed = 403,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = s(S.MonthlyPotMovesBody),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                if (recurringTransfers.isEmpty()) {
                    item {
                        Card(
                            onClick = { if (accounts.size >= 2) showCreateTransfer = true },
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.AutoMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    s(S.NoAutoBudgets),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    s(S.NoAutoBudgetsBody),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                            onClick = { editingTransfer = rt },
                            onToggle = { viewModel.toggleRecurringTransfer(rt, it) },
                            onExecuteNow = { viewModel.executeRecurringTransferNow(rt) }
                        )
                    }
                }
            } else {
                // Reminders Tab
                items(reminders, key = { it.uid }) { rem ->
                    Card(
                        onClick = { editingReminder = rem },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleMedium)
                                if (rem.message.isNotBlank()) {
                                    Text(
                                        rem.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    s(S.ClockSuffix, rem.period.localizedLabel(), rem.time),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = rem.enabled,
                                onCheckedChange = { viewModel.toggleReminder(rem, it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateRecurring || editingRecurring != null) {
        RecurringEditorDialog(
            item = editingRecurring,
            accounts = accounts.filter { !it.isArchived },
            categories = categories.filter { !it.isArchived },
            onDismiss = {
                showCreateRecurring = false
                editingRecurring = null
            },
            onSave = { saved ->
                viewModel.saveRecurringPayment(saved)
                showCreateRecurring = false
                editingRecurring = null
            },
            onDelete = editingRecurring?.let { rec ->
                {
                    viewModel.deleteRecurringPayment(rec.uid)
                    editingRecurring = null
                }
            }
        )
    }

    if ((showCreateTransfer || editingTransfer != null) && accounts.size >= 2) {
        RecurringTransferEditorDialog(
            existing = editingTransfer,
            accounts = accounts,
            onDismiss = {
                showCreateTransfer = false
                editingTransfer = null
            },
            onSave = { saved ->
                viewModel.saveRecurringTransfer(saved)
                showCreateTransfer = false
                editingTransfer = null
            },
            onDelete = editingTransfer?.let { rt ->
                {
                    viewModel.deleteRecurringTransfer(rt.uid)
                    editingTransfer = null
                }
            }
        )
    }

    if (showCreateReminder || editingReminder != null) {
        ReminderEditorDialog(
            item = editingReminder,
            onDismiss = {
                showCreateReminder = false
                editingReminder = null
            },
            onSave = { saved ->
                viewModel.saveReminder(saved)
                showCreateReminder = false
                editingReminder = null
            },
            onDelete = editingReminder?.let { r ->
                {
                    viewModel.deleteReminder(r.uid)
                    editingReminder = null
                }
            }
        )
    }
}

@Composable
private fun RecurringEditorDialog(
    item: RecurringPayment?,
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (RecurringPayment) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(item?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            if (item != null) Formatters.formatEditableAmount(item.amountCents)
            else ""
        )
    }
    var type by remember { mutableStateOf(item?.type ?: TransactionType.EXPENSE) }
    var period by remember { mutableStateOf(item?.period ?: RecurringPeriod.MONTH) }
    var accountUid by remember { mutableStateOf(item?.accountUid ?: accounts.firstOrNull()?.uid ?: "main") }
    var categoryUid by remember {
        mutableStateOf(
            item?.categoryUid ?: categories.firstOrNull { it.type == type }?.uid
        )
    }
    var addAuto by remember { mutableStateOf(item?.addAutomatically ?: true) }
    var time by remember { mutableStateOf(item?.time ?: "09:00") }

    val matchingCategories = remember(categories, type) { categories.filter { it.type == type } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item == null) s(S.NewRecurring) else s(S.EditRecurring),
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionType.EXPENSE,
                        onClick = {
                            type = TransactionType.EXPENSE
                            categoryUid = categories.firstOrNull { it.type == TransactionType.EXPENSE }?.uid
                        },
                        label = { Text(s(S.ExpenseOne)) }
                    )
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = {
                            type = TransactionType.INCOME
                            categoryUid = categories.firstOrNull { it.type == TransactionType.INCOME }?.uid
                        },
                        label = { Text(s(S.IncomeOne)) }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s(S.TitleField)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(s(S.AmountEuro)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurringPeriod.entries) { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.localizedLabel()) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accounts) { acc ->
                        FilterChip(
                            selected = accountUid == acc.uid,
                            onClick = { accountUid = acc.uid },
                            label = { Text(acc.title) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(matchingCategories) { cat ->
                        FilterChip(
                            selected = categoryUid == cat.uid,
                            onClick = { categoryUid = cat.uid },
                            label = { Text(cat.title) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        s(S.AddAutomatically),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = addAuto, onCheckedChange = { addAuto = it })
                }
            }
        },
        confirmButton = {
            val cents = amountText.replace(",", ".").toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
            Button(
                onClick = {
                    onSave(
                        RecurringPayment(
                            uid = item?.uid ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            comment = item?.comment ?: "",
                            period = period,
                            type = type,
                            startDate = item?.startDate ?: LocalDate.now(),
                            time = time,
                            enabled = item?.enabled ?: true,
                            amountCents = cents,
                            addAutomatically = addAuto,
                            accountUid = accountUid,
                            categoryUid = categoryUid,
                            lastExecutedDate = item?.lastExecutedDate
                        )
                    )
                },
                enabled = title.isNotBlank() && cents > 0L
            ) { Text(s(S.Save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )
}

@Composable
private fun ReminderEditorDialog(
    item: ReminderItem?,
    onDismiss: () -> Unit,
    onSave: (ReminderItem) -> Unit,
    onDelete: (() -> Unit)?
) {
    val defaultReminderTitle = s(S.ReminderDefaultTitle)
    val defaultReminderMessage = s(S.ReminderDefaultMessage)
    var title by remember { mutableStateOf(item?.title ?: defaultReminderTitle) }
    var message by remember { mutableStateOf(item?.message ?: defaultReminderMessage) }
    var time by remember { mutableStateOf(item?.time ?: "20:00") }
    var period by remember { mutableStateOf(item?.period ?: RecurringPeriod.DAY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item == null) s(S.NewReminder) else s(S.EditReminder),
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s(S.Name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(s(S.Message)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text(s(S.TimeField)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurringPeriod.entries) { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.localizedLabel()) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ReminderItem(
                            uid = item?.uid ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            message = message.trim(),
                            period = period,
                            startDate = item?.startDate ?: LocalDate.now(),
                            time = time.trim().ifBlank { "20:00" },
                            enabled = item?.enabled ?: true
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text(s(S.Save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )
}
