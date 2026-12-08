package de.haushaltsbuch.expressive.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.*
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.ExpressiveDonutChart
import de.haushaltsbuch.expressive.ui.components.Formatters
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OverviewScreen(
    viewModel: MainViewModel,
    onOpenHistory: (categoryUid: String?) -> Unit,
    onOpenSettings: () -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onRequestImportMmBackup: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val selectedAccountUid by viewModel.selectedAccountUid.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val anchorDate by viewModel.anchorDate.collectAsState()
    val customStart by viewModel.customStartDate.collectAsState()
    val customEnd by viewModel.customEndDate.collectAsState()

    var accountMenuExpanded by remember { mutableStateOf(false) }
    var selectedSliceCategoryUid by remember { mutableStateOf<String?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    val (startDate, endDate) = remember(selectedPeriod, anchorDate, customStart, customEnd) {
        Formatters.dateRangeFor(selectedPeriod, anchorDate, customStart, customEnd)
    }

    val (periodTotalCents, breakdowns) = remember(
        transactions, categories, accounts, selectedAccountUid, selectedType, startDate, endDate
    ) {
        viewModel.computeBreakdowns(
            transactions, categories, accounts, selectedAccountUid, selectedType, startDate, endDate
        )
    }

    LaunchedEffect(selectedType, selectedPeriod, startDate, selectedAccountUid) {
        selectedSliceCategoryUid = null
    }

    val activeAccount = accounts.firstOrNull { it.uid == selectedAccountUid }
    val balanceCents = remember(accounts, selectedAccountUid) {
        viewModel.computeTotalBalanceCents(selectedAccountUid)
    }
    val statsTotalCents = remember(accounts) {
        viewModel.computeStatsTotalBalanceCents(accounts)
    }
    val canStepForward = selectedPeriod != PeriodFilter.CUSTOM && endDate.isBefore(LocalDate.now())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        // Compact Expressive Hero Header
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(38.dp)
                                .align(Alignment.CenterStart)
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Einstellungen",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Box(modifier = Modifier.align(Alignment.Center)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { accountMenuExpanded = true }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = activeAccount?.title ?: "Gesamt",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            DropdownMenu(
                                expanded = accountMenuExpanded,
                                onDismissRequest = { accountMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("Gesamt", fontWeight = FontWeight.Bold)
                                            PrivacyMoneyText(
                                                cents = viewModel.computeTotalBalanceCents(null),
                                                currencyCode = settings.currencyCode,
                                                hideBalances = settings.hideAccountBalances,
                                                compactMask = true,
                                                scrambleSeed = 11,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, null) },
                                    trailingIcon = {
                                        if (selectedAccountUid == null) {
                                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectAccount(null)
                                        accountMenuExpanded = false
                                    }
                                )
                                HorizontalDivider()
                                accounts.filter { !it.isArchived }.forEach { acc ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(acc.title, fontWeight = FontWeight.SemiBold)
                                                    if (acc.isPot) {
                                                        Spacer(Modifier.width(6.dp))
                                                        Icon(
                                                            Icons.Rounded.Savings,
                                                            contentDescription = "Topf",
                                                            modifier = Modifier.size(14.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    } else if (!acc.includeInStats) {
                                                        Spacer(Modifier.width(6.dp))
                                                        Icon(
                                                            Icons.Rounded.VisibilityOff,
                                                            contentDescription = "Ausgenommen",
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
                                                size = 32.dp,
                                                iconSize = 18.dp
                                            )
                                        },
                                        trailingIcon = {
                                            if (selectedAccountUid == acc.uid) {
                                                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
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

                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.togglePrivacyMode() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (settings.hideBalances)
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
                                            else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (settings.hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (settings.hideBalances) "Privatsphäre-Modus aus" else "Privatsphäre-Modus an",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onOpenHistory(null) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ReceiptLong,
                                    contentDescription = "Verlauf",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PrivacyMoneyText(
                            cents = balanceCents,
                            currencyCode = activeAccount?.currencyCode ?: settings.currencyCode,
                            hideBalances = settings.hideAccountBalances,
                            compactMask = false,
                            scrambleSeed = (selectedAccountUid ?: "main_balance").hashCode(),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.togglePrivacyMode() }
                                .padding(horizontal = 10.dp, vertical = 1.dp)
                        )
                        if (selectedAccountUid == null && statsTotalCents != balanceCents) {
                            Spacer(Modifier.height(2.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Savings,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    PrivacyMoneyText(
                                        cents = statsTotalCents,
                                        currencyCode = settings.currencyCode,
                                        hideBalances = settings.hideAccountBalances,
                                        compactMask = true,
                                        scrambleSeed = 203,
                                        prefix = "Inkl. Töpfe: ",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Expressive Connected ToggleButton Group: Ausgaben | Einkommen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        ToggleButton(
                            checked = selectedType == TransactionType.EXPENSE,
                            onCheckedChange = { if (it) viewModel.selectType(TransactionType.EXPENSE) },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.22f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                checkedContainerColor = MaterialTheme.colorScheme.surface,
                                checkedContentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Ausgaben", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }

                        ToggleButton(
                            checked = selectedType == TransactionType.INCOME,
                            onCheckedChange = { if (it) viewModel.selectType(TransactionType.INCOME) },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.22f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                checkedContainerColor = MaterialTheme.colorScheme.surface,
                                checkedContentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Einkommen", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Main Expressive Donut Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Period Filter Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PeriodFilter.entries.forEach { period ->
                            val isSelected = period == selectedPeriod
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (period == PeriodFilter.CUSTOM) {
                                            showDateRangePicker = true
                                        } else {
                                            viewModel.selectPeriod(period)
                                        }
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = period.labelDe,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Date Range Navigator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { viewModel.shiftPeriod(-1) },
                            enabled = selectedPeriod != PeriodFilter.CUSTOM,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Vorheriger Zeitraum"
                            )
                        }

                        AnimatedContent(
                            targetState = Formatters.formatPeriodLabel(selectedPeriod, startDate, endDate),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "periodTitle"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = TextDecoration.Underline,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (selectedPeriod == PeriodFilter.CUSTOM) {
                                            showDateRangePicker = true
                                        } else {
                                            viewModel.resetAnchorToToday()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.shiftPeriod(1) },
                            enabled = canStepForward,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Nächster Zeitraum",
                                tint = if (canStepForward) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Donut Chart + Expressive Floating Action Button
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveDonutChart(
                            breakdowns = breakdowns,
                            totalCents = periodTotalCents,
                            currencyCode = activeAccount?.currencyCode ?: settings.currencyCode,
                            hideBalances = settings.hideAllAmounts,
                            selectedCategoryUid = selectedSliceCategoryUid,
                            onSelectCategory = { selectedSliceCategoryUid = it },
                            chartSize = 216.dp
                        )

                        FloatingActionButton(
                            onClick = { onAddTransaction(selectedType) },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 4.dp, bottom = 2.dp)
                                .size(56.dp),
                            shape = RoundedCornerShape(20.dp),
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Neue Buchung",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        // First-time helpful import card if no transactions yet
        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Original-Daten übernehmen",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Importiere deine Haushaltsbuch-Datei (.mmbackup) aus Downloads mit allen Konten, Kategorien & Buchungen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onRequestImportMmBackup,
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(".mmbackup importieren")
                            }
                        }
                    }
                }
            }
        }

        // Empty period state
        if (breakdowns.isEmpty() && transactions.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (selectedType == TransactionType.EXPENSE)
                                "Keine Ausgaben in diesem Zeitraum"
                            else "Keine Einnahmen in diesem Zeitraum",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tippe auf +, um eine Buchung hinzuzufügen, oder wechsle den Zeitraum.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Category Breakdown Cards
        itemsIndexed(breakdowns, key = { _, item -> item.category.uid }) { index, item ->
            val isHighlighted = selectedSliceCategoryUid == item.category.uid
            val catColor = Color(item.category.colorArgb)
            val pctInt = (item.percentage * 100f).toInt().coerceAtLeast(1)

            Card(
                onClick = { onOpenHistory(item.category.uid) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isHighlighted)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveCategoryBadge(
                            iconKey = item.category.icon,
                            colorArgb = item.category.colorArgb,
                            size = 40.dp,
                            iconSize = 21.dp,
                            useExpressivePolygon = true,
                            shapeSeed = index
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.category.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${item.transactionCount} ${if (item.transactionCount == 1) "Buchung" else "Buchungen"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            shape = CircleShape,
                            color = catColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$pctInt %",
                                style = MaterialTheme.typography.labelMedium,
                                color = catColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        PrivacyMoneyText(
                            cents = item.totalCents,
                            currencyCode = activeAccount?.currencyCode ?: settings.currencyCode,
                            hideBalances = settings.hideAllAmounts,
                            compactMask = true,
                            scrambleSeed = item.category.uid.hashCode(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Budget progress bar when a limit is configured on this category
                    if (item.category.limitAmountCents > 0L) {
                        Spacer(Modifier.height(10.dp))
                        val progress = (item.totalCents.toFloat() / item.category.limitAmountCents.toFloat())
                            .coerceIn(0f, 1f)
                        val overBudget = item.totalCents > item.category.limitAmountCents
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (overBudget) MaterialTheme.colorScheme.error else catColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        Spacer(Modifier.height(4.dp))
                        PrivacyMoneyText(
                            cents = item.category.limitAmountCents,
                            currencyCode = settings.currencyCode,
                            hideBalances = settings.hideAllAmounts,
                            compactMask = true,
                            scrambleSeed = item.category.uid.hashCode() xor 0x55AA,
                            prefix = "Budget: ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showDateRangePicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStart.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            initialSelectedEndDateMillis = customEnd.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sMillis = state.selectedStartDateMillis
                        val eMillis = state.selectedEndDateMillis ?: sMillis
                        if (sMillis != null && eMillis != null) {
                            val s = Instant.ofEpochMilli(sMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            val e = Instant.ofEpochMilli(eMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            viewModel.setCustomDateRange(s, e)
                        }
                        showDateRangePicker = false
                    }
                ) { Text("Übernehmen") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Abbrechen") }
            }
        ) {
            DateRangePicker(state = state, modifier = Modifier.height(460.dp))
        }
    }
}
