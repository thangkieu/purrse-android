package com.thangkieu.purrse.core

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** A month, from its first instant to the first instant of the next. */
data class Period(val start: Long, val end: Long, val ym: YearMonth)

data class NeedItem(val key: String, val title: String, val sub: String, val kind: NeedKind, val refId: String?)
enum class NeedKind { INBOX, WRONG_ACCOUNT, CHECK_AMOUNT, LIMIT, UNKNOWN_SIDE }

data class PlanStatus(val move: PlannedMove, val done: Boolean, val txId: String?)

data class Overview(
    val moneyIn: Long,
    val spent: Long,
    val spentLastMonth: Long,
    val moved: Long,
    val untracked: Long,
    val accountChanges: List<Pair<Account, Long>>,
    /** Category, this month, last month. */
    val categories: List<Triple<Category?, Long, Long>>,
)

data class FlowLink(val from: String, val to: String, val amount: Long)

data class IngestResult(val store: Store, val txId: String?, val note: String)

/** All the sums and rules, on a [Store]. Nothing here touches Android, so it is tested on a computer. */
class Ledger(private val zone: ZoneId = ZoneId.systemDefault()) {

    fun period(ym: YearMonth): Period {
        val start = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return Period(start, end, ym)
    }

    fun monthOf(time: Long): YearMonth = YearMonth.from(Instant.ofEpochMilli(time).atZone(zone))

    fun date(time: Long): LocalDate = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()

    // ---- Balances ----

    /** How a transaction changes one account's balance. */
    fun delta(tx: Tx, accountId: String): Long = when (tx.kind) {
        TxKind.SPEND -> if (tx.accountId == accountId) -tx.amount else 0
        TxKind.INCOME, TxKind.OPENING, TxKind.UNTRACKED -> if (tx.accountId == accountId) tx.amount else 0
        TxKind.TRANSFER -> (if (tx.accountId == accountId) -tx.amount else 0) + (if (tx.toAccountId == accountId) (tx.toAmount ?: tx.amount) else 0)
    }

    // ---- Currencies ----

    fun currencyOf(s: Store, accountId: String?): String = s.accounts.firstOrNull { it.id == accountId }?.currency ?: Currencies.SGD

    /** An amount of one account's currency in SGD. 0 while no rate is known for it yet. */
    fun toSgd(s: Store, cents: Long, accountId: String?): Long =
        Currencies.convert(s.settings.rates, cents, currencyOf(s, accountId), Currencies.SGD) ?: 0

    /** A transaction's amount in SGD, by the currency of the account it left or came into. */
    fun sgd(s: Store, tx: Tx): Long = toSgd(s, tx.amount, tx.accountId)

    /** Accounts whose currency has no rate yet, so they are left out of SGD totals. */
    fun missingRates(s: Store): List<String> =
        s.accounts.map { it.currency }.distinct().filter { Currencies.sgdPerUnit(s.settings.rates, it) == null }

    fun balance(s: Store, accountId: String): Long = s.txs.sumOf { delta(it, accountId) }

    fun lastUpdated(s: Store, accountId: String): Long? =
        s.txs.filter { it.accountId == accountId || it.toAccountId == accountId }.maxOfOrNull { it.time }

    /** Every account's balance together, in SGD. */
    fun total(s: Store): Long = s.accounts.sumOf { toSgd(s, balance(s, it.id), it.id) }

    /** Saves the gap between the estimate and the real balance as untracked. Returns the store unchanged when there is no gap. */
    fun setRealBalance(s: Store, accountId: String, real: Long, now: Long, id: String): Store {
        val gap = real - balance(s, accountId)
        if (gap == 0L) return s
        val tx = Tx(id, TxKind.UNTRACKED, gap, now, accountId, merchant = "Untracked", source = "Set from the real balance: interest, cashback or fees")
        return s.copy(txs = s.txs + tx)
    }

    // ---- Spending ----

    fun spends(s: Store, p: Period): List<Tx> = s.txs.filter { it.kind == TxKind.SPEND && it.time >= p.start && it.time < p.end }

    fun spent(s: Store, p: Period, accountId: String? = null): Long =
        if (accountId != null) spends(s, p).filter { it.accountId == accountId }.sumOf { it.amount }
        else spends(s, p).sumOf { sgd(s, it) }

