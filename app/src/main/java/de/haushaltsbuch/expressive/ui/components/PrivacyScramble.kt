package de.haushaltsbuch.expressive.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/**
 * Static random seed provided at the root of the app while Privacy Mode is active.
 * Refreshed once when Privacy Mode is enabled so masked values stay static.
 */
val LocalPrivacyScrambleSeed = compositionLocalOf { 0L }

/**
 * Renders a monetary amount. When [hideBalances] is true, numbers are replaced by
 * static random letters in a monospace font for a hacky/cipher look.
 */
@Composable
fun PrivacyMoneyText(
    cents: Long,
    currencyCode: String = "EUR",
    hideBalances: Boolean = false,
    showPlusSign: Boolean = false,
    dropZeroDecimals: Boolean = true,
    compactMask: Boolean = true,
    scrambleSeed: Int = 0,
    prefix: String = "",
    suffix: String = "",
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
    autoSize: TextAutoSize? = null
) {
    val sessionSeed = if (hideBalances) LocalPrivacyScrambleSeed.current else 0L
    val formatted = Formatters.formatMoney(
        cents = cents,
        currencyCode = currencyCode,
        hideBalances = hideBalances,
        showPlusSign = showPlusSign,
        dropZeroDecimals = dropZeroDecimals,
        scrambleTick = sessionSeed,
        scrambleSeed = scrambleSeed,
        compactMask = compactMask
    )
    val effectiveStyle = if (hideBalances) {
        style.copy(
            fontFamily = FontFamily.Monospace,
            letterSpacing = (-0.4).sp
        )
    } else {
        style
    }

    Text(
        text = "$prefix$formatted$suffix",
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        style = effectiveStyle,
        autoSize = autoSize
    )
}
