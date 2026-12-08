package de.haushaltsbuch.expressive.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.haushaltsbuch.expressive.data.Account
import de.haushaltsbuch.expressive.data.Category
import de.haushaltsbuch.expressive.data.RecurringPayment
import de.haushaltsbuch.expressive.data.TransactionItem
import de.haushaltsbuch.expressive.data.TransactionType
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryMigrationSheet(
    initialType: TransactionType,
    initialSourceCategoryUid: String? = null,
    initialDeleteSource: Boolean = false,
    categories: List<Category>,
    transactions: List<TransactionItem>,
    recurringPayments: List<RecurringPayment>,
    accounts: List<Account>,
    currencyCode: String,
    hideAllAmounts: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        sourceCategoryUid: String,
        targetCategoryUid: String,
        transactionUids: Set<String>?,
        includeRecurringPayments: Boolean,
        deleteSourceCategory: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lockedSourceType = remember(initialSourceCategoryUid, categories) {
        initialSourceCategoryUid?.let { uid -> categories.firstOrNull { it.uid == uid }?.type }
    }

    var selectedType by remember(initialType, lockedSourceType) {
        mutableStateOf(lockedSourceType ?: initialType)
    }

    val txCountByCategory = remember(transactions) {
        transactions.mapNotNull { it.categoryUid }.groupingBy { it }.eachCount()
    }
    val recurringCountByCategory = remember(recurringPayments) {
        recurringPayments.mapNotNull { it.categoryUid }.groupingBy { it }.eachCount()
    }
    val accMap = remember(accounts) { accounts.associateBy { it.uid } }

    val sourceCandidates = remember(categories, selectedType, txCountByCategory, recurringCountByCategory, initialSourceCategoryUid) {
        categories
            .filter { cat ->
                cat.type == selectedType &&
                    ((txCountByCategory[cat.uid] ?: 0) + (recurringCountByCategory[cat.uid] ?: 0) > 0 ||
                        cat.uid == initialSourceCategoryUid)
            }
            .sortedWith(
                compareByDescending<Category> {
                    (txCountByCategory[it.uid] ?: 0) + (recurringCountByCategory[it.uid] ?: 0)
                }.thenBy { it.position }
            )
    }

    var sourceUid by remember(initialSourceCategoryUid, selectedType) {
        mutableStateOf(
            initialSourceCategoryUid?.takeIf { uid -> sourceCandidates.any { it.uid == uid } }
                ?: sourceCandidates.firstOrNull()?.uid
        )
    }

    // Keep sourceUid valid when switching types or if underlying list changes
    LaunchedEffect(sourceCandidates) {
        if (sourceUid == null || sourceCandidates.none { it.uid == sourceUid }) {
            sourceUid = sourceCandidates.firstOrNull()?.uid
        }
    }

    val sourceCategory = remember(sourceUid, sourceCandidates) {
        sourceCandidates.firstOrNull { it.uid == sourceUid }
    }

    val targetCandidates = remember(categories, selectedType, sourceUid) {
        categories
            .filter { !it.isArchived && it.type == selectedType && it.uid != sourceUid }
            .sortedWith(compareByDescending<Category> { it.useCount }.thenBy { it.position })
    }

    var targetUid by remember(selectedType) { mutableStateOf<String?>(null) }
    LaunchedEffect(sourceUid, targetCandidates) {
        if (targetUid != null && (targetUid == sourceUid || targetCandidates.none { it.uid == targetUid })) {
            targetUid = null
        }
    }
    val targetCategory = remember(targetUid, targetCandidates) {
        targetCandidates.firstOrNull { it.uid == targetUid }
    }

    val sourceTransactions = remember(transactions, sourceUid, selectedType) {
        if (sourceUid == null) emptyList()
        else transactions.filter { it.categoryUid == sourceUid && it.type == selectedType }
    }
    val sourceRecurringCount = remember(recurringPayments, sourceUid, selectedType) {
        if (sourceUid == null) 0
        else recurringPayments.count { it.categoryUid == sourceUid && it.type == selectedType }
    }

    var selectSpecificMode by remember(sourceUid) { mutableStateOf(false) }
    var selectedTxUids by remember(sourceUid, sourceTransactions) {
        mutableStateOf(sourceTransactions.map { it.uid }.toSet())
    }
    var txSearchQuery by remember(sourceUid) { mutableStateOf("") }
    var includeRecurring by remember(sourceUid, sourceRecurringCount) {
        mutableStateOf(sourceRecurringCount > 0)
    }
    var deleteSource by remember(sourceUid, initialDeleteSource) {
        mutableStateOf(initialDeleteSource && sourceUid == initialSourceCategoryUid)
    }

    val visibleSourceTransactions = remember(sourceTransactions, txSearchQuery, accMap) {
        if (txSearchQuery.isBlank()) {
            sourceTransactions
        } else {
            val q = txSearchQuery.trim()
            sourceTransactions.filter { tx ->
                tx.comment.contains(q, ignoreCase = true) ||
                    (accMap[tx.accountUid]?.title ?: "").contains(q, ignoreCase = true) ||
                    tx.date.toString().contains(q, ignoreCase = true)
            }
        }
    }

    val effectiveTxCount = if (!selectSpecificMode) sourceTransactions.size else selectedTxUids.size
    val effectiveRecurringCount = if (includeRecurring) sourceRecurringCount else 0
    val allTxIncluded = !selectSpecificMode || (sourceTransactions.isNotEmpty() && selectedTxUids.size == sourceTransactions.size)
    val allRecurringIncluded = sourceRecurringCount == 0 || includeRecurring
    val canDeleteSource = sourceCategory != null && allTxIncluded && allRecurringIncluded

    LaunchedEffect(canDeleteSource) {
        if (!canDeleteSource && deleteSource) {
            deleteSource = false
        }
    }

    val canConfirm = sourceCategory != null &&
        targetCategory != null &&
        sourceCategory.uid != targetCategory.uid &&
        (effectiveTxCount > 0 || effectiveRecurringCount > 0)

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMANY) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kategorie migrieren",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Bestehende Buchungen einer anderen Kategorie zuordnen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Schließen")
                }
            }

            // Type toggle when opened generically
            if (initialSourceCategoryUid == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ToggleButton(
                        checked = selectedType == TransactionType.EXPENSE,
                        onCheckedChange = { if (it) selectedType = TransactionType.EXPENSE },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Ausgaben", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    ToggleButton(
                        checked = selectedType == TransactionType.INCOME,
                        onCheckedChange = { if (it) selectedType = TransactionType.INCOME },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Einkommen", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (sourceCandidates.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Keine verwendeten Kategorien vorhanden",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Für ${if (selectedType == TransactionType.EXPENSE) "Ausgaben" else "Einkommen"} gibt es aktuell keine Kategorien mit bestehenden Buchungen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Visual Mapping Preview Card (From -> To)
                    item(key = "mapping_preview") {
                        MigrationMappingCard(
                            source = sourceCategory,
                            target = targetCategory,
                            txCount = effectiveTxCount,
                            recurringCount = effectiveRecurringCount
                        )
                    }

                    // Source category selector
                    item(key = "source_picker") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Von Kategorie",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(sourceCandidates, key = { _, c -> "src_${c.uid}" }) { idx, cat ->
                                    val count = (txCountByCategory[cat.uid] ?: 0) + (recurringCountByCategory[cat.uid] ?: 0)
                                    CategoryPickerChipCard(
                                        category = cat,
                                        selected = cat.uid == sourceUid,
                                        badgeText = count.toString(),
                                        shapeSeed = idx,
                                        onClick = { sourceUid = cat.uid }
                                    )
                                }
                            }
                        }
                    }

                    // Target category selector
                    item(key = "target_picker") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Nach Kategorie",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (targetCandidates.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Lege zuerst eine weitere Kategorie desselben Typs an, um Buchungen zu migrieren.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(targetCandidates, key = { _, c -> "tgt_${c.uid}" }) { idx, cat ->
                                        val count = (txCountByCategory[cat.uid] ?: 0)
                                        CategoryPickerChipCard(
                                            category = cat,
                                            selected = cat.uid == targetUid,
                                            badgeText = if (count > 0) count.toString() else null,
                                            shapeSeed = idx + 7,
                                            onClick = { targetUid = cat.uid }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Scope toggle (All vs Pick specific bookings)
                    if (sourceTransactions.isNotEmpty()) {
                        item(key = "scope_selector") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Buchungen",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                                ) {
                                    ToggleButton(
                                        checked = !selectSpecificMode,
                                        onCheckedChange = { if (it) selectSpecificMode = false },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp),
                                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Alle (${sourceTransactions.size})",
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    ToggleButton(
                                        checked = selectSpecificMode,
                                        onCheckedChange = {
                                            if (it) {
                                                selectSpecificMode = true
                                                if (selectedTxUids.isEmpty()) {
                                                    selectedTxUids = sourceTransactions.map { tx -> tx.uid }.toSet()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp),
                                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Auswählen (${selectedTxUids.size}/${sourceTransactions.size})",
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = selectSpecificMode) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = txSearchQuery,
                                                onValueChange = { txSearchQuery = it },
                                                placeholder = {
                                                    Text(
                                                        "Notiz, Konto, Datum...",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.Search,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                trailingIcon = {
                                                    if (txSearchQuery.isNotEmpty()) {
                                                        IconButton(onClick = { txSearchQuery = "" }) {
                                                            Icon(
                                                                Icons.Rounded.Close,
                                                                contentDescription = "Leeren",
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                singleLine = true,
                                                shape = CircleShape,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${visibleSourceTransactions.size} sichtbar · ${selectedTxUids.size} ausgewählt",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        selectedTxUids = selectedTxUids + visibleSourceTransactions.map { it.uid }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Alle", style = MaterialTheme.typography.labelMedium)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        val visibleIds = visibleSourceTransactions.map { it.uid }.toSet()
                                                        selectedTxUids = selectedTxUids - visibleIds
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Keine", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectSpecificMode) {
                            if (visibleSourceTransactions.isEmpty()) {
                                item(key = "no_matching_tx") {
                                    Text(
                                        text = "Keine Buchungen für „$txSearchQuery“ gefunden.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                    )
                                }
                            } else {
                                items(visibleSourceTransactions, key = { "mig_tx_${it.uid}" }) { tx ->
                                    val checked = tx.uid in selectedTxUids
                                    val accTitle = accMap[tx.accountUid]?.title ?: "Konto"
                                    val signed = if (tx.type == TransactionType.INCOME) tx.amountCents else -tx.amountCents
                                    Surface(
                                        onClick = {
                                            selectedTxUids = if (checked) selectedTxUids - tx.uid else selectedTxUids + tx.uid
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (checked) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = if (checked) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                        } else null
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
                                                    selectedTxUids = if (isChecked) selectedTxUids + tx.uid else selectedTxUids - tx.uid
                                                }
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tx.comment.ifBlank { accTitle },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(tx.date.format(dateFormatter))
                                                        if (tx.comment.isNotBlank()) {
                                                            append(" · ")
                                                            append(accTitle)
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            PrivacyMoneyText(
                                                cents = signed,
                                                currencyCode = tx.currencyCode.ifBlank { currencyCode },
                                                hideBalances = hideAllAmounts,
                                                showPlusSign = true,
                                                compactMask = true,
                                                scrambleSeed = tx.uid.hashCode(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = if (tx.type == TransactionType.INCOME) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Options Card (Recurring payments + Delete source category)
                    if (sourceCategory != null) {
                        item(key = "migration_options") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (sourceRecurringCount > 0) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { includeRecurring = !includeRecurring },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Regelmäßige Zahlungen umstellen ($sourceRecurringCount)",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "Auch bestehende Daueraufträge & Abos auf die Zielkategorie ändern",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Switch(
                                                checked = includeRecurring,
                                                onCheckedChange = { includeRecurring = it }
                                            )
                                        }
                                        HorizontalDivider()
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = canDeleteSource) {
                                                deleteSource = !deleteSource
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Quellkategorie danach löschen",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (canDeleteSource) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                }
                                            )
                                            Text(
                                                text = if (canDeleteSource) {
                                                    "„${sourceCategory.title}“ nach dem Umzug entfernen"
                                                } else {
                                                    "Nur möglich, wenn alle Buchungen & Abos migriert werden"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Switch(
                                            checked = deleteSource && canDeleteSource,
                                            onCheckedChange = { deleteSource = it },
                                            enabled = canDeleteSource
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned Confirm Button
                Button(
                    onClick = {
                        val src = sourceCategory ?: return@Button
                        val tgt = targetCategory ?: return@Button
                        onConfirm(
                            src.uid,
                            tgt.uid,
                            if (!selectSpecificMode) null else selectedTxUids,
                            includeRecurring && sourceRecurringCount > 0,
                            deleteSource && canDeleteSource
                        )
                    },
                    enabled = canConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = if (deleteSource && canDeleteSource) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (deleteSource && canDeleteSource) "Migrieren & löschen" else "Jetzt migrieren",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MigrationMappingCard(
    source: Category?,
    target: Category?,
    txCount: Int,
    recurringCount: Int
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Source pill
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (source != null) {
                        ExpressiveCategoryBadge(
                            iconKey = source.icon,
                            colorArgb = source.colorArgb,
                            size = 46.dp,
                            iconSize = 23.dp,
                            animateChanges = true
                        )
                        Text(
                            text = source.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        PlaceholderCategoryCircle()
                        Text(
                            text = "Quelle wählen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Target pill
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (target != null) {
                        ExpressiveCategoryBadge(
                            iconKey = target.icon,
                            colorArgb = target.colorArgb,
                            size = 46.dp,
                            iconSize = 23.dp,
                            animateChanges = true
                        )
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        PlaceholderCategoryCircle()
                        Text(
                            text = "Ziel wählen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (source != null) {
                val summary = buildList {
                    if (txCount > 0) add(if (txCount == 1) "1 Buchung" else "$txCount Buchungen")
                    if (recurringCount > 0) add(if (recurringCount == 1) "1 Abo" else "$recurringCount Abos")
                }.joinToString(" · ").ifEmpty { "Keine Einträge ausgewählt" }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderCategoryCircle() {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Category,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
internal fun CategoryPickerChipCard(
    category: Category,
    selected: Boolean,
    badgeText: String?,
    shapeSeed: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
        modifier = Modifier.width(92.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
        ) {
            if (badgeText != null) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ExpressiveCategoryBadge(
                    iconKey = category.icon,
                    colorArgb = category.colorArgb,
                    size = 40.dp,
                    iconSize = 20.dp,
                    useExpressivePolygon = true,
                    shapeSeed = shapeSeed
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        hyphens = Hyphens.Auto
                    ),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkCategoryAssignSheet(
    selectedCount: Int,
    transactionType: TransactionType,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSelectCategory: (targetCategoryUid: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableCategories = remember(categories, transactionType) {
        categories
            .filter { !it.isArchived && it.type == transactionType }
            .sortedWith(compareByDescending<Category> { it.useCount }.thenBy { it.position })
    }
    var selectedTargetUid by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zielkategorie wählen",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (selectedCount == 1) {
                            "1 ausgewählte Buchung verschieben"
                        } else {
                            "$selectedCount ausgewählte Buchungen verschieben"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Schließen")
                }
            }

            if (availableCategories.isEmpty()) {
                Text(
                    text = "Keine passenden Kategorien vorhanden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(availableCategories, key = { _, c -> "bulk_${c.uid}" }) { idx, cat ->
                        CategoryPickerChipCard(
                            category = cat,
                            selected = cat.uid == selectedTargetUid,
                            badgeText = null,
                            shapeSeed = idx,
                            onClick = { selectedTargetUid = cat.uid }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    selectedTargetUid?.let { onSelectCategory(it) }
                },
                enabled = selectedTargetUid != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Kategorie zuweisen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