    /** Money in from outside during [p], in SGD. */
    fun moneyIn(s: Store, p: Period): Long = s.txs.filter { it.kind == TxKind.INCOME && it.time >= p.start && it.time < p.end }.sumOf { sgd(s, it) }

    fun byCategory(s: Store, p: Period): List<Pair<Category?, Long>> {
        val sums = spends(s, p).groupBy { it.categoryId }.mapValues { (_, l) -> l.sumOf { sgd(s, it) } }.filterValues { it > 0 }
        return sums.map { (id, v) -> s.categories.firstOrNull { it.id == id } to v }.sortedByDescending { it.second }
    }

    fun isWrongAccount(s: Store, tx: Tx): Boolean {
        if (tx.kind != TxKind.SPEND || tx.wrongAccountOk || tx.categoryId == null) return false
        val acc = s.accounts.firstOrNull { it.id == tx.accountId } ?: return false
        return acc.meantFor.isNotEmpty() && tx.categoryId !in acc.meantFor
    }

    /** The account a category is meant to be paid from, for "Count under X". */
    fun accountMeantFor(s: Store, categoryId: String?): Account? =
        s.accounts.firstOrNull { categoryId != null && categoryId in it.meantFor }

    fun needsYou(s: Store, now: Long): List<NeedItem> {
        val p = period(monthOf(now))
        val out = mutableListOf<NeedItem>()
        if (s.inbox.isNotEmpty()) {
            out += NeedItem("inbox", "${s.inbox.size} alert${if (s.inbox.size == 1) "" else "s"} to check", "Purrse wasn't sure how to read ${if (s.inbox.size == 1) "it" else "them"}", NeedKind.INBOX, null)
        }
        s.txs.filter { it.checkAmount }.forEach {
            out += NeedItem("check:${it.id}", "Check the ${it.merchant} amount", "${Money.format(it.amount, currencyOf(s, it.accountId))} was added as a recurring payment", NeedKind.CHECK_AMOUNT, it.id)
        }
        s.txs.filter { it.time >= p.start && isWrongAccount(s, it) }.forEach { tx ->
            val acc = s.accounts.first { it.id == tx.accountId }
            val cat = s.categories.firstOrNull { it.id == tx.categoryId }?.name ?: "This"
            out += NeedItem("wrong:${tx.id}", "${tx.merchant.ifEmpty { cat }} paid from ${acc.name}", "$cat isn't what ${acc.name} is for", NeedKind.WRONG_ACCOUNT, tx.id)
        }
        s.txs.filter { it.kind == TxKind.TRANSFER && (it.toAccountId == null || it.accountId == null) && it.time >= p.start - 31L * DAY }.forEach {
            val known = s.accounts.firstOrNull { a -> a.id == (it.accountId ?: it.toAccountId) }?.name ?: "an account"
            val title = if (it.toAccountId == null) "Where did ${Money.format(it.amount, currencyOf(s, it.accountId ?: it.toAccountId))} from $known go?" else "Where did ${Money.format(it.amount, currencyOf(s, it.accountId ?: it.toAccountId))} into $known come from?"
            out += NeedItem("side:${it.id}", title, "Pick the other account, or call it spending or income", NeedKind.UNKNOWN_SIDE, it.id)
        }
        s.accounts.filter { it.monthlyLimit != null && it.monthlyLimit > 0 }.forEach { a ->
            val used = spent(s, p, a.id)
            val key = "limit:${a.id}:${p.ym}"
            if (used * 10 >= a.monthlyLimit!! * 9 && key !in s.dismissed) {
                val pct = (used * 100 / a.monthlyLimit)
                out += NeedItem(key, "${a.name} is at $pct% of its limit", "${Money.short(used, a.currency)} of ${Money.short(a.monthlyLimit, a.currency)} this month", NeedKind.LIMIT, a.id)
            }
        }
        return out
    }

    /** Spending in [ym] from the 1st up to the end of [day] (clamped to the month), to compare the pace of two months. */
    fun spentByDay(s: Store, ym: YearMonth, day: Int): Long {
        val p = period(ym)
        val d = day.coerceIn(1, ym.lengthOfMonth())
        val end = ym.atDay(d).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return s.txs.filter { it.kind == TxKind.SPEND && it.time >= p.start && it.time < minOf(end, p.end) }.sumOf { sgd(s, it) }
    }

