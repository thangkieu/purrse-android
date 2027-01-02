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
    /** A charge in another currency: the charged amount and its currency. [amount] is then 0 until it's worked out. */
    val chargedAmount: Long? = null,
    val chargedCurrency: String? = null,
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
            val amt = runCatching { m.groups["amt"]?.value }.getOrNull()
            val chg = runCatching { m.groups["chg"]?.value }.getOrNull()
            val amount = amt?.let(::amountIn)
            val charged = chg?.let(::amountIn)
            if (amount == null && charged == null) continue
            // The currency of a charged amount is named in its own words, or just before or after them.
            val chargedCurrency = chg?.let { c -> Currencies.named(c) ?: Currencies.named(aroundOf(clean, m.groups["chg"]!!.range)) }
            val merchant = runCatching { m.groups["shop"]?.value }.getOrNull()?.let(::tidyMerchant) ?: ""
            val last4 = runCatching { m.groups["card"]?.value }.getOrNull()?.let { Regex("""\d{4}""").findAll(it).lastOrNull()?.value }
            return Reading(amount ?: 0, p.direction, merchant, last4, p.id, p.accountId, p.categoryId,
                charged.takeIf { chargedCurrency != null }, chargedCurrency.takeIf { charged != null })
        }
        return null
    }

    /** A few characters on each side of [range], to find a currency code next to an amount. */
    private fun aroundOf(text: String, range: IntRange): String =
        text.substring(maxOf(0, range.first - 5), minOf(text.length, range.last + 6))

    /** A best guess at an alert nobody taught. Returns null when there is no amount at all. */
    fun guess(text: String): Guess? {
        val t = normalize(text)
        // An amount in another currency, like "JPY 3,500" or "USD 12.50". Whole amounts count, since yen has no cents.
        val foreign = Currencies.named(t)?.takeIf { it != Currencies.SGD }
        val foreignAmount = foreign?.let { code ->
            Regex("""(?i)(?:${Regex.escape(code)}|${Regex.escape(Currencies.of(code).symbol)})\s?(\d[\d,]*(?:\.\d{1,2})?)""").find(t)?.groupValues?.get(1)?.let(::amountIn)
        }
        val amount = foreignAmount ?: Regex("""(?:SGD|S\$|\$)\s?(\d[\d,]*(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE).find(t)?.groupValues?.get(1)?.let(::amountIn)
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
        return Guess(amount, direction, merchant, last4, foreign.takeIf { foreignAmount != null })
    }

    /**
     * Makes a pattern from an alert the user taught. The spans are token positions (start inclusive, end exclusive)
     * in [tokens] of the same text. The amount span is needed, the shop and card spans are optional.
     */
    fun teach(
        id: String,
        app: String,
        text: String,
        amount: IntRange?,
        shop: IntRange?,
        card: IntRange?,
        direction: Direction,
        accountId: String?,
        now: Long,
        categoryId: String? = null,
        charged: IntRange? = null,
    ): Pattern? {
        val toks = tokens(normalize(text))
        if (toks.isEmpty() || (amount == null && charged == null)) return null
        if (listOfNotNull(amount, charged).any { it.first < 0 || it.last >= toks.size }) return null
        val spans = listOfNotNull(amount?.let { it to "amt" }, charged?.let { it to "chg" }, shop?.let { it to "shop" }, card?.let { it to "card" })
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
            amount?.let { listOf(it.first, it.last) }, shop?.let { listOf(it.first, it.last) }, card?.let { listOf(it.first, it.last) },
            charged?.let { listOf(it.first, it.last) },
        )
        // The pattern must read its own example back.
        val back = read(text, app, listOf(p)) ?: return null
        val amountOk = amount == null || back.amount == amountIn(toks.slice(amount).joinToString(" "))
        val chargedOk = charged == null || (back.chargedAmount == amountIn(toks.slice(charged).joinToString(" ")) && back.chargedCurrency != null)
        return if (amountOk && chargedOk) p else null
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
