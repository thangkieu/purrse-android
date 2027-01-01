package com.thangkieu.purrse.data

import com.thangkieu.purrse.core.Account
import com.thangkieu.purrse.core.AccountType
import com.thangkieu.purrse.core.Direction
import com.thangkieu.purrse.core.Pattern
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.core.Tx
import com.thangkieu.purrse.core.TxKind
import java.time.LocalDate
import java.time.ZoneId

/**
 * Sample accounts and transactions, only for the test phone in the GitHub build, so its screenshots show filled
 * screens. It is used only on a fresh install with nothing saved, so it can never touch real data.
 */
object Demo {
    fun canFill(s: Store) = !s.settings.setupDone && s.accounts.isEmpty() && s.txs.isEmpty()

    fun fill(s: Store): Store {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val first = today.withDayOfMonth(1)
        val start = first.atStartOfDay(zone).toInstant().toEpochMilli()
        val lastStart = first.minusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val hour = 3_600_000L
        val accounts = listOf(
            Account("uob", "UOB One", AccountType.BANK, "Bills", "#1B3A8C", listOf("4821"), order = 0, icon = "set:uob"),
            Account("trust", "Trust", AccountType.BANK, "Daily spending", "#2D2A6E", listOf("7730"), order = 1, icon = "set:trust"),
            Account("ocbc", "OCBC 360", AccountType.BANK, "Savings", "#C8102E", order = 2, icon = "set:ocbc"),
            Account("ibkr", "IBKR", AccountType.INVEST, "Investing", "#B4461F", sendsAlerts = false, order = 3, icon = "set:ibkr", currency = "USD"),
            Account("srs", "SRS", AccountType.INVEST, "Retirement", "#B08A12", sendsAlerts = false, order = 4, icon = "set:srs"),
        )
        var n = 0
        fun tx(kind: TxKind, amount: Long, at: Long, acc: String?, to: String? = null, shop: String = "", cat: String? = null) =
            Tx("demo${n++}", kind, amount, at, acc, to, shop, cat, source = "Sample")
        val t = start + 7 * hour
        val txs = listOf(
            tx(TxKind.OPENING, 420_000, lastStart - hour, "uob"),
            tx(TxKind.OPENING, 85_000, lastStart - hour, "trust"),
            tx(TxKind.OPENING, 1_250_000, lastStart - hour, "ocbc"),
            tx(TxKind.OPENING, 2_300_000, lastStart - hour, "ibkr"),
            tx(TxKind.OPENING, 2_400_000, lastStart - hour, "srs"),
            // Last month, on the same first day, so the comparison has something to show.
            tx(TxKind.SPEND, 4_850, lastStart + 9 * hour, "trust", shop = "NTUC FairPrice", cat = "groceries"),
            tx(TxKind.SPEND, 12_000, lastStart + 12 * hour, "trust", shop = "Din Tai Fung", cat = "food"),
            tx(TxKind.SPEND, 98_000, lastStart + 15 * hour, "uob", shop = "SP Group", cat = "bills"),
            tx(TxKind.INCOME, 600_000, lastStart + 8 * hour, "uob", shop = "Salary"),
            // This month.
            tx(TxKind.INCOME, 600_000, t, "uob", shop = "Salary"),
            tx(TxKind.TRANSFER, 160_000, t + hour, "trust", "uob", "Top up"),
            tx(TxKind.TRANSFER, 150_000, t + 2 * hour, "uob", "ibkr", "Monthly buy").copy(toAmount = 110_800),
            tx(TxKind.TRANSFER, 127_500, t + 2 * hour + 600_000, "uob", "srs", "SRS"),
            tx(TxKind.TRANSFER, 26_700, t + 3 * hour, "uob", "trust", "Top up"),
            tx(TxKind.TRANSFER, 80_000, t + 3 * hour + 600_000, "trust", "ocbc", "Savings"),
            tx(TxKind.SPEND, 72_500, t + 4 * hour, "uob", shop = "Singtel", cat = "bills"),
            tx(TxKind.SPEND, 1_860, t + 5 * hour, "trust", shop = "Kopitiam", cat = "food"),
            tx(TxKind.SPEND, 6_420, t + 6 * hour, "trust", shop = "Cold Storage", cat = "groceries"),
            tx(TxKind.SPEND, 2_350, t + 7 * hour, "trust", shop = "Grab", cat = "transport"),
            tx(TxKind.SPEND, 15_990, t + 8 * hour, "trust", shop = "Uniqlo", cat = "shopping"),
            tx(TxKind.SPEND, 3_200, t + 9 * hour, "trust", shop = "Golden Village", cat = "fun"),
        ).filter { it.time <= System.currentTimeMillis() + 24 * hour }
        val example = "Trust: You spent SGD 18.60 at KOPITIAM with card ending 7730."
        val pattern = Pattern(
            "demoP", "com.example.trustbank", "(?s).*", Direction.SPENT, example, created = start,
            amountSpan = listOf(4, 4), shopSpan = listOf(6, 6), cardSpan = listOf(10, 10),
        )
        return s.copy(
            accounts = accounts, txs = txs, patterns = listOf(pattern),
            // Sample rates until the daily update brings MAS's own.
            settings = s.settings.copy(
                setupDone = true, seenApps = mapOf("com.example.trustbank" to "Trust (sample)"),
                rates = mapOf("USD" to 1.348, "VND" to 0.00005006, "MYR" to 0.3012, "JPY" to 0.008016, "TWD" to 0.0393, "CNY" to 0.187),
            ),
        )
    }
}