    /**
     * The month's money as links for a flow chart: money in from each source into an account, moves between
     * accounts, and spending out of each account. Node ids are "in:<source>", "acc:<account id>" and "spend".
     */
    fun flowLinks(s: Store, ym: YearMonth): List<FlowLink> {
        val p = period(ym)
        val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
        val out = mutableListOf<FlowLink>()
        val income = inMonth.filter { it.kind == TxKind.INCOME && it.accountId != null }
        // The three biggest sources by name, the rest together.
        val bySource = income.groupBy { it.merchant.trim().ifEmpty { "Money in" } }.mapValues { (_, l) -> l.sumOf { it.amount } }
        val top = bySource.entries.sortedByDescending { it.value }.take(3).map { it.key }.toSet()
        income.groupBy { (if (it.merchant.trim().ifEmpty { "Money in" } in top) it.merchant.trim().ifEmpty { "Money in" } else "Other money in") to it.accountId!! }
            .forEach { (k, l) -> out += FlowLink("in:${k.first}", "acc:${k.second}", l.sumOf { it.amount }) }
        inMonth.filter { it.kind == TxKind.TRANSFER && it.accountId != null && it.toAccountId != null && it.accountId != it.toAccountId }
            .groupBy { it.accountId!! to it.toAccountId!! }
            .forEach { (k, l) -> out += FlowLink("acc:${k.first}", "acc:${k.second}", l.sumOf { it.amount }) }
        inMonth.filter { it.kind == TxKind.SPEND && it.accountId != null }.groupBy { it.accountId!! }
            .forEach { (acc, l) -> out += FlowLink("acc:$acc", "spend", l.sumOf { it.amount }) }
        return out.filter { it.amount > 0 }
    }

    fun overview(s: Store, ym: YearMonth): Overview {
        val p = period(ym)
        val last = period(ym.minusMonths(1))
        val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
        val cats = (byCategory(s, p).map { it.first?.id } + byCategory(s, last).map { it.first?.id }).distinct()
        val now = byCategory(s, p).associate { it.first?.id to it.second }
        val before = byCategory(s, last).associate { it.first?.id to it.second }
        return Overview(
            moneyIn = inMonth.filter { it.kind == TxKind.INCOME }.sumOf { sgd(s, it) },
            spent = spent(s, p),
            spentLastMonth = spent(s, last),
            moved = inMonth.filter { it.kind == TxKind.TRANSFER }.sumOf { sgd(s, it) },
            untracked = inMonth.filter { it.kind == TxKind.UNTRACKED }.sumOf { sgd(s, it) },
            accountChanges = s.accounts.map { a -> a to inMonth.sumOf { delta(it, a.id) } },
            categories = cats.map { id -> Triple(s.categories.firstOrNull { it.id == id }, now[id] ?: 0, before[id] ?: 0) }
                .sortedByDescending { it.second },
        )
    }

    // ---- Plan and goals ----

    fun planStatus(s: Store, ym: YearMonth): List<PlanStatus> {
        val p = period(ym)
        val inMonth = s.txs.filter { it.time >= p.start && it.time < p.end }
        val used = mutableSetOf<String>()
        return s.plan.sortedBy { it.day }.map { m ->
            val tx = inMonth.firstOrNull { it.planId == m.id && it.id !in used }
                ?: inMonth.firstOrNull { it.id !in used && matchesMove(it, m) }
            if (tx != null) used += tx.id
            PlanStatus(m, tx != null, tx?.id)
        }
    }

    private fun matchesMove(tx: Tx, m: PlannedMove): Boolean = !tx.notPlanned && tx.amount == m.amount && when {
        m.fromId == null -> tx.kind == TxKind.INCOME && tx.accountId == m.toId
        else -> tx.kind == TxKind.TRANSFER && tx.accountId == m.fromId && tx.toAccountId == m.toId
    }

    /** Ticks a planned move by hand, for accounts with no alerts. */
    fun tick(s: Store, m: PlannedMove, now: Long, id: String): Store {
        val kind = if (m.fromId == null) TxKind.INCOME else TxKind.TRANSFER
        val tx = if (kind == TxKind.INCOME) Tx(id, kind, m.amount, now, m.toId, merchant = m.label.ifEmpty { "Salary" }, source = "Ticked by hand on Flows", planId = m.id)
        else Tx(id, kind, m.amount, now, m.fromId, m.toId, merchant = m.label, source = "Ticked by hand on Flows", planId = m.id)
        return s.copy(txs = s.txs + tx)
    }

