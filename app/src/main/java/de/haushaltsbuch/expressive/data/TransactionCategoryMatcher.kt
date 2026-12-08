package de.haushaltsbuch.expressive.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow

enum class MatchReason {
    NOTE_AND_HISTORY,
    AMOUNT_AND_TIME,
    SAME_AMOUNT,
    SIMILAR_AMOUNT,
    TIME,
    WEEKDAY,
    HISTORY
}

data class CategoryMatchResult(
    val bestCategoryUid: String?,
    val rankedCategoryUids: List<String>,
    val reason: MatchReason?,
    val confidence: Float,
    val exactAmountMatchCount: Int
)

/**
 * Matches a new transaction against historical database entries using amount,
 * time of day, day of week, day of month, account affinity, recency, and optional comment
 * to prefill the most likely category.
 */
object TransactionCategoryMatcher {

    private const val TOP_K_NEIGHBORS = 20
    private const val VOTE_EXPONENT = 1.8
    private const val AMOUNT_LOG_SIGMA = 0.35
    private const val TIME_MINUTES_SIGMA = 120.0
    private const val MIN_SCORE_THRESHOLD = 0.65

    private data class NeighborScore(
        val categoryUid: String,
        val totalScore: Double,
        val exactAmount: Boolean,
        val closeAmount: Boolean,
        val closeTime: Boolean,
        val sameDayOfWeek: Boolean,
        val sameWeekPart: Boolean,
        val commentMatched: Boolean
    )

