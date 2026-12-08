package de.haushaltsbuch.expressive.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.iconText
import de.haushaltsbuch.expressive.i18n.localizedLabel
import de.haushaltsbuch.expressive.i18n.qty
import de.haushaltsbuch.expressive.i18n.s

@Composable
fun CalculatorKeypad(
    expression: String,
    onExpressionChange: (String) -> Unit,
    onEvaluate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf(",", "0", "⌫", "+")
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+")
                    val isBack = key == "⌫"
                    val containerColor = when {
                        isOp -> MaterialTheme.colorScheme.secondaryContainer
                        isBack -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val contentColor = when {
                        isOp -> MaterialTheme.colorScheme.onSecondaryContainer
                        isBack -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    FilledTonalButton(
                        onClick = {
                            when (key) {
                                "⌫" -> if (expression.isNotEmpty()) onExpressionChange(expression.dropLast(1))
                                "÷", "×", "-", "+" -> {
                                    if (expression.isNotEmpty()) {
                                        val last = expression.last()
                                        if (last in listOf('÷', '×', '-', '+')) {
                                            onExpressionChange(expression.dropLast(1) + key)
                                        } else {
                                            onExpressionChange(expression + key)
                                        }
                                    }
                                }
                                "," -> {
                                    val lastNum = expression.split('÷', '×', '-', '+').lastOrNull().orEmpty()
                                    if (!lastNum.contains(',')) {
                                        onExpressionChange(if (lastNum.isEmpty()) "${expression}0," else "$expression,")
                                    }
                                }
                                else -> {
                                    val lastNum = expression.split('÷', '×', '-', '+').lastOrNull().orEmpty()
                                    val decimals = lastNum.substringAfter(',', "")
                                    if (!lastNum.contains(',') || decimals.length < 2) {
                                        onExpressionChange(if (expression == "0") key else expression + key)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = containerColor,
                            contentColor = contentColor
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        if (isBack) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = s(S.Delete))
                        } else {
                            Text(
                                text = key,
                                fontSize = 20.sp,
                                fontWeight = if (isOp) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (expression.any { it in listOf('+', '-', '×', '÷') }) {
            FilledTonalButton(
                onClick = onEvaluate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            ) {
                Text(s(S.UseResult), fontWeight = FontWeight.Bold)
            }
        }
    }
}
