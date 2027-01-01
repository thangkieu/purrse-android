package com.thangkieu.purrse.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.thangkieu.purrse.core.Currencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * MAS's daily exchange rates, through Frankfurter. This is the only thing Purrse sends over the internet:
 * one request a day naming the currencies it supports, and nothing about the user's money.
 */
object Rates {
    private const val URL_BASE = "https://api.frankfurter.dev/v2/rates"
    const val LICENCE = "https://www.mas.gov.sg/Terms-of-Use/Open-Data-Licence.aspx"
    private const val DAY = 86_400_000L

    fun schedule(context: Context) {
        val req = PeriodicWorkRequestBuilder<RatesWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("rates", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    /** Gets today's rates when they are more than 20 hours old, or always when [force]. Returns an error in words, or null. */
    suspend fun update(context: Context, force: Boolean = false): String? {
        val repo = Repo.get(context)
        val s = repo.store.value
        if (!force && (!s.settings.fetchRates || (s.settings.ratesAt ?: 0) > System.currentTimeMillis() - DAY * 5 / 6)) return null
        val got = withContext(Dispatchers.IO) { runCatching { fetch() } }
        val rates = got.getOrNull()
        if (rates.isNullOrEmpty()) return "Couldn't get new rates. Purrse keeps using the last ones."
        repo.update { st -> st.copy(settings = st.settings.copy(rates = st.settings.rates + rates, ratesAt = System.currentTimeMillis())) }
        return null
    }

    private fun fetch(): Map<String, Double> {
        val quotes = Currencies.foreign.joinToString(",") { it.code }
        val conn = URL("$URL_BASE?base=SGD&quotes=$quotes&providers=MAS").openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("User-Agent", "Purrse")
        try {
            if (conn.responseCode !in 200..299) return emptyMap()
            val text = conn.inputStream.use { it.readBytes().decodeToString() }
            // An array of {date, base, quote, rate}. Keep the newest row for each currency.
            val rows = Json.parseToJsonElement(text).jsonArray.mapNotNull { e ->
                val o = e.jsonObject
                val quote = o["quote"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val rate = o["rate"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                Triple(o["date"]?.jsonPrimitive?.content ?: "", quote.uppercase(), rate)
            }.sortedBy { it.first }.map { it.second to it.third }
            return Currencies.fromRows(rows)
        } finally {
            conn.disconnect()
        }
    }
}

class RatesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val err = Rates.update(applicationContext)
        return if (err == null) Result.success() else Result.retry()
    }
}
