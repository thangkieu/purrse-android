package com.thangkieu.purrse.core

import kotlinx.serialization.Serializable

// Everything Purrse keeps. Amounts are in cents (S$12.34 is 1234), times are epoch milliseconds.
// This file has no Android code, so the tests run on a computer.

@Serializable
enum class AccountType { BANK, CARD, CASH, INVEST }

@Serializable
data class Account(
    val id: String,
    val name: String,
    val type: AccountType = AccountType.BANK,
    /** What the account is for, in the user's words: "Bills", "Daily spending". */
    val job: String = "",
    /** Hex colour like "#0F766E". */
    val color: String = "#0F766E",
    /** Last four digits of its cards or account number, used to match alerts. */
    val last4: List<String> = emptyList(),
    /** For a credit card: the account that pays its bill. */
    val billFromId: String? = null,
    /** Monthly spending limit in cents, or null for none. */
    val monthlyLimit: Long? = null,
    /** Categories this account is meant for. Empty means any. */
    val meantFor: List<String> = emptyList(),
    /** False for accounts like IBKR or SRS that send no alerts: their moves are ticked by hand. */
    val sendsAlerts: Boolean = true,
    /** The bank's fee on charges in another currency, in hundredths of a percent (325 = 3.25%), or null for none. */
    val foreignFeeBps: Int? = null,
    val order: Int = 0,
    /** "set:<name>" for an icon from Purrse's icon set, "photo:<file>" for a picture the user picked, or null. */
    val icon: String? = null,
    /** The account's currency code, like "SGD" or "USD". Its amounts are in this currency. */
    val currency: String = "SGD",
)

@Serializable
data class Category(
    val id: String,
    val name: String,
    val color: String,
    val order: Int = 0,
    /** Same as [Account.icon]. */
    val icon: String? = null,
)

@Serializable
enum class TxKind {
    /** Money spent. The only kind that counts as spending. */
    SPEND,
    /** Money coming in from outside: salary, refunds. */
    INCOME,
    /** Money moving between two of the user's own accounts, card bills included. */
    TRANSFER,
    /** The gap found when the user sets a real balance: interest, cashback, fees. Never spending. */
    UNTRACKED,
    /** The balance an account started with. */
    OPENING,
}

@Serializable
data class Tx(
    val id: String,
    val kind: TxKind,
    val amount: Long,
    val time: Long,
    /** For SPEND and INCOME the account, for TRANSFER the account the money left. */
    val accountId: String?,
    /** For TRANSFER, the account the money went to. */
    val toAccountId: String? = null,
    val merchant: String = "",
    val categoryId: String? = null,
    val note: String = "",
    /** Where it came from, in words: "From a UOB alert at 8:12 AM". */
    val source: String = "",
    /** Added by a repeat whose amount can change, until the user confirms it. */
    val checkAmount: Boolean = false,
    /** The user said a payment from an account not meant for this category is fine. */
    val wrongAccountOk: Boolean = false,
    val repeatId: String? = null,
    val planId: String? = null,
    /** A bank alert has been merged into this repeat entry. */
    val alertMerged: Boolean = false,
    /** Text of the alert it was read from, if any, to show and to teach from. */
    val alertText: String = "",
    /** The user unticked it on Flows: it doesn't count toward a planned move. */
    val notPlanned: Boolean = false,
    /** For a TRANSFER between two currencies: what arrived, in the receiving account's currency. */
    val toAmount: Long? = null,
    /** A charge in another currency: what the shop charged, in hundredths of [chargedCurrency]. [amount] is what left the account. */
    val chargedAmount: Long? = null,
    val chargedCurrency: String? = null,
    /** [amount] was worked out from the exchange rate (and the card's fee), not typed or read from the bank. */
    val estimated: Boolean = false,
)

@Serializable
enum class Frequency { MONTHLY, YEARLY }

@Serializable
data class Repeat(
    val id: String,
    val name: String,
    val amount: Long,
    val frequency: Frequency = Frequency.MONTHLY,
    /** Day of the month, 1 to 31. In a shorter month 29 to 31 fall on its last day. */
    val day: Int,
    /** For YEARLY, the month 1 to 12. */
    val month: Int = 1,
    val accountId: String?,
    val categoryId: String?,
    val amountCanChange: Boolean = false,
    /** The last period it was added for: "2026-12" for monthly, "2026" for yearly. */
    val lastAdded: String? = null,
)

/** A move planned every month, like salary into UOB or UOB to IBKR. fromId null means money from outside (salary). */
@Serializable
data class PlannedMove(
    val id: String,
    val fromId: String?,
    val toId: String,
    val amount: Long,
    val day: Int,
    val label: String = "",
)

@Serializable
enum class GoalKind { YEARLY_CAP, MONTHLY_TARGET }

/** A cap or a target for money going into an account, like the SRS yearly cap. */
@Serializable
data class Goal(
    val id: String,
    val name: String,
    val accountId: String,
    val amount: Long,
    val kind: GoalKind = GoalKind.YEARLY_CAP,
)

@Serializable
enum class Direction { SPENT, RECEIVED, MOVED_OUT }

