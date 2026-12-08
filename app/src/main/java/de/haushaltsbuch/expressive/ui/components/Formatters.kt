package de.haushaltsbuch.expressive.ui.components

import de.haushaltsbuch.expressive.data.PeriodFilter
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val localeDe = Locale.GERMANY

    fun currencySymbol(code: String): String = when (code.uppercase()) {
        "EUR" -> "€"
        "USD" -> "$"
        "GBP" -> "£"
        "CHF" -> "CHF"
        else -> code
    }

    private const val HACKY_LETTERS = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ"

    fun scrambleMoney(
        currencyCode: String = "EUR",
        tick: Long = 0L,
        seed: Int = 0,
        compact: Boolean = true
    ): String {
        val symbol = currencySymbol(currencyCode)
        val template = if (compact) "####" else "#.###,##"
        val out = StringBuilder(template.length + symbol.length + 1)
        val len = HACKY_LETTERS.length
        for (i in template.indices) {
            val ch = template[i]
            if (ch == '#') {
                // Stagger mutation cadence per slot so characters glitch asynchronously like a cipher
                val slotClock = (tick + (i * 3L) + (seed and 0x7)).ushr(1)
                var h = (seed * 0x9E3779B9.toInt()) xor (i * 0x85EBCA6B.toInt()) xor (slotClock.toInt() * 0xC2B2AE35.toInt())
                h = (h xor (h ushr 16)) * 0x45D9F3B
                h = h xor (h ushr 16)
                val idx = ((h and 0x7FFFFFFF) % len)
                out.append(HACKY_LETTERS[idx])
            } else {
                out.append(ch)
            }
        }
        out.append('\u00A0')
        out.append(symbol)
        return out.toString()
    }

    fun formatMoney(
        cents: Long,
        currencyCode: String = "EUR",
        hideBalances: Boolean = false,
        showPlusSign: Boolean = false,
        dropZeroDecimals: Boolean = true,
        scrambleTick: Long = 0L,
        scrambleSeed: Int = 0,
        compactMask: Boolean = true
    ): String {
        val symbol = currencySymbol(currencyCode)
        if (hideBalances) {
            return scrambleMoney(
                currencyCode = currencyCode,
                tick = scrambleTick,
                seed = scrambleSeed,
                compact = compactMask
            )
        }

        val negative = cents < 0
        val absCents = abs(cents)
        val whole = absCents / 100
        val frac = absCents % 100

        val nf = NumberFormat.getNumberInstance(localeDe).apply {
            isGroupingUsed = true
            minimumFractionDigits = if (dropZeroDecimals && frac == 0L) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(absCents / 100.0)
        val sign = when {
            negative -> "- "
            showPlusSign && cents > 0 -> "+ "
            else -> ""
        }
        return "$sign$formatted\u00A0$symbol"
    }

    fun formatCompactMoney(cents: Long, currencyCode: String = "EUR"): String {
        val symbol = currencySymbol(currencyCode)
        val euros = cents / 100.0
        return when {
            abs(euros) >= 1000 -> String.format(localeDe, "%.1fk %s", euros / 1000.0, symbol)
            else -> String.format(localeDe, "%.0f %s", euros, symbol)
        }
    }

    fun dateRangeFor(
        period: PeriodFilter,
        anchor: LocalDate,
        customStart: LocalDate,
        customEnd: LocalDate
    ): Pair<LocalDate, LocalDate> = when (period) {
        PeriodFilter.DAY -> anchor to anchor
        PeriodFilter.WEEK -> {
            val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            start to start.plusDays(6)
        }
        PeriodFilter.MONTH -> {
            val start = anchor.withDayOfMonth(1)
            start to start.withDayOfMonth(start.lengthOfMonth())
        }
        PeriodFilter.YEAR -> {
            LocalDate.of(anchor.year, 1, 1) to LocalDate.of(anchor.year, 12, 31)
        }
        PeriodFilter.CUSTOM -> {
            if (customStart <= customEnd) customStart to customEnd else customEnd to customStart
        }
    }

    fun shiftAnchor(period: PeriodFilter, anchor: LocalDate, step: Long): LocalDate = when (period) {
        PeriodFilter.DAY -> anchor.plusDays(step)
        PeriodFilter.WEEK -> anchor.plusWeeks(step)
        PeriodFilter.MONTH -> anchor.plusMonths(step)
        PeriodFilter.YEAR -> anchor.plusYears(step)
        PeriodFilter.CUSTOM -> anchor
    }

    fun formatPeriodLabel(period: PeriodFilter, start: LocalDate, end: LocalDate): String {
        val nowYear = LocalDate.now().year
        return when (period) {
            PeriodFilter.DAY -> {
                val today = LocalDate.now()
                when (start) {
                    today -> "Heute, ${start.format(DateTimeFormatter.ofPattern("d. MMM", localeDe))}"
                    today.minusDays(1) -> "Gestern, ${start.format(DateTimeFormatter.ofPattern("d. MMM", localeDe))}"
                    else -> start.format(DateTimeFormatter.ofPattern("d. MMM yyyy", localeDe))
                }
            }
            PeriodFilter.WEEK -> {
                val fmt = DateTimeFormatter.ofPattern("d. MMM", localeDe)
                val suffix = if (start.year != nowYear || end.year != nowYear) " ${end.year}" else ""
                "${start.format(fmt)} – ${end.format(fmt)}$suffix"
            }
            PeriodFilter.MONTH -> {
                start.format(DateTimeFormatter.ofPattern("MMMM yyyy", localeDe))
                    .replaceFirstChar { it.titlecase(localeDe) }
            }
            PeriodFilter.YEAR -> start.year.toString()
            PeriodFilter.CUSTOM -> {
                val fmt = DateTimeFormatter.ofPattern("dd.MM.yy", localeDe)
                "${start.format(fmt)} – ${end.format(fmt)}"
            }
        }
    }

    fun formatTransactionDateHeader(date: LocalDate): String {
        val today = LocalDate.now()
        val full = date.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", localeDe))
            .replaceFirstChar { it.titlecase(localeDe) }
        return when (date) {
            today -> "Heute · ${date.format(DateTimeFormatter.ofPattern("d. MMM", localeDe))}"
            today.minusDays(1) -> "Gestern · ${date.format(DateTimeFormatter.ofPattern("d. MMM", localeDe))}"
            else -> full
        }
    }

    fun formatRecurringDate(date: LocalDate, time: String): String {
        val dayShort = date.format(DateTimeFormatter.ofPattern("EE", localeDe)).trimEnd('.')
        val main = date.format(DateTimeFormatter.ofPattern("d. MMM yyyy", localeDe))
        return "$dayShort, $main · $time"
    }

    /**
     * Evaluates simple arithmetic expressions like "12,50+4,90*2" into euro cents.
     */
    fun evaluateExpressionToCents(expression: String): Long? {
        val clean = expression
            .replace(" ", "")
            .replace(",", ".")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
        if (clean.isBlank()) return 0L
        return runCatching {
            val result = parseExpr(clean)
            if (result.isNaN() || result.isInfinite()) null
            else (result * 100.0).roundToLong().coerceAtLeast(0L)
        }.getOrNull()
    }

    private fun parseExpr(input: String): Double {
        var pos = 0
        fun peek(): Char? = if (pos < input.length) input[pos] else null

        fun parseNumber(): Double {
            val start = pos
            if (peek() == '+' || peek() == '-') pos++
            while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
            val token = input.substring(start, pos)
            return token.toDouble()
        }

        fun parseTerm(): Double {
            var value = parseNumber()
            while (peek() == '*' || peek() == '/') {
                val op = input[pos++]
                if (pos >= input.length) break
                val rhs = parseNumber()
                value = if (op == '*') value * rhs else if (rhs != 0.0) value / rhs else value
            }
            return value
        }

        var value = parseTerm()
        while (peek() == '+' || peek() == '-') {
            val op = input[pos++]
            if (pos >= input.length) break
            val rhs = parseTerm()
            value = if (op == '+') value + rhs else value - rhs
        }
        return value
    }
}
