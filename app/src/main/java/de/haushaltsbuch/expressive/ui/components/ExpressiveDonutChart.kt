package de.haushaltsbuch.expressive.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.CategoryBreakdown
import kotlin.math.atan2
import kotlin.math.hypot
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

@Composable
fun ExpressiveDonutChart(
    breakdowns: List<CategoryBreakdown>,
    totalCents: Long,
    currencyCode: String,
    hideBalances: Boolean,
    selectedCategoryUid: String?,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier,
    chartSize: Dp = 236.dp
) {
    val emptyRingColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val dashedRingColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val gapColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val animationProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "donutSweep"
    )

    val selectedBreakdown = breakdowns.firstOrNull { it.category.uid == selectedCategoryUid }

    Box(
        modifier = modifier.size(chartSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(chartSize)
                .pointerInput(breakdowns, selectedCategoryUid) {
                    detectTapGestures { tapOffset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = tapOffset.x - center.x
                        val dy = tapOffset.y - center.y
                        val radius = hypot(dx, dy)
                        val outerR = minOf(size.width, size.height) / 2f
                        val innerR = outerR * 0.52f
                        if (radius < innerR || radius > outerR) {
                            onSelectCategory(null)
                            return@detectTapGestures
                        }
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                        if (angle < 0f) angle += 360f

                        var cumulative = 0f
                        for (item in breakdowns) {
                            val sweep = item.percentage * 360f
                            if (angle in cumulative..(cumulative + sweep)) {
                                val nextUid = if (selectedCategoryUid == item.category.uid) null else item.category.uid
                                onSelectCategory(nextUid)
                                return@detectTapGestures
                            }
                            cumulative += sweep
                        }
                    }
                }
        ) {
            val strokeWidth = size.minDimension * 0.165f
            val inset = strokeWidth / 2f + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            if (breakdowns.isEmpty() || totalCents <= 0L) {
                drawArc(
                    color = emptyRingColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
            } else {
                val gapDegrees = if (breakdowns.size > 1) 2.2f else 0f
                var startAngle = -90f
                breakdowns.forEach { item ->
                    val rawSweep = (item.percentage * 360f) * animationProgress
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.2f)
                    val isSelected = selectedCategoryUid == item.category.uid
                    val extraStroke = if (isSelected) 7.dp.toPx() else 0f
                    val sliceColor = Color(item.category.colorArgb).copy(
                        alpha = if (selectedCategoryUid == null || isSelected) 1f else 0.42f
                    )
                    drawArc(
                        color = sliceColor,
                        startAngle = startAngle + gapDegrees / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = strokeWidth + extraStroke,
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += rawSweep
                }
            }

            // Iconic subtle inner dashed ring (homage to Haushaltsbuch)
            val innerDashRadius = (size.minDimension / 2f) - inset - strokeWidth / 2f - 8.dp.toPx()
            if (innerDashRadius > 20f) {
                drawCircle(
                    color = dashedRingColor,
                    radius = innerDashRadius,
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                )
            }
            // Subtle separator outline around inner circle
            drawCircle(
                color = gapColor.copy(alpha = 0.25f),
                radius = (size.minDimension / 2f) - inset - strokeWidth / 2f - 1.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (selectedBreakdown != null) {
                Text(
                    text = selectedBreakdown.category.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(selectedBreakdown.category.colorArgb),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                PrivacyMoneyText(
                    cents = selectedBreakdown.totalCents,
                    currencyCode = currencyCode,
                    hideBalances = hideBalances,
                    compactMask = true,
                    scrambleSeed = selectedBreakdown.category.uid.hashCode(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(selectedBreakdown.percentage * 100).toInt()} %",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                PrivacyMoneyText(
                    cents = totalCents,
                    currencyCode = currencyCode,
                    hideBalances = hideBalances,
                    compactMask = true,
                    scrambleSeed = 777,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (breakdowns.isNotEmpty()) {
                    val txCount = breakdowns.sumOf { it.transactionCount }
                    Text(
                        text = qty(txCount, S.BookingCountOne, S.BookingCountOther),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