/** A wording the user taught: the alert text with the amount, shop and card turned into gaps. */
@Serializable
data class Pattern(
    val id: String,
    /** The app the alert came from, or "" for any app. */
    val app: String,
    val regex: String,
    val direction: Direction,
    /** The example the user taught it with, shown in Settings. */
    val example: String,
    /** When the alert has no card digits, the account it is for. */
    val accountId: String? = null,
    val created: Long = 0,
    /** Every alert with this wording goes in this category, when set. */
    val categoryId: String? = null,
    /** Which words of [example] were taught as the amount, shop and card, as token positions (first, last). */
    val amountSpan: List<Int>? = null,
    val shopSpan: List<Int>? = null,
    val cardSpan: List<Int>? = null,
    /** Which words were taught as the charged amount of a foreign charge, with its currency. */
    val chargedSpan: List<Int>? = null,
)

/** An alert Purrse could not read, or only guessed, waiting in the inbox. */
@Serializable
data class PendingAlert(
    val id: String,
    val app: String,
    val appLabel: String,
    val text: String,
    val time: Long,
    val guess: Guess? = null,
)

@Serializable
data class Guess(
    val amount: Long,
    val direction: Direction,
    val merchant: String = "",
    val last4: String? = null,
    /** Set when the amount is in another currency, like "JPY 3,500": then [amount] is in that currency. */
    val currency: String? = null,
)

@Serializable
data class Settings(
    val setupDone: Boolean = false,
    /** Package names of the apps whose notifications Purrse reads. */
    val alertApps: List<String> = emptyList(),
    /** Apps that posted something with an amount, so Settings can offer them. Package to label. */
    val seenApps: Map<String, String> = emptyMap(),
    val mergeMinutes: Int = 5,
    /** "light", "dark" or "system". */
    val theme: String = "light",
    /** Balances and the accounts total show as dots, for when someone can see the screen. */
    val hideBalances: Boolean = false,
    /** Icon sets added from the Icons Store; bank letters and line icons come added. */
    val iconPacks: List<String> = listOf("banks", "lines"),
    /** Accent colour, as hex. */
    val accent: String = "#0F766E",
    /** Post a notification when an alert needs checking. */
    val notifyAlerts: Boolean = true,
    /** Post a notification when Purrse writes a transaction from an alert. */
    val notifyTxs: Boolean = true,
    val lastBackup: Long? = null,
    /** SGD for one unit of each currency, from MAS through Frankfurter, or typed by the user. */
    val rates: Map<String, Double> = emptyMap(),
    /** When [rates] were last fetched. */
    val ratesAt: Long? = null,
    /** Get MAS's rates once a day. */
    val fetchRates: Boolean = true,
)

@Serializable
data class Store(
    val version: Int = 1,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = Defaults.categories,
    val txs: List<Tx> = emptyList(),
    val repeats: List<Repeat> = emptyList(),
    val plan: List<PlannedMove> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val patterns: List<Pattern> = emptyList(),
    val inbox: List<PendingAlert> = emptyList(),
    /** Needs-you items the user dismissed, by key. */
    val dismissed: List<String> = emptyList(),
    val settings: Settings = Settings(),
)

object Defaults {
    val categories = listOf(
        Category("food", "Food", "#E8875A", 0, "set:food"),
        Category("groceries", "Groceries", "#0F766E", 1, "set:groceries"),
        Category("coffee", "Coffee and drinks", "#A0673A", 2, "set:coffee"),
        Category("transport", "Transport", "#3B6FB6", 3, "set:transport"),
        Category("taxi", "Taxi and rides", "#B08A12", 4, "set:taxi"),
        Category("shopping", "Shopping", "#9B5DC1", 5, "set:shopping"),
        Category("bills", "Bills", "#7A7468", 6, "set:bills"),
        Category("phone", "Phone and internet", "#2E8FB8", 7, "set:phone"),
        Category("subscriptions", "Subscriptions", "#7A4FB5", 8, "set:subscriptions"),
        Category("home", "Home", "#B5673A", 9, "set:home"),
        Category("health", "Health", "#C0566B", 10, "set:health"),
        Category("fitness", "Fitness", "#5E8C2F", 11, "set:fitness"),
        Category("beauty", "Beauty and care", "#C2477F", 12, "set:beauty"),
        Category("fun", "Fun", "#C9920E", 13, "set:fun"),
        Category("travel", "Travel", "#1F8A8A", 14, "set:travel"),
        Category("learning", "Learning", "#3A5FB0", 15, "set:learning"),
        Category("kids", "Kids", "#D0607A", 16, "set:kids"),
        Category("pets", "Pets", "#C27A3A", 17, "set:pets"),
        Category("gifts", "Gifts", "#D2483F", 18, "set:gifts"),
        Category("other", "Other", "#8C8577", 19, "set:other"),
    )

    val colors = listOf(
        "#0F766E", "#E8875A", "#3B6FB6", "#9B5DC1", "#B08A12", "#C0566B",
        "#7A7468", "#2E8B57", "#B4461F", "#5E7CE2", "#D4A017", "#4A4A4A",
    )

    val jobs = listOf("Bills", "Daily spending", "Shopping", "Savings", "Investing", "Retirement", "Salary")
}
