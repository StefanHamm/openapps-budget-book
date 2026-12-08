package de.haushaltsbuch.expressive.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.Account
import de.haushaltsbuch.expressive.data.RecurringPeriod
import de.haushaltsbuch.expressive.data.RecurringTransfer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

@Composable
fun AutoBudgetCard(
    item: RecurringTransfer,
    fromAccount: Account?,
    toAccount: Account?,
    currencyCode: String,
    hideBalances: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onExecuteNow: () -> Unit,
    modifier: Modifier = Modifier,
    hideAccountBalance: Boolean = hideBalances
) {
    val nextDate = item.nextOccurrenceDate()
    val dateStr = nextDate.format(java.time.format.DateTimeFormatter.ofPattern(if (java.util.Locale.getDefault().language == "en") "MMM d, yyyy" else if (java.util.Locale.getDefault().language == "fr") "d MMM yyyy" else "d. MMM yyyy", java.util.Locale.getDefault()))

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                    PrivacyMoneyText(
                        cents = item.amountCents,
                        currencyCode = currencyCode,
                        hideBalances = hideBalances,
                        compactMask = true,
                        scrambleSeed = item.uid.hashCode(),
                        suffix = " · ${item.period.localizedLabel()}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = item.enabled,
                    onCheckedChange = onToggle
                )
            }

            // Expressive Pot-to-Pot Flow Strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ExpressiveCategoryBadge(
                            iconKey = fromAccount?.icon ?: "cash",
                            colorArgb = fromAccount?.colorArgb ?: 0xFF9EBC8EL,
                            size = 30.dp,
                            iconSize = 16.dp
                        )
                        Text(
                            text = fromAccount?.title ?: s(S.SourceFallback),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = s(S.ToAccount),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .size(16.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = toAccount?.title ?: s(S.TargetFallback),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        ExpressiveCategoryBadge(
                            iconKey = toAccount?.icon ?: "euro",
                            colorArgb = toAccount?.colorArgb ?: 0xFFF63B35L,
                            size = 30.dp,
                            iconSize = 16.dp
                        )
                    }
                }
            }

            // Optional Goal Progress Bar on Destination Pot
            if (item.targetGoalCents > 0L && toAccount != null) {
                val progress = (toAccount.balanceCents.toFloat() / item.targetGoalCents.toFloat())
                    .coerceIn(0f, 1f)
                val pct = (progress * 100).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s(S.SavingsGoalOf, toAccount.title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val sessionSeed = if (hideAccountBalance || hideBalances) LocalPrivacyScrambleSeed.current else 0L
                        val balStr = Formatters.formatMoney(
                            cents = toAccount.balanceCents,
                            currencyCode = currencyCode,
                            hideBalances = hideAccountBalance,
                            scrambleTick = sessionSeed,
                            scrambleSeed = toAccount.uid.hashCode(),
                            compactMask = true
                        )
                        val goalStr = Formatters.formatMoney(
                            cents = item.targetGoalCents,
                            currencyCode = currencyCode,
                            hideBalances = hideBalances,
                            scrambleTick = sessionSeed,
                            scrambleSeed = item.uid.hashCode() xor 0x33,
                            compactMask = true
                        )
                        Text(
                            text = "$balStr / $goalStr ($pct %)",
                            style = if (hideAccountBalance || hideBalances) {
                                MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = Color(toAccount.colorArgb),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }

            // Footer: Next Date + Execute Now
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = s(S.NextDue, dateStr),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onExecuteNow,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        s(S.TransferNow),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringTransferEditorDialog(
    existing: RecurringTransfer?,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (RecurringTransfer) -> Unit,
    onDelete: (() -> Unit)?
) {
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var fromUid by remember {
        mutableStateOf(existing?.fromAccountUid ?: activeAccounts.firstOrNull()?.uid.orEmpty())
    }
    var toUid by remember {
        mutableStateOf(
            existing?.toAccountUid
                ?: activeAccounts.firstOrNull { it.uid != fromUid }?.uid
                ?: activeAccounts.firstOrNull()?.uid.orEmpty()
        )
    }
    var amountText by remember {
        mutableStateOf(
            if (existing != null) Formatters.formatEditableAmount(existing.amountCents)
            else "250,00"
        )
    }
    var goalText by remember {
        mutableStateOf(
            if (existing != null && existing.targetGoalCents > 0L)
                Formatters.formatEditableAmount(existing.targetGoalCents, 0)
            else ""
        )
    }
    var period by remember { mutableStateOf(existing?.period ?: RecurringPeriod.MONTH) }
    var startDate by remember { mutableStateOf(existing?.startDate ?: LocalDate.now().plusMonths(1).withDayOfMonth(1)) }
    var addAuto by remember { mutableStateOf(existing?.addAutomatically ?: true) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Helpful default title when creating
    val toAccountName = activeAccounts.firstOrNull { it.uid == toUid }?.title
    val effectiveTitle = title.ifBlank { toAccountName?.let { s(S.AutoBudgetDefaultName, it) } ?: s(S.AutoBudget) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) s(S.NewAutoBudget) else s(S.EditAutoBudget),
                    fontWeight = FontWeight.Bold,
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
                Text(
                    s(S.AutoBudgetExplainer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s(S.RecurringTransferName)) },
                    placeholder = { Text(effectiveTitle) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(s(S.FromPot), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeAccounts) { acc ->
                        FilterChip(
                            selected = fromUid == acc.uid,
                            onClick = { fromUid = acc.uid },
                            label = { Text(acc.title) },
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

                Text(s(S.ToPot), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeAccounts) { acc ->
                        FilterChip(
                            selected = toUid == acc.uid,
                            onClick = { toUid = acc.uid },
                            label = { Text(acc.title) },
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

                if (fromUid == toUid) {
                    Text(
                        s(S.SamePotError),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(s(S.AmountPerTransfer)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(s(S.Interval), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurringPeriod.entries) { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.localizedLabel()) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s(S.StartDateDue), style = MaterialTheme.typography.labelLarge)
                        Text(
                            startDate.format(java.time.format.DateTimeFormatter.ofPattern(if (java.util.Locale.getDefault().language == "en") "MMMM d, yyyy" else if (java.util.Locale.getDefault().language == "fr") "d MMMM yyyy" else "d. MMMM yyyy", java.util.Locale.getDefault())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s(S.Change), maxLines = 1, softWrap = false)
                    }
                }

                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    label = { Text(s(S.SavingsGoalOptional)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s(S.TransferAutomatically), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            s(S.TransferAutomaticallyBody),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = addAuto, onCheckedChange = { addAuto = it })
                }
            }
        },
        confirmButton = {
            val amountCents = amountText.replace(".", "").replace(",", ".").toDoubleOrNull()
                ?.let { (it * 100.0).roundToLong() } ?: 0L
            val goalCents = goalText.replace(".", "").replace(",", ".").toDoubleOrNull()
                ?.let { (it * 100.0).roundToLong() } ?: 0L
            Button(
                onClick = {
                    onSave(
                        RecurringTransfer(
                            uid = existing?.uid ?: UUID.randomUUID().toString(),
                            title = effectiveTitle.trim(),
                            fromAccountUid = fromUid,
                            toAccountUid = toUid,
                            amountCents = amountCents,
                            period = period,
                            startDate = startDate,
                            lastExecutedDate = existing?.lastExecutedDate,
                            enabled = existing?.enabled ?: true,
                            addAutomatically = addAuto,
                            targetGoalCents = goalCents.coerceAtLeast(0L),
                            comment = existing?.comment ?: ""
                        )
                    )
                },
                enabled = fromUid.isNotBlank() && toUid.isNotBlank() && fromUid != toUid && amountCents > 0L
            ) { Text(s(S.Save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s(S.Cancel)) }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            startDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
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