    fun match(
        type: TransactionType,
        amountCents: Long,
        date: LocalDate,
        timeOfDay: LocalTime,
        accountUid: String,
        categories: List<Category>,
        transactions: List<TransactionItem>,
        comment: String = "",
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CategoryMatchResult {
        val activeCategoryUids = categories
            .asSequence()
            .filter { it.type == type && !it.isArchived }
            .map { it.uid }
            .toHashSet()

        if (amountCents <= 0L || activeCategoryUids.isEmpty() || transactions.isEmpty()) {
            return CategoryMatchResult(
                bestCategoryUid = null,
                rankedCategoryUids = emptyList(),
                reason = null,
                confidence = 0f,
                exactAmountMatchCount = 0
            )
        }

        val targetMinutes = timeOfDay.hour * 60 + timeOfDay.minute
        val targetIsWeekday = date.dayOfWeek.value <= 5
        val targetIsToday = date == today
        val targetTimeConfidence = if (targetIsToday) 1.0 else 0.45
        val normalizedComment = normalizeText(comment)
        val commentTokens = normalizedComment.split(' ').filter { it.length >= 3 }

        val neighbors = ArrayList<NeighborScore>(min(transactions.size, 256))

        for (tx in transactions) {
            if (tx.type != type) continue
            val catUid = tx.categoryUid ?: continue
            if (catUid !in activeCategoryUids) continue
            if (tx.amountCents <= 0L) continue

            // 1. Amount similarity (exact match + smooth log-ratio Gaussian)
            val exactAmount = tx.amountCents == amountCents
            val logRatio = abs(ln(tx.amountCents.toDouble() / amountCents.toDouble()))
            val amountKernel = exp(-((logRatio / AMOUNT_LOG_SIGMA).pow(2)))
            val closeAmount = exactAmount || logRatio <= 0.22

            // 2. Time-of-day similarity (circular distance in local timezone)
            val parsedCreated = parseCreatedZoned(tx.createdAt, zoneId)
            var timeKernel = 0.0
            var timeTrust = 0.0
            var closeTime = false
            if (parsedCreated != null) {
                val txMinutes = parsedCreated.hour * 60 + parsedCreated.minute
                val rawDiff = abs(targetMinutes - txMinutes)
                val circularDiff = min(rawDiff, 1440 - rawDiff)
                timeKernel = exp(-0.5 * (circularDiff / TIME_MINUTES_SIGMA).pow(2))
                // Full trust when transaction was logged on the same day it occurred
                val loggedSameDay = parsedCreated.toLocalDate() == tx.date
                timeTrust = (if (loggedSameDay) 1.0 else 0.35) * targetTimeConfidence
                closeTime = circularDiff <= 150 && timeTrust >= 0.45
            }

            // 3. Day-of-week & weekday/weekend pattern
            val txIsWeekday = tx.date.dayOfWeek.value <= 5
            val sameDayOfWeek = tx.date.dayOfWeek == date.dayOfWeek
            val sameWeekPart = txIsWeekday == targetIsWeekday
            val dowScore = when {
                sameDayOfWeek -> 0.70
                sameWeekPart -> 0.35
                else -> 0.0
            }

            // 4. Day-of-month pattern for recurring-style monthly amounts (e.g. bills / salary)
            val rawDomDiff = abs(tx.date.dayOfMonth - date.dayOfMonth)
            val circularDomDiff = min(rawDomDiff, 30 - rawDomDiff)
            val domScore = if (circularDomDiff <= 2 && logRatio <= 0.20) {
                0.80 * (1.0 - circularDomDiff / 3.0)
            } else {
                0.0
            }

            // 5. Optional comment similarity when the user types a note
            val commentScore = if (normalizedComment.length >= 2 && tx.comment.isNotBlank()) {
                scoreCommentSimilarity(normalizedComment, commentTokens, tx.comment)
            } else {
                0.0
            }

            // 6. Recency & account affinity
            val daysAgo = abs(ChronoUnit.DAYS.between(tx.date, date)).coerceAtLeast(0L)
            val recencyWeight = 0.45 + 0.55 * exp(-daysAgo / 150.0)
            val accountMultiplier = if (tx.accountUid == accountUid) 1.30 else 0.70

            val rawScore = (
                (if (exactAmount) 4.5 else 0.0) +
                    amountKernel * 2.5 +
                    timeKernel * timeTrust * 1.4 +
                    (amountKernel * timeKernel * timeTrust) * 2.0 +
                    dowScore +
                    domScore +
                    commentScore
                ) * recencyWeight * accountMultiplier

            if (rawScore >= MIN_SCORE_THRESHOLD) {
                neighbors += NeighborScore(
                    categoryUid = catUid,
                    totalScore = rawScore,
                    exactAmount = exactAmount,
                    closeAmount = closeAmount,
                    closeTime = closeTime,
                    sameDayOfWeek = sameDayOfWeek,
                    sameWeekPart = sameWeekPart,
                    commentMatched = commentScore > 0.0
                )
            }
        }

        if (neighbors.isEmpty()) {
            return CategoryMatchResult(
                bestCategoryUid = null,
                rankedCategoryUids = emptyList(),
                reason = null,
                confidence = 0f,
                exactAmountMatchCount = 0
            )
        }

        neighbors.sortByDescending { it.totalScore }
        val topNeighbors = neighbors.take(TOP_K_NEIGHBORS)

        val votesByCategory = LinkedHashMap<String, Double>()
        var totalVoteWeight = 0.0
        for (n in topNeighbors) {
            val vote = n.totalScore.pow(VOTE_EXPONENT)
            votesByCategory[n.categoryUid] = (votesByCategory[n.categoryUid] ?: 0.0) + vote
            totalVoteWeight += vote
        }

        val ranked = votesByCategory.entries
            .sortedByDescending { it.value }
            .map { it.key }

        val bestUid = ranked.firstOrNull() ?: return CategoryMatchResult(
            bestCategoryUid = null,
            rankedCategoryUids = emptyList(),
            reason = null,
            confidence = 0f,
            exactAmountMatchCount = 0
        )

        val bestVote = votesByCategory[bestUid] ?: 0.0
        val confidence = if (totalVoteWeight > 0.0) (bestVote / totalVoteWeight).toFloat().coerceIn(0f, 1f) else 0f

        val winningNeighbors = topNeighbors.filter { it.categoryUid == bestUid }
        val exactCount = winningNeighbors.count { it.exactAmount }
        val hasCloseAmount = winningNeighbors.any { it.closeAmount }
        val hasCloseTime = winningNeighbors.any { it.closeTime }
        val hasCommentMatch = winningNeighbors.any { it.commentMatched }
        val hasWeekPartMatch = winningNeighbors.any { it.sameDayOfWeek || it.sameWeekPart }

        val reason = when {
            hasCommentMatch -> MatchReason.NOTE_AND_HISTORY
            exactCount > 0 && hasCloseTime -> MatchReason.AMOUNT_AND_TIME
            exactCount > 0 -> MatchReason.SAME_AMOUNT
            hasCloseAmount && hasCloseTime -> MatchReason.AMOUNT_AND_TIME
            hasCloseAmount -> MatchReason.SIMILAR_AMOUNT
            hasCloseTime -> MatchReason.TIME
            hasWeekPartMatch -> MatchReason.WEEKDAY
            else -> MatchReason.HISTORY
        }

        return CategoryMatchResult(
            bestCategoryUid = bestUid,
            rankedCategoryUids = ranked,
            reason = reason,
            confidence = confidence,
            exactAmountMatchCount = exactCount
        )
    }

    private fun parseCreatedZoned(raw: String, zoneId: ZoneId): ZonedDateTime? {
        val trimmed = raw.trim()
        if (trimmed.length < 13) return null // e.g. date-only "2026-07-21" has no time component
        return runCatching { Instant.parse(trimmed).atZone(zoneId) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(trimmed).atZoneSameInstant(zoneId) }.getOrNull()
            ?: runCatching { LocalDateTime.parse(trimmed).atZone(zoneId) }.getOrNull()
    }

    private fun scoreCommentSimilarity(
        normalizedQuery: String,
        queryTokens: List<String>,
        txComment: String
    ): Double {
        val normalizedTx = normalizeText(txComment)
        if (normalizedTx.isBlank()) return 0.0
        if (normalizedTx == normalizedQuery) return 4.0
        if (normalizedTx.contains(normalizedQuery) || normalizedQuery.contains(normalizedTx)) return 2.8
        if (queryTokens.isEmpty()) return 0.0
        val txTokens = normalizedTx.split(' ').filter { it.length >= 3 }.toSet()
        val overlap = queryTokens.count { qt -> txTokens.any { it == qt || it.startsWith(qt) || qt.startsWith(it) } }
        return if (overlap > 0) min(overlap * 1.4, 3.0) else 0.0
    }

    private fun normalizeText(input: String): String {
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input.lowercase(Locale.GERMANY)) {
            if (ch.isLetterOrDigit()) {
                sb.append(ch)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        return sb.toString().trim()
    }
}
