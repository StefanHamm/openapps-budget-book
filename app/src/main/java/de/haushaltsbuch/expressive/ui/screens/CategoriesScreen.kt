package de.haushaltsbuch.expressive.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.haushaltsbuch.expressive.data.Category
import de.haushaltsbuch.expressive.data.TransactionType
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.AutoIconPicker
import de.haushaltsbuch.expressive.ui.components.CategoryIcons
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.IconContext
import de.haushaltsbuch.expressive.ui.components.IconRecommender
import de.haushaltsbuch.expressive.ui.components.Formatters
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText
import kotlin.math.roundToLong
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoriesScreen(viewModel: MainViewModel) {
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val recurringPayments by viewModel.recurringPayments.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var showDeleteUnusedDialog by remember { mutableStateOf(false) }
    var showMigrationSheet by remember { mutableStateOf(false) }
    var migrationSourceUid by remember { mutableStateOf<String?>(null) }
    var migrationDeleteSource by remember { mutableStateOf(false) }

    val txCountByCategory = remember(transactions) {
        transactions.mapNotNull { it.categoryUid }.groupingBy { it }.eachCount()
    }
    val recurringCountByCategory = remember(recurringPayments) {
        recurringPayments.mapNotNull { it.categoryUid }.groupingBy { it }.eachCount()
    }

    val filtered = remember(categories, selectedType) {
        categories.filter { it.type == selectedType && !it.isArchived }
    }
    val unusedCategories = remember(filtered, txCountByCategory, recurringCountByCategory) {
        filtered.filter {
            (txCountByCategory[it.uid] ?: 0) + (recurringCountByCategory[it.uid] ?: 0) == 0
        }
    }
    val usedCount = filtered.size - unusedCategories.size
    val canMigrateCurrentType = usedCount > 0 && filtered.size >= 2

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s(S.CategoriesTitle), fontWeight = FontWeight.Bold) },
                actions = {
                    Button(
                        onClick = { showCreate = true },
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
                            text = s(S.AddCategory),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                ToggleButton(
                    checked = selectedType == TransactionType.EXPENSE,
                    onCheckedChange = { if (it) selectedType = TransactionType.EXPENSE },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(s(S.Expenses), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
                ToggleButton(
                    checked = selectedType == TransactionType.INCOME,
                    onCheckedChange = { if (it) selectedType = TransactionType.INCOME },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(s(S.Income), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = s(S.UsedCount, usedCount),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RemoveCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = s(S.UnusedCount, unusedCategories.size),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (canMigrateCurrentType || unusedCategories.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canMigrateCurrentType) {
                        Surface(
                            onClick = {
                                migrationSourceUid = null
                                migrationDeleteSource = false
                                showMigrationSheet = true
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = s(S.MigrateBookings),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = s(S.MigrateBookings),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    if (unusedCategories.isNotEmpty()) {
                        Surface(
                            onClick = { showDeleteUnusedDialog = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = s(S.Cleanup),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = s(S.Cleanup),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(filtered, key = { _, cat -> cat.uid }) { index, cat ->
                    val isUsed = (txCountByCategory[cat.uid] ?: 0) + (recurringCountByCategory[cat.uid] ?: 0) > 0
                    Card(
                        onClick = { editingCategory = cat },
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUsed) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = if (isUsed) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                        ) {
                            Icon(
                                imageVector = if (isUsed) Icons.Rounded.CheckCircle else Icons.Rounded.RemoveCircleOutline,
                                contentDescription = if (isUsed) s(S.Used) else s(S.Unused),
                                tint = if (isUsed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 7.dp, end = 7.dp)
                                    .size(15.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                ExpressiveCategoryBadge(
                                    iconKey = cat.icon,
                                    colorArgb = cat.colorArgb,
                                    size = 48.dp,
                                    iconSize = 24.dp,
                                    useExpressivePolygon = true,
                                    shapeSeed = index
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                        letterSpacing = 0.sp,
                                        hyphens = Hyphens.Auto
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (cat.limitAmountCents > 0L) {
                                    Spacer(Modifier.height(3.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        PrivacyMoneyText(
                                            cents = cat.limitAmountCents,
                                            currencyCode = settings.currencyCode,
                                            hideBalances = settings.hideAllAmounts,
                                            compactMask = true,
                                            scrambleSeed = cat.uid.hashCode(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            maxLines = 1,
                                            softWrap = false,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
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

    if (showDeleteUnusedDialog && unusedCategories.isNotEmpty()) {
        val typeLabel = if (selectedType == TransactionType.EXPENSE) s(S.Expenses) else s(S.Income)
        AlertDialog(
            onDismissRequest = { showDeleteUnusedDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(s(S.DeleteUnusedTitle)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = s(S.DeleteUnusedBody, unusedCategories.size, typeLabel),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    unusedCategories.forEach { cat ->
                        Text(
                            text = "• ${cat.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUnusedCategories(selectedType)
                        showDeleteUnusedDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(s(S.DeleteAll))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteUnusedDialog = false }) {
                    Text(s(S.Cancel))
                }
            }
        )
    }

    if (showCreate || editingCategory != null) {
        val currentEditing = editingCategory
        val txCount = currentEditing?.let { txCountByCategory[it.uid] ?: 0 } ?: 0
        val recCount = currentEditing?.let { recurringCountByCategory[it.uid] ?: 0 } ?: 0
        val hasMigrationTarget = currentEditing != null &&
            (txCount + recCount > 0) &&
            categories.any { !it.isArchived && it.type == currentEditing.type && it.uid != currentEditing.uid }
        CategoryEditorDialog(
            category = currentEditing,
            defaultType = selectedType,
            existingCategories = categories,
            txCount = txCount,
            recurringCount = recCount,
            onDismiss = {
                showCreate = false
                editingCategory = null
            },
            onSave = { title, type, icon, color, limit ->
                val accepted = viewModel.saveCategory(
                    existingUid = currentEditing?.uid,
                    title = title,
                    type = type,
                    icon = icon,
                    colorArgb = color,
                    limitAmountCents = limit
                )
                if (accepted) {
                    showCreate = false
                    editingCategory = null
                }
            },
            onDelete = currentEditing?.let { cat ->
                {
                    viewModel.deleteCategory(cat.uid)
                    editingCategory = null
                }
            },
            onMigrate = if (hasMigrationTarget && currentEditing != null) {
                { deleteAfter ->
                    migrationSourceUid = currentEditing.uid
                    migrationDeleteSource = deleteAfter
                    editingCategory = null
                    showMigrationSheet = true
                }
            } else null
        )
    }

    if (showMigrationSheet) {
        CategoryMigrationSheet(
            initialType = selectedType,
            initialSourceCategoryUid = migrationSourceUid,
            initialDeleteSource = migrationDeleteSource,
            categories = categories,
            transactions = transactions,
            recurringPayments = recurringPayments,
            accounts = accounts,
            currencyCode = settings.currencyCode,
            hideAllAmounts = settings.hideAllAmounts,
            onDismiss = {
                showMigrationSheet = false
                migrationSourceUid = null
                migrationDeleteSource = false
            },
            onConfirm = { sourceUid, targetUid, txUids, includeRecurring, deleteSource ->
                viewModel.migrateCategory(
                    sourceCategoryUid = sourceUid,
                    targetCategoryUid = targetUid,
                    transactionUids = txUids,
                    includeRecurringPayments = includeRecurring,
                    deleteSourceCategory = deleteSource
                )
                showMigrationSheet = false
                migrationSourceUid = null
                migrationDeleteSource = false
            }
        )
    }
}

private fun formatUsageSummary(txCount: Int, recurringCount: Int): String {
    val parts = buildList {
        if (txCount > 0) add(L10n.qty(txCount, S.BookingCountOne, S.BookingCountOther))
        if (recurringCount > 0) add(L10n.qty(recurringCount, S.RecurringCountOne, S.RecurringCountOther))
    }
    return parts.joinToString(", ")
}

@Composable
private fun CategoryEditorDialog(
    category: Category?,
    defaultType: TransactionType,
    existingCategories: List<Category>,
    txCount: Int,
    recurringCount: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, type: TransactionType, icon: String, colorArgb: Long, limitCents: Long) -> Unit,
    onDelete: (() -> Unit)?,
    onMigrate: ((deleteAfter: Boolean) -> Unit)? = null
) {
    val effectiveType = category?.type ?: defaultType
    val iconContext = if (effectiveType == TransactionType.INCOME) {
        IconContext.INCOME_CATEGORY
    } else {
        IconContext.EXPENSE_CATEGORY
    }

    var title by remember(category?.uid) { mutableStateOf(category?.title ?: "") }
    var autoSelectIcon by remember(category?.uid) { mutableStateOf(category == null) }
    var autoSelectColor by remember(category?.uid) { mutableStateOf(category == null) }
    var icon by remember(category?.uid) {
        mutableStateOf(category?.icon ?: IconRecommender.defaultIconKey(iconContext))
    }
    var colorArgb by remember(category?.uid) {
        mutableStateOf(
            category?.colorArgb ?: if (effectiveType == TransactionType.INCOME) 0xFF2F72CFL else 0xFF68B145L
        )
    }
    var limitText by remember(category?.uid) {
        mutableStateOf(
            if (category != null && category.limitAmountCents > 0L)
                Formatters.formatEditableAmount(category.limitAmountCents, 0)
            else ""
        )
    }
    var showConfirmUsedDelete by remember { mutableStateOf(false) }

    val recommendation = remember(title, iconContext) {
        IconRecommender.recommend(title, iconContext)
    }

    LaunchedEffect(recommendation.bestMatch?.key, autoSelectIcon, autoSelectColor, iconContext) {
        val best = recommendation.bestMatch
        if (autoSelectIcon) {
            icon = best?.key ?: IconRecommender.defaultIconKey(iconContext)
        }
        if (autoSelectColor && best != null) {
            colorArgb = best.defaultColorArgb
        }
    }

    val isUsed = txCount + recurringCount > 0
    val usageSummary = remember(txCount, recurringCount) { formatUsageSummary(txCount, recurringCount) }
    val trimmedTitle = title.trim()
    val isDuplicate = remember(trimmedTitle, effectiveType, category?.uid, existingCategories) {
        trimmedTitle.isNotEmpty() && existingCategories.any {
            !it.isArchived &&
                it.type == effectiveType &&
                it.uid != category?.uid &&
                it.title.trim().equals(trimmedTitle, ignoreCase = true)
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
                    text = if (category == null) s(S.NewCategory) else s(S.EditCategory),
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(
                        onClick = {
                            if (isUsed) {
                                showConfirmUsedDelete = true
                            } else {
                                onDelete()
                            }
                        },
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
                if (category != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isUsed) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isUsed) Icons.Rounded.CheckCircle else Icons.Rounded.RemoveCircleOutline,
                                    contentDescription = null,
                                    tint = if (isUsed) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isUsed) {
                                        s(S.InUseSummary, usageSummary)
                                    } else {
                                        s(S.UnusedSafe)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isUsed) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (isUsed && onMigrate != null) {
                                FilledTonalButton(
                                    onClick = { onMigrate(false) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = s(S.MigrateBookings),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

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
                        label = { Text(s(S.Name)) },
                        singleLine = true,
                        isError = isDuplicate,
                        supportingText = if (isDuplicate) {
                            { Text(s(S.CategoryExists)) }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text(s(S.MonthlyBudgetOptional)) },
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limitCents = limitText.replace(",", ".").toDoubleOrNull()
                        ?.let { (it * 100.0).roundToLong() } ?: 0L
                    onSave(trimmedTitle, category?.type ?: defaultType, icon, colorArgb, limitCents)
                },
                enabled = trimmedTitle.isNotEmpty() && !isDuplicate
            ) { Text(s(S.Save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )

    if (showConfirmUsedDelete && category != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showConfirmUsedDelete = false },
            title = { Text(s(S.CategoryInUseTitle)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        s(S.CategoryInUseBody, category.title, usageSummary)
                    )
                    if (onMigrate != null) {
                        FilledTonalButton(
                            onClick = {
                                showConfirmUsedDelete = false
                                onMigrate(true)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(s(S.MigrateAndDeleteInstead))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmUsedDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(s(S.DeleteAnyway))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmUsedDelete = false }) {
                    Text(s(S.Cancel))
                }
            }
        )
    }
}
