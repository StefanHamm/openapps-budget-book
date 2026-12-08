package de.haushaltsbuch.expressive.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.*
import de.haushaltsbuch.expressive.ui.components.CalculatorKeypad
import de.haushaltsbuch.expressive.ui.components.ExpressiveCategoryBadge
import de.haushaltsbuch.expressive.ui.components.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class BookingStep {
    AMOUNT,
    DETAILS
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TransactionEditorSheet(
    initialType: TransactionType,
    existing: TransactionItem?,
    accounts: List<Account>,
    categories: List<Category>,
    transactions: List<TransactionItem>,
    defaultAccountUid: String?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (
        existingUid: String?,
        type: TransactionType,
        amountCents: Long,
        date: LocalDate,
        accountUid: String,
        categoryUid: String?,
        comment: String
    ) -> Unit,
    onDelete: ((String) -> Unit)?
) {
    val isNewBooking = existing == null
    val openedTime = remember(existing?.uid) { LocalTime.now() }

    var step by remember(existing?.uid) {
        mutableStateOf(if (isNewBooking) BookingStep.AMOUNT else BookingStep.DETAILS)
    }
    var type by remember(existing?.uid) { mutableStateOf(existing?.type ?: initialType) }
    var expression by remember(existing?.uid) {
        mutableStateOf(
            if (existing != null) formatCentsForExpression(existing.amountCents) else ""
        )
    }
    var selectedAccountUid by remember(existing?.uid) {
        mutableStateOf(
            existing?.accountUid
                ?: defaultAccountUid
                ?: accounts.firstOrNull { !it.isArchived }?.uid
                ?: "main"
        )
    }
    var date by remember(existing?.uid) { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var comment by remember(existing?.uid) { mutableStateOf(existing?.comment ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val typeCategories = remember(categories, type) {
        categories
            .filter { it.type == type && !it.isArchived }
            .sortedWith(compareByDescending<Category> { it.useCount }.thenBy { it.position })
    }
    val stableSeedByUid = remember(typeCategories) {
        typeCategories.mapIndexed { idx, cat -> cat.uid to idx }.toMap()
    }

    val evaluatedCents = remember(expression) { Formatters.evaluateExpressionToCents(expression) ?: 0L }

    // Exclude the edited transaction itself from DB matching when editing
    val matchHistory = remember(transactions, existing?.uid) {
        if (existing == null) transactions else transactions.filter { it.uid != existing.uid }
    }

    val matchResult = remember(
        type,
        evaluatedCents,
        date,
        openedTime,
        selectedAccountUid,
        typeCategories,
        matchHistory,
        comment
    ) {
        TransactionCategoryMatcher.match(
            type = type,
            amountCents = evaluatedCents,
            date = date,
            timeOfDay = openedTime,
            accountUid = selectedAccountUid,
            categories = typeCategories,
            transactions = matchHistory,
            comment = comment
        )
    }

    val bestMatchedCategory = remember(matchResult.bestCategoryUid, typeCategories) {
        matchResult.bestCategoryUid?.let { uid -> typeCategories.firstOrNull { it.uid == uid } }
    }

    var categoryManuallySelected by remember(existing?.uid) { mutableStateOf(!isNewBooking) }
    var selectedCategoryUid by remember(existing?.uid) {
        mutableStateOf(existing?.categoryUid ?: typeCategories.firstOrNull()?.uid)
    }

    // Automatically prefill category from DB match until the user manually picks one
    LaunchedEffect(type, matchResult.bestCategoryUid, categoryManuallySelected, typeCategories) {
        val currentStillValid = selectedCategoryUid != null &&
            typeCategories.any { it.uid == selectedCategoryUid }
        if (!categoryManuallySelected) {
            selectedCategoryUid = matchResult.bestCategoryUid ?: typeCategories.firstOrNull()?.uid
        } else if (!currentStillValid) {
            categoryManuallySelected = false
            selectedCategoryUid = matchResult.bestCategoryUid ?: typeCategories.firstOrNull()?.uid
        }
    }

    val topSuggestedUids = remember(matchResult.rankedCategoryUids, isNewBooking) {
        if (isNewBooking) matchResult.rankedCategoryUids.take(3) else emptyList()
    }

    val orderedCategories = remember(typeCategories, topSuggestedUids) {
        if (topSuggestedUids.isEmpty()) {
            typeCategories
        } else {
            val byUid = typeCategories.associateBy { it.uid }
            val suggested = topSuggestedUids.mapNotNull { byUid[it] }
            val suggestedSet = suggested.map { it.uid }.toSet()
            suggested + typeCategories.filter { it.uid !in suggestedSet }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun normalizeExpressionIfNeeded() {
        if (expression.any { it in listOf('+', '-', '×', '÷') }) {
            val cents = Formatters.evaluateExpressionToCents(expression) ?: 0L
            expression = if (cents > 0L) formatCentsForExpression(cents) else ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(width = 36.dp, height = 4.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                ) {}
            }
        }
    ) {
        BackHandler(enabled = (isNewBooking && step == BookingStep.DETAILS) || (!isNewBooking && step == BookingStep.AMOUNT)) {
            step = if (step == BookingStep.DETAILS) BookingStep.AMOUNT else BookingStep.DETAILS
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (targetState == BookingStep.DETAILS) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "bookingStepTransition"
        ) { currentStep ->
            when (currentStep) {
                BookingStep.AMOUNT -> {
                    AmountStepContent(
                        isNewBooking = isNewBooking,
                        type = type,
                        expression = expression,
                        evaluatedCents = evaluatedCents,
                        currencyCode = currencyCode,
                        bestMatchedCategory = bestMatchedCategory,
                        matchReason = matchResult.reasonLabel,
                        onTypeChange = { nextType ->
                            if (type != nextType) {
                                type = nextType
                                if (isNewBooking) categoryManuallySelected = false
                            }
                        },
                        onExpressionChange = { expression = it },
                        onEvaluate = { normalizeExpressionIfNeeded() },
                        onBackToEditDetails = {
                            normalizeExpressionIfNeeded()
                            step = BookingStep.DETAILS
                        },
                        onContinue = {
                            normalizeExpressionIfNeeded()
                            step = BookingStep.DETAILS
                        }
                    )
                }

                BookingStep.DETAILS -> {
                    DetailsStepContent(
                        isNewBooking = isNewBooking,
                        type = type,
                        evaluatedCents = evaluatedCents,
                        currencyCode = currencyCode,
                        accounts = accounts,
                        selectedAccountUid = selectedAccountUid,
                        date = date,
                        comment = comment,
                        orderedCategories = orderedCategories,
                        stableSeedByUid = stableSeedByUid,
                        selectedCategoryUid = selectedCategoryUid,
                        bestMatchedCategory = bestMatchedCategory,
                        matchReason = matchResult.reasonLabel,
                        topSuggestedUids = topSuggestedUids.toSet(),
                        categoryManuallySelected = categoryManuallySelected,
                        onBackToAmount = { step = BookingStep.AMOUNT },
                        onTypeToggle = { nextType ->
                            if (type != nextType) {
                                type = nextType
                                categoryManuallySelected = false
                            }
                        },
                        onSelectAccount = { selectedAccountUid = it },
                        onOpenDatePicker = { showDatePicker = true },
                        onSelectCategory = { cat ->
                            selectedCategoryUid = cat.uid
                            categoryManuallySelected = true
                        },
                        onApplyAutoMatch = { matched ->
                            selectedCategoryUid = matched.uid
                            categoryManuallySelected = false
                        },
                        onCommentChange = { comment = it },
                        onSave = {
                            onSave(
                                existing?.uid,
                                type,
                                evaluatedCents,
                                date,
                                selectedAccountUid,
                                selectedCategoryUid,
                                comment
                            )
                        },
                        onDelete = if (existing != null && onDelete != null) {
                            { onDelete(existing.uid) }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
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
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AmountStepContent(
    isNewBooking: Boolean,
    type: TransactionType,
    expression: String,
    evaluatedCents: Long,
    currencyCode: String,
    bestMatchedCategory: Category?,
    matchReason: String?,
    onTypeChange: (TransactionType) -> Unit,
    onExpressionChange: (String) -> Unit,
    onEvaluate: () -> Unit,
    onBackToEditDetails: () -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isNewBooking) {
                    IconButton(
                        onClick = onBackToEditDetails,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
                Text(
                    text = if (isNewBooking) "Neue Buchung" else "Betrag ändern",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (isNewBooking) {
                StepBadge(text = "1 / 2")
            }
        }

        // Ausgaben / Einkommen Connected ToggleButton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            ToggleButton(
                checked = type == TransactionType.EXPENSE,
                onCheckedChange = { if (it) onTypeChange(TransactionType.EXPENSE) },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("Ausgaben", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            ToggleButton(
                checked = type == TransactionType.INCOME,
                onCheckedChange = { if (it) onTypeChange(TransactionType.INCOME) },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("Einkommen", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        // Amount Display Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.End
            ) {
                if (expression.any { it in listOf('+', '-', '×', '÷') }) {
                    Text(
                        text = expression,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                }
                Text(
                    text = if (expression.isEmpty()) "0\u00A0${Formatters.currencySymbol(currencyCode)}"
                    else Formatters.formatMoney(
                        evaluatedCents,
                        currencyCode,
                        dropZeroDecimals = !expression.contains(',')
                    ),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Fixed-height live suggestion preview so the keypad never jumps while typing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (isNewBooking && evaluatedCents > 0L && bestMatchedCategory != null) {
                Surface(
                    onClick = onContinue,
                    shape = CircleShape,
                    color = Color(bestMatchedCategory.colorArgb).copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveCategoryBadge(
                            iconKey = bestMatchedCategory.icon,
                            colorArgb = bestMatchedCategory.colorArgb,
                            size = 24.dp,
                            iconSize = 14.dp
                        )
                        Text(
                            text = buildString {
                                append("Vorschlag: ")
                                append(bestMatchedCategory.title)
                                if (!matchReason.isNullOrBlank()) {
                                    append(" · ")
                                    append(matchReason)
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isNewBooking) {
                            if (evaluatedCents == 0L) "Betrag eingeben – Kategorie wird passend vorausgewählt"
                            else "Weiter zur Kategorie-Auswahl"
                        } else {
                            "Neuen Betrag eingeben und übernehmen"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Built-in Expressive Calculator Keypad
        CalculatorKeypad(
            expression = expression,
            onExpressionChange = onExpressionChange,
            onEvaluate = onEvaluate
        )

        Spacer(Modifier.height(2.dp))

        // Primary Step 1 CTA
        Button(
            onClick = onContinue,
            enabled = evaluatedCents > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            if (isNewBooking) {
                Text(
                    text = "Kategorie wählen",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            } else {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Betrag übernehmen",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun DetailsStepContent(
    isNewBooking: Boolean,
    type: TransactionType,
    evaluatedCents: Long,
    currencyCode: String,
    accounts: List<Account>,
    selectedAccountUid: String,
    date: LocalDate,
    comment: String,
    orderedCategories: List<Category>,
    stableSeedByUid: Map<String, Int>,
    selectedCategoryUid: String?,
    bestMatchedCategory: Category?,
    matchReason: String?,
    topSuggestedUids: Set<String>,
    categoryManuallySelected: Boolean,
    onBackToAmount: () -> Unit,
    onTypeToggle: (TransactionType) -> Unit,
    onSelectAccount: (String) -> Unit,
    onOpenDatePicker: () -> Unit,
    onSelectCategory: (Category) -> Unit,
    onApplyAutoMatch: (Category) -> Unit,
    onCommentChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val scrollState = rememberScrollState()
    val blockSheetPullNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = if (available.y > 0f) Offset(0f, available.y) else Offset.Zero

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity = if (available.y > 0f) Velocity(0f, available.y) else Velocity.Zero
        }
    }

    val dateLabel = remember(date) {
        val today = LocalDate.now()
        when (date) {
            today -> "Heute"
            today.minusDays(1) -> "Gestern"
            else -> date.format(DateTimeFormatter.ofPattern("d. MMM", Locale.GERMANY))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Fixed Top bar (remains draggable to dismiss the sheet)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isNewBooking) {
                    IconButton(
                        onClick = onBackToAmount,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Betrag ändern"
                        )
                    }
                }
                Text(
                    text = if (isNewBooking) "Kategorie wählen" else "Buchung bearbeiten",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (isNewBooking) {
                StepBadge(text = "2 / 2")
            } else if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Löschen")
                }
            }
        }

        // Scrollable middle content — blocks downward nested scroll from hijacking the ModalBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .nestedScroll(blockSheetPullNestedScroll)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Amount, Type & Date Summary Card (tap card to edit amount)
            Surface(
                onClick = onBackToAmount,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    onTypeToggle(
                                        if (type == TransactionType.EXPENSE) TransactionType.INCOME
                                        else TransactionType.EXPENSE
                                    )
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (type == TransactionType.EXPENSE) {
                                            Icons.Rounded.ArrowUpward
                                        } else {
                                            Icons.Rounded.ArrowDownward
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (type == TransactionType.EXPENSE) "Ausgabe" else "Einnahme",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Surface(
                                onClick = onOpenDatePicker,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Text(
                            text = Formatters.formatMoney(
                                evaluatedCents,
                                currencyCode,
                                dropZeroDecimals = false
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Betrag",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Category header + smart DB match pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kategorie",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                when {
                    !categoryManuallySelected && bestMatchedCategory != null -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (!matchReason.isNullOrBlank()) "Auto · $matchReason" else "Auto",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    bestMatchedCategory != null && bestMatchedCategory.uid != selectedCategoryUid -> {
                        Surface(
                            onClick = { onApplyAutoMatch(bestMatchedCategory) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Vorschlag: ${bestMatchedCategory.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 4-Column Category Icon Grid (top DB matches surfaced first for new bookings)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                orderedCategories.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { cat ->
                            val selected = selectedCategoryUid == cat.uid
                            val isSuggested = cat.uid in topSuggestedUids
                            val catColor = Color(cat.colorArgb)
                            val shapeSeed = stableSeedByUid[cat.uid] ?: 0

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            selected -> catColor.copy(alpha = 0.22f)
                                            isSuggested -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        when {
                                            selected -> Modifier.border(
                                                2.dp,
                                                catColor,
                                                RoundedCornerShape(16.dp)
                                            )
                                            isSuggested -> Modifier.border(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                                RoundedCornerShape(16.dp)
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { onSelectCategory(cat) }
                                    .padding(vertical = 6.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    ExpressiveCategoryBadge(
                                        iconKey = cat.icon,
                                        colorArgb = cat.colorArgb,
                                        size = 40.dp,
                                        iconSize = 20.dp,
                                        useExpressivePolygon = true,
                                        shapeSeed = shapeSeed
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = 3.dp, y = 3.dp)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(catColor)
                                                .border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    } else if (isSuggested) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 3.dp, y = (-2).dp)
                                                .size(15.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }

                        repeat(4 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Full-width Account Chips (unclipped, generous spacing)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                itemsIndexed(accounts.filter { !it.isArchived }) { _, acc ->
                    FilterChip(
                        selected = selectedAccountUid == acc.uid,
                        onClick = { onSelectAccount(acc.uid) },
                        label = {
                            Text(
                                text = acc.title,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(acc.colorArgb))
                            )
                        }
                    )
                }
            }

            // Optional Comment
            OutlinedTextField(
                value = comment,
                onValueChange = onCommentChange,
                placeholder = {
                    Text(
                        "Notiz hinzufügen...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (scrollState.canScrollForward) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }

        // Pinned Primary Save Button
        Button(
            onClick = onSave,
            enabled = evaluatedCents > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isNewBooking) "Buchung speichern" else "Änderungen speichern",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun StepBadge(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun formatCentsForExpression(amountCents: Long): String {
    val whole = amountCents / 100
    val frac = amountCents % 100
    return if (frac == 0L) whole.toString() else "$whole,%02d".format(frac)
}
