package com.thangkieu.purrse.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

// These wordings are made up for the tests. They are not the real wording of any bank.
class CoreTest {
    private val zone = ZoneId.of("Asia/Singapore")
    private val ledger = Ledger(zone)
    private var n = 0
    private fun id() = "id${n++}"
    private fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0) = LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    private val card = Account("uob", "UOB One", AccountType.BANK, last4 = listOf("4821"), meantFor = listOf("bills"))
    private val ocbc = Account("ocbc", "OCBC 365", last4 = listOf("0917"), monthlyLimit = 80000)
    private val ibkr = Account("ibkr", "IBKR", AccountType.INVEST, sendsAlerts = false)
    private val base = Store(accounts = listOf(card, ocbc, ibkr))

    @Test fun money() {
        assertEquals("S$1,234.50", Money.format(123450))
        assertEquals("−S$6.80", Money.format(-680))
        assertEquals(1250L, Money.parse("12.5"))
        assertEquals(123400L, Money.parse("S$1,234"))
        assertNull(Money.parse("abc"))
        assertEquals("S$1,200", Money.short(120000))
    }

    @Test fun teachAndRead() {
        val text = "A transaction of SGD 45.00 was made with your Card ending 4821 on 31/12/26 at TINGKAT PL. If unauthorised, call us."
        val t = AlertReader.tokens(text)
        val amt = t.indexOf("45.00")
        val cardIdx = t.indexOf("4821")
        val shopStart = t.indexOf("TINGKAT")
        val p = AlertReader.teach("p1", "bank.app", text, (amt - 1)..amt, shopStart..(shopStart + 1), cardIdx..cardIdx, Direction.SPENT, null, 0)
        assertNotNull(p)
        val other = "A transaction of SGD 1,206.35 was made with your Card ending 4821 on 02/01/27 at NTUC FAIRPRICE TAMPINES. If unauthorised, call us."
        val r = AlertReader.read(other, "bank.app", listOf(p!!))!!
        assertEquals(120635L, r.amount)
        assertEquals("NTUC FAIRPRICE TAMPINES", r.merchant)
        assertEquals("4821", r.last4)
        // Another app's alert isn't read by this pattern.
        assertNull(AlertReader.read(other, "other.app", listOf(p)))
        // A different wording isn't read either.
        assertNull(AlertReader.read("You received SGD 20.00 from JOHN", "bank.app", listOf(p)))
    }

    @Test fun wordingCategoryAndSpans() {
        val text = "Spent S$6.80 on card x4821 at YA KUN"
        val p = AlertReader.teach("p", "", text, 1..1, 6..7, 4..4, Direction.SPENT, null, 0, categoryId = "food")!!
        assertEquals(listOf(1, 1), p.amountSpan)
        assertEquals(listOf(6, 7), p.shopSpan)
        val r = AlertReader.read("Spent S$3.00 on card x4821 at TOAST BOX", "x", listOf(p))!!
        assertEquals("food", r.categoryId)
        val s = ledger.ingest(base, r, at(2026, 12, 1), "", "", ::id).store
        assertEquals("food", s.txs[0].categoryId)
    }

    @Test fun untick() {
        val m = PlannedMove("m1", "uob", "ibkr", 150000, 5)
        var s = ledger.tick(base.copy(plan = listOf(m)), m, at(2026, 12, 5), "t1")
        s = ledger.untick(s, "t1")
        assertTrue(s.txs.isEmpty())
        s = ledger.ingest(base.copy(plan = listOf(m)), Reading(150000, Direction.MOVED_OUT, "", "4821", "p"), at(2026, 12, 5), "From an alert", "", ::id).store
        s = ledger.untick(s, s.txs[0].id)
        assertEquals(1, s.txs.size)
        assertFalse(ledger.planStatus(s, YearMonth.of(2026, 12))[0].done)
    }

    @Test fun flowLinksAndPace() {
        val txs = listOf(
            Tx("a", TxKind.INCOME, 600000, at(2026, 12, 1), "uob", merchant = "Salary"),
            Tx("b", TxKind.TRANSFER, 150000, at(2026, 12, 2), "uob", "ocbc"),
            Tx("c", TxKind.TRANSFER, 50000, at(2026, 12, 3), "uob", "ocbc"),
            Tx("d", TxKind.SPEND, 1000, at(2026, 12, 3), "ocbc", merchant = "Ya Kun"),
            Tx("e", TxKind.SPEND, 2000, at(2026, 12, 20), "ocbc", merchant = "Shop"),
            Tx("f", TxKind.SPEND, 9999, at(2026, 11, 20), "ocbc", merchant = "Old"),
        )
        val s = base.copy(txs = txs)
        val links = ledger.flowLinks(s, YearMonth.of(2026, 12)).associate { (it.from to it.to) to it.amount }
        assertEquals(600000L, links["in:Salary" to "acc:uob"])
        assertEquals(200000L, links["acc:uob" to "acc:ocbc"])
        assertEquals(3000L, links["acc:ocbc" to "spend"])
        assertEquals(3, links.size)
        assertEquals(1000L, ledger.spentByDay(s, YearMonth.of(2026, 12), 3))
        assertEquals(3000L, ledger.spentByDay(s, YearMonth.of(2026, 12), 40))
    }

    @Test fun teachShopAtEnd() {
        val text = "Spent S$6.80 on card x4821 at YA KUN"
        val t = AlertReader.tokens(text)
        val p = AlertReader.teach("p", "", text, 1..1, 6..7, 4..4, Direction.SPENT, null, 0)!!
        val r = AlertReader.read("Spent S$12.00 on card x4821 at OLD CHANG KEE BEDOK", "x", listOf(p))!!
        assertEquals(1200L, r.amount)
        assertEquals("OLD CHANG KEE BEDOK", r.merchant)
        assertEquals(t.size, 8)
    }

    @Test fun teachRejectsOverlap() {
        val text = "Spent S$6.80 at SHOP"
        assertNull(AlertReader.teach("p", "", text, 1..1, 1..3, null, Direction.SPENT, null, 0))
    }

    @Test fun guess() {
        val g = AlertReader.guess("Card ending 4821: SGD 12.30 spent at GRAB* RIDES on 31 Dec. Not you? Call us.")!!
        assertEquals(1230L, g.amount)
        assertEquals(Direction.SPENT, g.direction)
        assertEquals("4821", g.last4)
        assertEquals("GRAB* RIDES", g.merchant)
        val r = AlertReader.guess("You have received SGD 800.00 via FAST into your account ending 0917.")!!
        assertEquals(Direction.RECEIVED, r.direction)
        assertEquals("0917", r.last4)
        assertNull(AlertReader.guess("Your OTP is 123456"))
    }

    @Test fun balancesAndUntracked() {
        var s = base.copy(txs = listOf(Tx(id(), TxKind.OPENING, 100000, at(2026, 12, 1), "uob")))
        s = ledger.ingest(s, Reading(4590, Direction.SPENT, "Singtel", "4821", "p"), at(2026, 12, 3), "", "", ::id).store
        assertEquals(95410L, ledger.balance(s, "uob"))
        s = ledger.setRealBalance(s, "uob", 95500, at(2026, 12, 4), id())
        assertEquals(95500L, ledger.balance(s, "uob"))
        val p = ledger.period(YearMonth.of(2026, 12))
        assertEquals(4590L, ledger.spent(s, p))
        assertEquals(90L, ledger.overview(s, YearMonth.of(2026, 12)).untracked)
    }

    @Test fun duplicateAlertsMerge() {
        var s = base
        s = ledger.ingest(s, Reading(1450, Direction.SPENT, "Grab", "0917", "p"), at(2026, 12, 31, 7, 40), "", "", ::id).store
        val r = ledger.ingest(s, Reading(1450, Direction.SPENT, "", "0917", "p"), at(2026, 12, 31, 7, 43), "", "", ::id)
        assertEquals(1, r.store.txs.size)
        val later = ledger.ingest(s, Reading(1450, Direction.SPENT, "", "0917", "p"), at(2026, 12, 31, 9, 0), "", "", ::id)
        assertEquals(2, later.store.txs.size)
    }

    @Test fun transfersMatchBothSides() {
        var s = base
        s = ledger.ingest(s, Reading(50000, Direction.MOVED_OUT, "", "4821", "p"), at(2026, 12, 2), "", "", ::id).store
        assertEquals(1, ledger.needsYou(s, at(2026, 12, 2)).count { it.kind == NeedKind.UNKNOWN_SIDE })
        s = ledger.ingest(s, Reading(50000, Direction.RECEIVED, "", "0917", "p"), at(2026, 12, 2, 13), "", "", ::id).store
        assertEquals(1, s.txs.size)
        assertEquals("ocbc", s.txs[0].toAccountId)
        assertEquals(0L, ledger.spent(s, ledger.period(YearMonth.of(2026, 12))))
        assertEquals(0, ledger.needsYou(s, at(2026, 12, 2)).count { it.kind == NeedKind.UNKNOWN_SIDE })
    }

    @Test fun plannedMoves() {
        val m = PlannedMove("m1", "uob", "ibkr", 150000, 5, "Monthly IBKR buy")
        var s = base.copy(plan = listOf(m))
        assertFalse(ledger.planStatus(s, YearMonth.of(2026, 12))[0].done)
        s = ledger.ingest(s, Reading(150000, Direction.MOVED_OUT, "", "4821", "p"), at(2026, 12, 5), "", "", ::id).store
        assertTrue(ledger.planStatus(s, YearMonth.of(2026, 12))[0].done)
        assertEquals("ibkr", s.txs[0].toAccountId)
        // Next month it is open again, and a tick by hand closes it.
        assertFalse(ledger.planStatus(s, YearMonth.of(2027, 1))[0].done)
        s = ledger.tick(s, m, at(2027, 1, 5), id())
        assertTrue(ledger.planStatus(s, YearMonth.of(2027, 1))[0].done)
    }

    @Test fun salaryPlan() {
        val m = PlannedMove("sal", null, "uob", 600000, 25, "Salary")
        var s = base.copy(plan = listOf(m))
        s = ledger.ingest(s, Reading(600000, Direction.RECEIVED, "", "4821", "p"), at(2026, 12, 25), "", "", ::id).store
        assertEquals(TxKind.INCOME, s.txs[0].kind)
        assertTrue(ledger.planStatus(s, YearMonth.of(2026, 12))[0].done)
    }

    @Test fun repeatsMonthlyYearlyAndMerge() {
        val monthly = Repeat("r1", "Singtel", 4590, Frequency.MONTHLY, 31, accountId = "uob", categoryId = "bills", amountCanChange = true)
        val yearly = Repeat("r2", "Life insurance", 186000, Frequency.YEARLY, 14, 3, "uob", "bills")
        var s = base.copy(repeats = listOf(monthly, yearly))
        // February: the 31st falls on the 28th.
        var (s2, added) = ledger.runRepeats(s, at(2027, 2, 28, 10), ::id)
        assertEquals(listOf("Singtel"), added.map { it.merchant })
        assertEquals(28, ledger.date(added[0].time).dayOfMonth)
        // Running again the same day adds nothing.
        assertTrue(ledger.runRepeats(s2, at(2027, 2, 28, 20), ::id).second.isEmpty())
        val (s3, added3) = ledger.runRepeats(s2, at(2027, 3, 14, 10), ::id)
        assertEquals(listOf("Life insurance"), added3.map { it.merchant })
        assertEquals(1, ledger.needsYou(s3, at(2027, 3, 14)).count { it.kind == NeedKind.CHECK_AMOUNT })
        // The bank alert for the Singtel bill merges into the repeat entry with its real amount.
        val merged = ledger.ingest(s2, Reading(4790, Direction.SPENT, "SINGTEL BILL", "4821", "p"), at(2027, 3, 1), "", "", ::id)
        assertEquals(s2.txs.size, merged.store.txs.size)
        val tx = merged.store.txs.first { it.repeatId == "r1" }
        assertEquals(4790L, tx.amount)
        assertFalse(tx.checkAmount)
        s = s3
        assertEquals(LocalDateTime.of(2027, 3, 31, 0, 0).toLocalDate(), ledger.nextDue(monthly.copy(lastAdded = "2027-02"), at(2027, 3, 14)))
        assertEquals(2028, ledger.nextDue(s.repeats.first { it.id == "r2" }, at(2027, 3, 14)).year)
    }

    @Test fun newRepeatAfterItsDayStartsNextPeriod() {
        val r = ledger.newRepeat(Repeat("r", "Spotify", 1198, Frequency.MONTHLY, 5, accountId = "uob", categoryId = "fun"), at(2026, 12, 20))
        assertEquals("2026-12", r.lastAdded)
        assertTrue(ledger.runRepeats(base.copy(repeats = listOf(r)), at(2026, 12, 20), ::id).second.isEmpty())
    }

    @Test fun wrongAccountAndLimit() {
        var s = base
        s = ledger.ingest(s, Reading(680, Direction.SPENT, "Ya Kun", "4821", "p"), at(2026, 12, 31), "", "", ::id).store
        s = s.replace(s.txs[0].copy(categoryId = "food"))
        assertTrue(ledger.needsYou(s, at(2026, 12, 31)).any { it.kind == NeedKind.WRONG_ACCOUNT })
        s = s.replace(s.txs[0].copy(wrongAccountOk = true))
        assertFalse(ledger.needsYou(s, at(2026, 12, 31)).any { it.kind == NeedKind.WRONG_ACCOUNT })
        s = ledger.ingest(s, Reading(72500, Direction.SPENT, "Shop", "0917", "p"), at(2026, 12, 30), "", "", ::id).store
        assertTrue(ledger.needsYou(s, at(2026, 12, 31)).any { it.kind == NeedKind.LIMIT })
    }

    @Test fun categoryFixIsLearned() {
        var s = base
        s = ledger.ingest(s, Reading(680, Direction.SPENT, "YA KUN KAYA", "0917", "p"), at(2026, 12, 1), "", "", ::id).store
        s = s.replace(s.txs[0].copy(categoryId = "food"))
        s = ledger.ingest(s, Reading(720, Direction.SPENT, "Ya Kun Kaya", "0917", "p"), at(2026, 12, 2), "", "", ::id).store
        assertEquals("food", s.txs[1].categoryId)
    }

    @Test fun deleteCategoryMerges() {
        var s = base.copy(txs = listOf(Tx("t", TxKind.SPEND, 100, 0, "uob", categoryId = "fun")))
        s = ledger.deleteCategory(s, "fun", "other")
        assertEquals("other", s.txs[0].categoryId)
        assertTrue(s.categories.none { it.id == "fun" })
    }

    @Test fun goals() {
        val g = Goal("g", "SRS cap", "ibkr", 1530000, GoalKind.YEARLY_CAP)
        var s = base.copy(goals = listOf(g))
        s = ledger.tick(s, PlannedMove("m", "uob", "ibkr", 127500, 1), at(2026, 6, 1), id())
        s = ledger.tick(s, PlannedMove("m", "uob", "ibkr", 127500, 1), at(2025, 6, 1), id())
        assertEquals(127500L, ledger.goalProgress(s, g, at(2026, 12, 31)))
    }

    @Test fun csv() {
        val s = base.copy(txs = listOf(Tx("t", TxKind.SPEND, 680, at(2026, 12, 31, 8, 12), "uob", merchant = "Ya Kun, Bedok", categoryId = "food")))
        val text = ledger.csv(s, null)
        assertTrue(text.contains("2026-12-31 08:12,spend,6.80,UOB One,,\"Ya Kun, Bedok\",Food,,SGD,"))
    }

    // ---- Currencies ----

    private val rates = mapOf("USD" to 1.348, "VND" to 0.00005006, "JPY" to 0.008016)

    @Test fun crossRateGoesThroughSgd() {
        // VND to USD comes from the two SGD rates.
        val r = Currencies.rate(rates, "VND", "USD")!!
        assertEquals(0.00005006 / 1.348, r, 1e-12)
        assertEquals(92841L, Currencies.convert(rates, 2_500_000_000L, "VND", "USD"))
        assertEquals(134800L, Currencies.convert(rates, 100_000L, "USD", "SGD"))
        assertNull(Currencies.convert(rates, 100, "TWD", "SGD"))
    }

    @Test fun frankfurterRowsAreFlipped() {
        // Base SGD rows give units per 1 SGD; Purrse keeps SGD per unit.
        val m = Currencies.fromRows(listOf("USD" to 0.7418, "EUR" to 0.68, "SGD" to 1.0))
        assertEquals(1 / 0.7418, m["USD"]!!, 1e-9)
        assertNull(m["EUR"])
        assertNull(m["SGD"])
    }

    @Test fun moneyFormatsEachCurrency() {
        assertEquals("US$1,234.50", Money.format(123450, "USD"))
        assertEquals("₫25,000,000", Money.format(2_500_000_000L, "VND"))
        assertEquals("¥1,200", Money.format(120_000, "JPY"))
        assertEquals("S$6.80", Money.format(680, "SGD"))
    }

    @Test fun transferBetweenCurrenciesUsesAmountReceived() {
        val usd = ibkr.copy(currency = "USD")
        val s = base.copy(
            accounts = listOf(card, ocbc, usd), settings = Settings(rates = rates),
            txs = listOf(
                Tx("o", TxKind.OPENING, 500_000, 0, "uob"),
                Tx("t", TxKind.TRANSFER, 100_000, 1, "uob", "ibkr", toAmount = 74_000),
            ),
        )
        assertEquals(400_000L, ledger.balance(s, "uob"))
        assertEquals(74_000L, ledger.balance(s, "ibkr"))
        // S$4,000 plus US$740 at S$1.348.
        assertEquals(400_000L + 99_752L, ledger.total(s))
    }

    @Test fun spendingInOtherCurrenciesCountsInSgd() {
        val usd = ibkr.copy(currency = "USD")
        val p = ledger.period(YearMonth.of(2026, 12))
        val s = base.copy(
            accounts = listOf(card, ocbc, usd), settings = Settings(rates = rates),
            txs = listOf(
                Tx("a", TxKind.SPEND, 1_000, at(2026, 12, 2), "uob", categoryId = "food"),
                Tx("b", TxKind.SPEND, 1_000, at(2026, 12, 3), "ibkr", categoryId = "food"),
            ),
        )
        assertEquals(1_000L + 1_348L, ledger.spent(s, p))
        assertEquals(1_000L, ledger.spent(s, p, "ibkr"))
        assertEquals(2_348L, ledger.byCategory(s, p).first().second)
    }

    @Test fun foreignCurrencyIsNamed() {
        assertEquals("JPY", Currencies.named("A transaction of JPY 3,500 was made"))
        assertEquals("USD", Currencies.named("Spent US$12.50 at Amazon"))
        assertEquals("USD", Currencies.named("12.50 USD at Amazon"))
        assertNull(Currencies.named("Card ending 1234 used at 7:40"))
    }

    @Test fun foreignGuessKeepsItsCurrency() {
        val g = AlertReader.guess("A transaction of JPY 3,500 was made with your card ending 4821 at ICHIRAN.")!!
        assertEquals("JPY", g.currency)
        assertEquals(350_000L, g.amount)
    }

    @Test fun taughtChargedAmountIsEstimatedInSgd() {
        val text = "A transaction of JPY 3,500 was made with your card ending 4821 at ICHIRAN SHIBUYA."
        val toks = AlertReader.tokens(AlertReader.normalize(text))
        val chg = toks.indexOf("JPY")..toks.indexOf("3,500")
        val card = toks.indexOf("4821")..toks.indexOf("4821")
        val shop = toks.indexOf("ICHIRAN")..toks.lastIndex
        val p = AlertReader.teach("p1", "", text, null, shop, card, Direction.SPENT, null, 0, charged = chg)!!
        val s = base.copy(patterns = listOf(p), settings = base.settings.copy(rates = mapOf("JPY" to 0.008412)),
            accounts = listOf(card0Fee(325), ocbc, ibkr))
        val r = AlertReader.read("A transaction of JPY 280 was made with your card ending 4821 at TOKYO METRO.", "", s.patterns)!!
        assertEquals(28_000L, r.chargedAmount)
        assertEquals("JPY", r.chargedCurrency)
        val tx = ledger.ingest(s, r, 0, "test", "", { "t1" }).store.txs.single()
        // 280 yen x 0.008412 = S$2.355, plus 3.25% = S$2.43.
        assertEquals(243L, tx.amount)
        assertEquals(28_000L, tx.chargedAmount)
        assertTrue(tx.estimated)
    }

    private fun card0Fee(bps: Int) = card.copy(foreignFeeBps = bps)
}