    fun goalProgress(s: Store, g: Goal, now: Long): Long {
        val today = date(now)
        val (start, end) = when (g.kind) {
            GoalKind.YEARLY_CAP -> {
                val y = today.year
                LocalDate.of(y, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli() to LocalDate.of(y + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
            GoalKind.MONTHLY_TARGET -> period(YearMonth.from(today)).let { it.start to it.end }
        }
        return s.txs.filter { it.time in start until end }.sumOf {
            when {
                it.kind == TxKind.TRANSFER && it.toAccountId == g.accountId -> it.amount
                it.kind == TxKind.INCOME && it.accountId == g.accountId -> it.amount
                else -> 0L
            }
        }
    }

    // ---- Repeats ----

    fun periodKey(r: Repeat, date: LocalDate): String =
        if (r.frequency == Frequency.MONTHLY) YearMonth.from(date).toString() else date.year.toString()

    /** The day a repeat falls on in the month or year of [date]. */
    fun dueDate(r: Repeat, date: LocalDate): LocalDate {
        val ym = if (r.frequency == Frequency.MONTHLY) YearMonth.from(date) else YearMonth.of(date.year, r.month.coerceIn(1, 12))
        return ym.atDay(r.day.coerceIn(1, ym.lengthOfMonth()))
    }

    fun nextDue(r: Repeat, now: Long): LocalDate {
        val today = date(now)
        val d = dueDate(r, today)
        val doneThisPeriod = r.lastAdded == periodKey(r, today)
        return if (d.isBefore(today) || (doneThisPeriod && !d.isAfter(today))) {
            if (r.frequency == Frequency.MONTHLY) dueDate(r, today.plusMonths(1).withDayOfMonth(1)) else dueDate(r, today.plusYears(1))
        } else d
    }

    /** A new repeat whose day has already passed in this period starts next period, so it is never added twice. */
    fun newRepeat(r: Repeat, now: Long): Repeat {
        val today = date(now)
        return if (dueDate(r, today).isBefore(today)) r.copy(lastAdded = periodKey(r, today)) else r
    }

    /** Adds every repeat that is due and not added yet. Returns the new store and what was added. */
    fun runRepeats(s: Store, now: Long, newId: () -> String): Pair<Store, List<Tx>> {
        val today = date(now)
        val added = mutableListOf<Tx>()
        val repeats = s.repeats.map { r ->
            val key = periodKey(r, today)
            val due = dueDate(r, today)
            if (r.lastAdded != key && !due.isAfter(today)) {
                val time = due.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                added += Tx(
                    newId(), TxKind.SPEND, r.amount, time, r.accountId, merchant = r.name, categoryId = r.categoryId,
                    source = if (r.frequency == Frequency.MONTHLY) "Added as your monthly recurring payment" else "Added as your yearly recurring payment",
                    checkAmount = r.amountCanChange, repeatId = r.id,
                )
                r.copy(lastAdded = key)
            } else r
        }
        return s.copy(repeats = repeats, txs = s.txs + added) to added
    }

    // ---- Alerts ----

    fun accountFor(s: Store, last4: String?, fallback: String?): String? =
        last4?.let { l -> s.accounts.firstOrNull { l in it.last4 }?.id } ?: fallback?.takeIf { id -> s.accounts.any { it.id == id } }

    /** The category the user picked last time for the same shop, so fixes are learned. */
    fun categoryFor(s: Store, merchant: String): String? {
        if (merchant.isBlank()) return null
        val key = merchantKey(merchant)
        return s.txs.lastOrNull { it.kind == TxKind.SPEND && it.categoryId != null && merchantKey(it.merchant) == key }?.categoryId
    }

    private fun merchantKey(m: String) = m.lowercase().replace(Regex("""[^a-z0-9]"""), "").take(12)

    /**
     * Adds a reading. Spending and moves are merged with what is already there: the same amount from the same
     * account within the merge window, a repeat entry, the other side of a transfer, or a planned move.
     */
    fun ingest(s: Store, read: Reading, time: Long, source: String, alertText: String, newId: () -> String): IngestResult {
        val acc = accountFor(s, read.last4, read.accountId)
        // A charge in another currency: work out what left the account at the latest rate, plus the card's fee.
        val foreign = foreignOf(s, read, acc)
        val r = if (foreign != null) read.copy(amount = foreign.amount) else read
        val window = s.settings.mergeMinutes * MINUTE
        when (r.direction) {
            Direction.SPENT -> {
                s.txs.firstOrNull { it.kind == TxKind.SPEND && it.accountId == acc && it.amount == r.amount && abs(it.time - time) <= window && it.repeatId == null }?.let { dup ->
                    val merged = dup.copy(merchant = dup.merchant.ifEmpty { r.merchant }, source = dup.source + ". A second alert was merged in")
                    return IngestResult(s.replace(merged), dup.id, "Merged with the same payment")
                }
                s.txs.firstOrNull { it.repeatId != null && !it.alertMerged && it.accountId == acc && abs(it.time - time) <= 5 * DAY &&
                    (it.amount == r.amount || (it.checkAmount && sameShop(it.merchant, r.merchant))) }?.let { rep ->
                    val merged = rep.copy(amount = r.amount, checkAmount = false, alertMerged = true, source = rep.source + ". Merged with the bank alert", alertText = alertText)
                    return IngestResult(s.replace(merged), rep.id, "Merged with your recurring payment")
                }
                val tx = Tx(newId(), TxKind.SPEND, r.amount, time, acc, merchant = r.merchant, categoryId = r.categoryId ?: categoryFor(s, r.merchant), source = source, alertText = alertText,
                    chargedAmount = foreign?.charged, chargedCurrency = foreign?.currency, estimated = foreign?.estimated ?: false)
                return IngestResult(s.copy(txs = s.txs + tx), tx.id, "Added")
            }
            Direction.MOVED_OUT -> {
                // The money already showed up in another account: fill in where it came from.
                s.txs.firstOrNull { it.kind == TxKind.TRANSFER && it.accountId == null && it.toAccountId != acc && it.amount == r.amount && abs(it.time - time) <= 3 * DAY }?.let { t ->
                    val done = t.copy(accountId = acc, source = t.source + ". Matched with the alert from the other side")
                    return IngestResult(s.replace(done), t.id, "Matched a transfer")
                }
                val m = s.plan.firstOrNull { it.fromId == acc && it.amount == r.amount && !planDone(s, it, time) }
                val tx = Tx(newId(), TxKind.TRANSFER, r.amount, time, acc, m?.toId, merchant = r.merchant.ifEmpty { m?.label ?: "" },
                    source = source + if (m != null) ". Matched to your planned move" else "", planId = m?.id, alertText = alertText)
                return IngestResult(s.copy(txs = s.txs + tx), tx.id, if (m != null) "Matched a planned move" else "Added a move out")
            }
            Direction.RECEIVED -> {
                s.txs.firstOrNull { it.kind == TxKind.TRANSFER && it.toAccountId == acc && acc != null && it.amount == r.amount && abs(it.time - time) <= 3 * DAY }?.let { t ->
                    return IngestResult(s, t.id, "Already counted as a transfer")
                }
                s.txs.firstOrNull { it.kind == TxKind.TRANSFER && it.toAccountId == null && it.accountId != acc && acc != null && it.amount == r.amount && abs(it.time - time) <= 3 * DAY }?.let { t ->
                    val done = t.copy(toAccountId = acc, source = t.source + ". Matched with the alert from the other side")
                    return IngestResult(s.replace(done), t.id, "Matched a transfer")
                }
                val m = s.plan.firstOrNull { it.toId == acc && it.amount == r.amount && !planDone(s, it, time) }
                val tx = when {
                    m == null -> Tx(newId(), TxKind.INCOME, r.amount, time, acc, merchant = r.merchant, source = source, alertText = alertText,
                        chargedAmount = foreign?.charged, chargedCurrency = foreign?.currency, estimated = foreign?.estimated ?: false)
                    m.fromId == null -> Tx(newId(), TxKind.INCOME, r.amount, time, acc, merchant = r.merchant.ifEmpty { m.label }, source = "$source. Matched to your planned move", planId = m.id, alertText = alertText)
                    else -> Tx(newId(), TxKind.TRANSFER, r.amount, time, m.fromId, acc, merchant = m.label, source = "$source. Matched to your planned move", planId = m.id, alertText = alertText)
                }
                return IngestResult(s.copy(txs = s.txs + tx), tx.id, if (m != null) "Matched a planned move" else "Added as money in")
            }
        }
    }

    /** What a foreign charge comes to in the account's own currency. */
    data class Foreign(val amount: Long, val charged: Long?, val currency: String?, val estimated: Boolean)

    /** The account-currency amount of a reading in another currency, or null when it is in the account's own. */
    fun foreignOf(s: Store, r: Reading, accountId: String?): Foreign? {
        val charged = r.chargedAmount ?: return null
        val code = r.chargedCurrency ?: return null
        val own = currencyOf(s, accountId)
        // Charged in the account's own currency: that is the amount, nothing to work out.
        if (code == own) return Foreign(charged, null, null, false)
        val fee = s.accounts.firstOrNull { it.id == accountId }?.foreignFeeBps
        // With no rate yet the amount stays 0 and estimated, for the user to fill in.
        val amount = Currencies.estimate(s.settings.rates, charged, code, own, fee) ?: 0
        return Foreign(amount, charged, code, true)
    }

    private fun planDone(s: Store, m: PlannedMove, time: Long): Boolean =
        planStatus(s, monthOf(time)).any { it.move.id == m.id && it.done }

    private fun sameShop(a: String, b: String): Boolean {
        val wa = a.lowercase().split(Regex("""\W+""")).filter { it.length > 2 }
        val wb = b.lowercase()
        return wa.any { it in wb }
    }

    // ---- Categories ----

    /** Deletes a category. Everything in it moves to [into], or to no category. */
    fun deleteCategory(s: Store, id: String, into: String?): Store = s.copy(
        categories = s.categories.filter { it.id != id },
        txs = s.txs.map { if (it.categoryId == id) it.copy(categoryId = into) else it },
        repeats = s.repeats.map { if (it.categoryId == id) it.copy(categoryId = into) else it },
        accounts = s.accounts.map { a -> if (id in a.meantFor) a.copy(meantFor = (a.meantFor - id + listOfNotNull(into)).distinct()) else a },
        patterns = s.patterns.map { if (it.categoryId == id) it.copy(categoryId = into) else it },
    )

    /** Undoes a planned move: removes what was ticked by hand, and unlinks a matched alert so it stays counted. */
    fun untick(s: Store, txId: String): Store {
        val tx = s.txs.firstOrNull { it.id == txId } ?: return s
        return if (tx.source.startsWith("Ticked by hand")) s.copy(txs = s.txs.filter { it.id != txId })
        else s.replace(tx.copy(planId = null, notPlanned = true))
    }

    /** Deletes an account and what only it had. Transfers keep their other side. */
    fun deleteAccount(s: Store, id: String): Store = s.copy(
        accounts = s.accounts.filter { it.id != id }.map { if (it.billFromId == id) it.copy(billFromId = null) else it },
        txs = s.txs.filter { !(it.accountId == id && it.kind != TxKind.TRANSFER) }
            .mapNotNull {
                when {
                    it.kind != TxKind.TRANSFER -> it
                    it.accountId == id && it.toAccountId == null -> null
                    it.toAccountId == id && it.accountId == null -> null
                    it.accountId == id -> it.copy(accountId = null)
                    it.toAccountId == id -> it.copy(toAccountId = null)
                    else -> it
                }
            },
        repeats = s.repeats.map { if (it.accountId == id) it.copy(accountId = null) else it },
        plan = s.plan.filter { it.fromId != id && it.toId != id },
        goals = s.goals.filter { it.accountId != id },
    )

    // ---- Export ----

    fun csv(s: Store, p: Period?): String {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)
        fun acc(id: String?) = s.accounts.firstOrNull { it.id == id }?.name ?: ""
        fun esc(v: String) = if (v.any { it == ',' || it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
        val rows = s.txs.filter { p == null || (it.time >= p.start && it.time < p.end) }.sortedBy { it.time }.map { t ->
            listOf(
                Instant.ofEpochMilli(t.time).atZone(zone).format(fmt), t.kind.name.lowercase(), Money.editText(t.amount).let { if (t.amount < 0) "-" + Money.editText(-t.amount) else it },
                acc(t.accountId), acc(t.toAccountId), t.merchant, s.categories.firstOrNull { it.id == t.categoryId }?.name ?: "", t.note,
                currencyOf(s, t.accountId), t.toAmount?.let { Money.editText(it) } ?: "",
            ).joinToString(",") { esc(it) }
        }
        return (listOf("date,kind,amount,account,to_account,where,category,note,currency,amount_received") + rows).joinToString("\n") + "\n"
    }

    companion object {
        const val MINUTE = 60_000L
        const val DAY = 86_400_000L
    }
}

fun Store.replace(tx: Tx): Store = copy(txs = txs.map { if (it.id == tx.id) tx else it })
