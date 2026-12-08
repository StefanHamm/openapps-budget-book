package de.haushaltsbuch.expressive.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.haushaltsbuch.expressive.data.BalanceTrendPoint
import de.haushaltsbuch.expressive.data.PeriodChartEntry
import de.haushaltsbuch.expressive.data.WeekdaySpendingStat
import kotlin.math.abs
import kotlin.math.roundToInt
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

enum class ChartMode {
    GENERAL, EXPENSE, INCOME
}

private val IncomeBarColor = Color(0xFF5FA585)
private val ExpenseBarColor = Color(0xFFF5BC2C)
private val ProfitBarColor = Color(0xFF6AB2F8)
private val LossBarColor = Color(0xFFFF8661)

@Composable
fun ExpressiveBarChart(
    entries: List<PeriodChartEntry>,
    mode: ChartMode,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    averageLineCents: Long? = null,
    averageLineColor: Color? = null,
    accentColorOverride: Color? = null,
    currencyCode: String = "EUR",
    hideBalances: Boolean = false
) {
    val maxVal = remember(entries, mode, averageLineCents) {
        val barMax = entries.maxOfOrNull { e ->
            when (mode) {
                ChartMode.GENERAL -> maxOf(e.incomeCents, e.expenseCents, abs(e.netCents))
                ChartMode.EXPENSE -> e.expenseCents
                ChartMode.INCOME -> e.incomeCents
            }
        } ?: 0L
        maxOf(barMax, averageLineCents ?: 0L).coerceAtLeast(100L)
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(entries.size) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val barRegionHeight = 132.dp
    val dashColor = averageLineColor ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val avgFraction = if (averageLineCents != null && averageLineCents > 0L) {
        (averageLineCents.toFloat() / maxVal.toFloat()).coerceIn(0.03f, 0.96f)
    } else null

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        ) {
            // Dashed average reference line pinned across the chart area
            if (avgFraction != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(barRegionHeight)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val y = size.height * (1f - avgFraction)
                        drawLine(
                            color = dashColor.copy(alpha = 0.65f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }
                    val labelOffsetDp = (132f * (1f - avgFraction) - 10f).coerceIn(0f, 112f).dp
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = labelOffsetDp, end = 2.dp)
                    ) {
                        Text(
                            text = if (hideBalances) "Ø"
                            else s(S.AverageLine, Formatters.formatCompactMoney(averageLineCents ?: 0L, currencyCode)),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                entries.forEachIndexed { idx, entry ->
                    val isSelected = idx == selectedIndex
                    val incFraction by animateFloatAsState(
                        targetValue = (entry.incomeCents.toFloat() / maxVal).coerceIn(0f, 1f),
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "incBar$idx"
                    )
                    val expFraction by animateFloatAsState(
                        targetValue = (entry.expenseCents.toFloat() / maxVal).coerceIn(0f, 1f),
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "expBar$idx"
                    )
                    val netFraction by animateFloatAsState(
                        targetValue = (abs(entry.netCents).toFloat() / maxVal).coerceIn(0f, 1f),
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "netBar$idx"
                    )

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else Color.Transparent
                            )
                            .clickable { onSelectIndex(idx) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Row(
                            modifier = Modifier.height(barRegionHeight),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            when (mode) {
                                ChartMode.GENERAL -> {
                                    BarStick(incFraction, IncomeBarColor, isSelected)
                                    BarStick(expFraction, ExpenseBarColor, isSelected)
                                    BarStick(
                                        netFraction,
                                        if (entry.netCents >= 0) ProfitBarColor else LossBarColor,
                                        isSelected
                                    )
                                }
                                ChartMode.EXPENSE -> {
                                    BarStick(
                                        expFraction,
                                        accentColorOverride ?: ExpenseBarColor,
                                        isSelected,
                                        wide = true
                                    )
                                }
                                ChartMode.INCOME -> {
                                    BarStick(
                                        incFraction,
                                        accentColorOverride ?: IncomeBarColor,
                                        isSelected,
                                        wide = true
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (entry.subLabel.isNotEmpty()) {
                            Text(
                                text = entry.subLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }

        if (mode == ChartMode.GENERAL) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendChip(s(S.LegendIncome), IncomeBarColor)
                LegendChip(s(S.LegendExpense), ExpenseBarColor)
                LegendChip(s(S.LegendProfit), ProfitBarColor)
                LegendChip(s(S.LegendLoss), LossBarColor)
            }
        }
    }
}

@Composable
private fun BarStick(
    fraction: Float,
    color: Color,
    highlighted: Boolean,
    wide: Boolean = false
) {
    val barWidth = if (wide) 28.dp else 14.dp
    val minVisible = if (fraction > 0f) 6.dp else 0.dp
    val heightDp = (128.dp * fraction).coerceAtLeast(minVisible)
    Box(
        modifier = Modifier
            .width(barWidth)
            .height(heightDp)
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
            .background(color.copy(alpha = if (highlighted) 1f else 0.82f))
    )
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ExpressiveBalanceLineChart(
    points: List<BalanceTrendPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return

    val lineColor = MaterialTheme.colorScheme.primary
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
    val dotHaloColor = MaterialTheme.colorScheme.primaryContainer
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val minBal = remember(points) { points.minOf { it.balanceCents } }
    val maxBal = remember(points) { points.maxOf { it.balanceCents } }
    val span = (maxBal - minBal).coerceAtLeast(100L)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset ->
                        val padX = 14.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val rel = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                        val idx = (rel * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        onSelectIndex(idx)
                    }
                }
        ) {
            val padX = 14.dp.toPx()
            val padTop = 14.dp.toPx()
            val padBottom = 14.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            fun pointOffset(index: Int): Offset {
                val x = padX + usableW * (index.toFloat() / (points.size - 1).toFloat())
                val norm = ((points[index].balanceCents - minBal).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val y = padTop + usableH * (1f - norm)
                return Offset(x, y)
            }

            // Optional zero baseline when balance crosses zero
            if (minBal < 0L && maxBal > 0L) {
                val zeroNorm = ((0L - minBal).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val zeroY = padTop + usableH * (1f - zeroNorm)
                drawLine(
                    color = zeroLineColor,
                    start = Offset(padX, zeroY),
                    end = Offset(size.width - padX, zeroY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            }

            val coords = points.indices.map { pointOffset(it) }
            val strokePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }
            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(coords.last().x, size.height - padBottom + 6.dp.toPx())
                lineTo(coords.first().x, size.height - padBottom + 6.dp.toPx())
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.28f),
                        lineColor.copy(alpha = 0.02f)
                    ),
                    startY = padTop,
                    endY = size.height
                )
            )
            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 2.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            coords.forEachIndexed { idx, pt ->
                if (idx == selectedIndex) {
                    drawCircle(color = dotHaloColor, radius = 8.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
                } else {
                    drawCircle(color = surfaceColor, radius = 3.2.dp.toPx(), center = pt)
                    drawCircle(color = lineColor.copy(alpha = 0.7f), radius = 2.2.dp.toPx(), center = pt)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val first = points.first()
            val mid = points[points.size / 2]
            val last = points.last()
            Text(
                text = first.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (points.size >= 3) {
                Text(
                    text = mid.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = last.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ExpressiveWeekdayChart(
    stats: List<WeekdaySpendingStat>,
    accentColor: Color,
    currencyCode: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    if (stats.isEmpty()) return
    val maxAvg = remember(stats) { stats.maxOfOrNull { it.avgPerDayCents }?.coerceAtLeast(100L) ?: 100L }
    var selectedDow by remember(stats) {
        mutableStateOf(stats.firstOrNull { it.isPeak }?.dayOfWeek)
    }
    val focused = stats.firstOrNull { it.dayOfWeek == selectedDow } ?: stats.firstOrNull { it.isPeak }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.forEach { stat ->
                val isSelected = stat.dayOfWeek == focused?.dayOfWeek
                val frac by animateFloatAsState(
                    targetValue = (stat.avgPerDayCents.toFloat() / maxAvg.toFloat()).coerceIn(0f, 1f),
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "wdBar${stat.shortLabel}"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .clickable { selectedDow = stat.dayOfWeek }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .height(54.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val barHeight = if (stat.avgPerDayCents > 0L) {
                            (50.dp * frac).coerceAtLeast(6.dp)
                        } else 3.dp
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(
                                    when {
                                        stat.avgPerDayCents == 0L -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        stat.isPeak -> accentColor
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> accentColor.copy(alpha = 0.48f)
                                    }
                                )
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stat.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected || stat.isPeak) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        if (focused != null && focused.avgPerDayCents > 0L) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${focused.shortLabel}: ${qty(focused.txCount, S.TxCountOne, S.TxCountOther)}${if (focused.isPeak) s(S.PeakDay) else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                PrivacyMoneyText(
                    cents = focused.avgPerDayCents,
                    currencyCode = currencyCode,
                    hideBalances = hideBalances,
                    compactMask = true,
                    scrambleSeed = focused.dayOfWeek.value * 71,
                    prefix = "Ø ",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
