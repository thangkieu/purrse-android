package com.thangkieu.purrse.core

/** What Purrse read from one alert. */
data class Reading(
    val amount: Long,
    val direction: Direction,
    val merchant: String,
    val last4: String?,
    /** The pattern that read it, or null when it is only a guess. */
    val patternId: String?,
    val accountId: String? = null,
    val categoryId: String? = null,
)

/**
 * Reads bank alerts. A taught pattern reads an alert for sure. Without one, Purrse only guesses, and a guess
 * always waits in the inbox for the user to check, because the real wording of each bank isn't known.
 */
object AlertReader {

    fun tokens(text: String): List<String> = Regex("""\S+""").findAll(text).map { it.value }.toList()

    fun read(text: String, app: String, patterns: List<Pattern>): Reading? {
        val clean = normalize(text)
        for (p in patterns) {
            if (p.app.isNotEmpty() && p.app != app) continue
            val r = runCatching { Regex(p.regex, RegexOption.IGNORE_CASE) }.getOrNull() ?: continue
            val m = r.find(clean) ?: continue
            val amount = m.groups["amt"]?.value?.let(::amountIn) ?: continue
            val merchant = runCatching { m.groups["shop"]?.value }.getOrNull()?.let(::tidyMerchant) ?: ""
            val last4 = runCatching { m.groups["card"]?.value }.getOrNull()?.let { Regex("""\d{4}""").findAll(it).lastOrNull()?.value }
            return Reading(amount, p.direction, merchant, last4, p.id, p.accountId, p.categoryId)
        }
        return null
    }

    /** A best guess at an alert nobody taught. Returns null when there is no amount at all. */
    fun guess(text: String): Guess? {
        val t = normalize(text)
        val amount = Regex("""(?:SGD|S\$|\$)\s?(\d[\d,]*(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE).find(t)?.groupValues?.get(1)?.let(::amountIn)
            ?: Regex("""(?<![\d/:.])(\d[\d,]*\.\d{2})(?![\d/])""").find(t)?.groupValues?.get(1)?.let(::amountIn)
            ?: return null
        val lower = t.lowercase()
        val direction = when {
            Regex("""\b(received|credited|incoming|deposited|credit of|has been credited|refund)""").containsMatchIn(lower) -> Direction.RECEIVED
            Regex("""\b(transferred|you sent|you have sent|paynow to|fast to|funds transfer|transfer of|to your account ending)""").containsMatchIn(lower) -> Direction.MOVED_OUT
            else -> Direction.SPENT
        }
        val last4 = Regex("""(?:ending(?:\s+(?:in|with))?|a/c|acct|account|card(?:\s+no\.?)?)\D{0,12}?(\d{4})\b""", RegexOption.IGNORE_CASE).find(t)?.groupValues?.get(1)
            ?: Regex("""[xX*]{1,}(\d{4})\b""").find(t)?.groupValues?.get(1)
        val merchant = Regex("""\b(?:at|to|from)\s+(.+?)(?=\s+on\s|\.\s|\.$|,|\s+if\s|\s+via\s|\s+ref\b|$)""", RegexOption.IGNORE_CASE)
            .findAll(t)
            .map { tidyMerchant(it.groupValues[1]) }
            .firstOrNull { it.isNotEmpty() && !Regex("""(?i)^(your )?(account|card|a/c)\b""").containsMatchIn(it) && !Regex("""^\d""").containsMatchIn(it) }
            ?: ""
        return Guess(amount, direction, merchant, last4)
    }

    /**
     * Makes a pattern from an alert the user taught. The spans are token positions (start inclusive, end exclusive)
     * in [tokens] of the same text. The amount span is needed, the shop and card spans are optional.
     */
    fun teach(
        id: String,
        app: String,
        text: String,
        amount: IntRange,
        shop: IntRange?,
        card: IntRange?,
        direction: Direction,
        accountId: String?,
        now: Long,
        categoryId: String? = null,
    ): Pattern? {
        val toks = tokens(normalize(text))
        if (toks.isEmpty() || amount.first < 0 || amount.last >= toks.size) return null
        val spans = listOfNotNull(amount to "amt", shop?.let { it to "shop" }, card?.let { it to "card" })
            .sortedBy { it.first.first }
        // Spans may not overlap.
        for (i in 1 until spans.size) if (spans[i].first.first <= spans[i - 1].first.last) return null
        val lastSpanEnd = spans.maxOf { it.first.last }
        // Keep at most two words after the last gap, since alerts often end with a time or a varying line.
        val end = minOf(toks.size, lastSpanEnd + 3)
        val parts = mutableListOf<String>()
        var i = 0
        while (i < end) {
            val span = spans.firstOrNull { it.first.first == i }
            if (span != null) {
                val (range, name) = span
                val n = range.last - range.first + 1
                val isLast = range.last == end - 1
                parts += when (name) {
                    "shop" -> if (isLast) "(?<shop>.+)" else "(?<shop>.+?)"
                    else -> "(?<$name>" + (List(n) { """\S+""" }.joinToString("""\s+""")) + ")"
                }
                i = range.last + 1
                continue
            }
            parts += wordPattern(toks[i])
            i++
        }
        val regex = parts.joinToString("""\s+""")
        val p = Pattern(
            id, app, regex, direction, text.take(400), accountId, now, categoryId,
            listOf(amount.first, amount.last), shop?.let { listOf(it.first, it.last) }, card?.let { listOf(it.first, it.last) },
        )
        // The pattern must read its own example back.
        return if (read(text, app, listOf(p))?.amount == amountIn(toks.slice(amount).joinToString(" "))) p else null
    }

    private val months = setOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "sept", "oct", "nov", "dec",
        "january", "february", "march", "april", "june", "july", "august", "september", "october", "november", "december")

    /** A word that isn't a gap: as is, unless it holds digits or is a part of a date or time that changes. */
    private fun wordPattern(word: String): String {
        val bare = word.trim(',', '.', ';', ':', '(', ')').lowercase()
        return when {
            word.any { it.isDigit() } -> """\S+"""
            bare == "am" || bare == "pm" -> """\S+"""
            bare in months -> """\S+"""
            else -> Regex.escape(word)
        }
    }

    fun amountIn(text: String): Long? {
        val m = Regex("""\d[\d,]*(?:\.\d{1,2})?""").find(text) ?: return null
        return Money.parse(m.value)
    }

    private fun tidyMerchant(s: String): String =
        s.trim().trim('.', ',', ';', ':', '-').trim().replace(Regex("""\s+"""), " ").take(60)

    /** Joins lines and squeezes spaces, so a wording reads the same whether Android shows it on one line or two. */
    fun normalize(text: String): String = text.replace('\u00A0', ' ').replace(Regex("""\s+"""), " ").trim()
}
