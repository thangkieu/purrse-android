package com.thangkieu.purrse.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.thangkieu.purrse.MainActivity
import com.thangkieu.purrse.R
import com.thangkieu.purrse.core.Currencies
import com.thangkieu.purrse.core.Money
import com.thangkieu.purrse.core.format
import com.thangkieu.purrse.core.short
import com.thangkieu.purrse.core.Store
import com.thangkieu.purrse.data.Covers
import com.thangkieu.purrse.data.Repo
import com.thangkieu.purrse.ui.IconFiles
import com.thangkieu.purrse.ui.IconSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Purrse's home screen widgets. They are drawn from the data on the phone, when it changes and when a widget is added.
 * The accounts total and balances follow the eye button in the app, so hidden balances stay hidden on the home screen.
 */
object Widgets {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val RED = 0xFFC62828.toInt()
    private val GREEN = 0xFF2E7D32.toInt()
    private val INK = 0xFF1C1B19.toInt()

    /** Redraws every widget whenever the data changes, a second after the last change. */
    @OptIn(FlowPreview::class)
    fun follow(context: Context) {
        val app = context.applicationContext
        scope.launch { Repo.get(app).store.debounce(1000).distinctUntilChanged().collect { refresh(app) } }
    }

    fun refreshAsync(context: Context, done: () -> Unit = {}) {
        val app = context.applicationContext
        scope.launch { try { refresh(app) } finally { done() } }
    }

    suspend fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val s = Repo.get(context).store.value
        fun ids(c: Class<*>) = manager.getAppWidgetIds(ComponentName(context, c))
        ids(CoverWidget::class.java).takeIf { it.isNotEmpty() }?.let { manager.updateAppWidget(it, cover(context, s)) }
        ids(SpentWidget::class.java).takeIf { it.isNotEmpty() }?.let { manager.updateAppWidget(it, spent(context, s)) }
        ids(AlertsWidget::class.java).takeIf { it.isNotEmpty() }?.let { manager.updateAppWidget(it, alerts(context, s)) }
        ids(AccountsWidget::class.java).takeIf { it.isNotEmpty() }?.let { manager.updateAppWidget(it, accounts(context, s)) }
        ids(LimitsWidget::class.java).takeIf { it.isNotEmpty() }?.let { manager.updateAppWidget(it, limits(context, s)) }
    }

    private fun open(context: Context, code: Int, extra: String? = null): PendingIntent {
        val i = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (extra != null) i.putExtra(extra, "widget")
        return PendingIntent.getActivity(context, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun month(ym: YearMonth) = ym.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))

    private suspend fun cover(context: Context, s: Store): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_cover)
        val l = Repo.get(context).ledger
        val ym = YearMonth.now()
        val p = l.period(ym)
        val hide = s.settings.hideBalances
        v.setTextViewText(R.id.w_label, "Across all accounts · ${month(ym)}")
        v.setTextViewText(R.id.w_total, if (hide) masked() else Money.format(l.total(s)))
        v.setTextViewText(R.id.w_inout, "In ${Money.short(l.moneyIn(s, p))} · Out ${Money.short(l.spent(s, p))}")
        v.setImageViewBitmap(R.id.w_picture, coverPicture(context, s))
        v.setOnClickPendingIntent(R.id.w_root, open(context, 1))
        v.setOnClickPendingIntent(R.id.w_add, open(context, 2, MainActivity.OPEN_ADD))
        return v
    }

    /** The cover now showing in the app, cropped wide and tinted dark at the bottom so the words read. */
    private suspend fun coverPicture(context: Context, s: Store): Bitmap {
        val w = 800; val h = 360
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val covers = Covers.get(context)
        val id = runCatching { covers.store.state.first().showing?.id }.getOrNull()
        val photo = id?.let { runCatching { decode(covers.files.still(it).path, w) }.getOrNull() }
        if (photo != null) {
            // Centre-crop to the widget's shape, 40% down like the app's cover.
            val scale = maxOf(w.toFloat() / photo.width, h.toFloat() / photo.height)
            val dw = photo.width * scale; val dh = photo.height * scale
            val left = (w - dw) / 2f; val top = ((h - dh) * 0.4f)
            c.drawBitmap(photo, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val accent = runCatching { android.graphics.Color.parseColor(s.settings.accent) }.getOrDefault(0xFF0F766E.toInt())
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF9FDAFD.toInt(), accent, Shader.TileMode.CLAMP) })
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0x26000000, 0xC000201C.toInt(), Shader.TileMode.CLAMP) })
        return rounded(out, 24f * w / 360f)
    }

    private fun decode(path: String, wantWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= wantWidth) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun rounded(b: Bitmap, r: Float): Bitmap {
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawRoundRect(RectF(0f, 0f, b.width.toFloat(), b.height.toFloat()), r, r, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(b, 0f, 0f, p)
        return out
    }

    private fun spent(context: Context, s: Store): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_spent)
        val l = Repo.get(context).ledger
        val ym = YearMonth.now()
        val now = l.spent(s, l.period(ym))
        val day = LocalDate.now().dayOfMonth
        val before = l.spentByDay(s, ym.minusMonths(1), day)
        v.setTextViewText(R.id.w_label, "Spent in ${month(ym)}")
        v.setTextViewText(R.id.w_total, Money.format(now))
        v.setTextViewText(R.id.w_sub, when {
            before == 0L -> "Nothing to compare with last month yet"
            now < before -> "${Money.short(before - now)} less than ${month(ym.minusMonths(1))} so far"
            now > before -> "${Money.short(now - before)} more than ${month(ym.minusMonths(1))} so far"
            else -> "The same as ${month(ym.minusMonths(1))} so far"
        })
        v.setOnClickPendingIntent(R.id.w_root, open(context, 3))
        return v
    }

    private fun alerts(context: Context, s: Store): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_alerts)
        val n = s.inbox.size
        v.setTextViewText(R.id.w_label, when (n) { 0 -> "No alerts to check"; 1 -> "1 alert to check"; else -> "$n alerts to check" })
        v.setTextViewText(R.id.w_sub, if (n == 0) "Purrse read every bank alert so far." else "Tap to teach Purrse the amount and the shop.")
        v.setOnClickPendingIntent(R.id.w_root, open(context, 4, MainActivity.OPEN_INBOX))
        v.setOnClickPendingIntent(R.id.w_add, open(context, 5, MainActivity.OPEN_ADD))
        return v
    }

    private val rowIds = listOf(
        listOf(R.id.w_row0, R.id.w_icon0, R.id.w_name0, R.id.w_value0),
        listOf(R.id.w_row1, R.id.w_icon1, R.id.w_name1, R.id.w_value1),
        listOf(R.id.w_row2, R.id.w_icon2, R.id.w_name2, R.id.w_value2),
        listOf(R.id.w_row3, R.id.w_icon3, R.id.w_name3, R.id.w_value3),
    )

    private fun accounts(context: Context, s: Store): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_accounts)
        val l = Repo.get(context).ledger
        val list = s.accounts.sortedBy { it.order }.take(4)
        v.setTextViewText(R.id.w_label, "Accounts")
        v.setTextViewText(R.id.w_sub, if (s.settings.hideBalances) "Balances hidden" else "")
        v.setViewVisibility(R.id.w_empty, if (list.isEmpty()) View.VISIBLE else View.GONE)
        v.setTextViewText(R.id.w_empty, "Add your accounts in Purrse.")
        rowIds.forEachIndexed { i, r ->
            val row = r[0]; val icon = r[1]; val name = r[2]; val value = r[3]
            val a = list.getOrNull(i)
            v.setViewVisibility(row, if (a == null) View.GONE else View.VISIBLE)
            if (a != null) {
                v.setImageViewBitmap(icon, iconBitmap(context, a.icon, a.name, a.color))
                v.setTextViewText(name, a.name)
                v.setTextViewText(value, if (s.settings.hideBalances) masked(a.currency) else Money.format(l.balance(s, a.id), a.currency))
            }
        }
        v.setOnClickPendingIntent(R.id.w_root, open(context, 6))
        return v
    }

    private val limitIds = listOf(
        listOf(R.id.w_row0, R.id.w_name0, R.id.w_value0, R.id.w_bar0),
        listOf(R.id.w_row1, R.id.w_name1, R.id.w_value1, R.id.w_bar1),
        listOf(R.id.w_row2, R.id.w_name2, R.id.w_value2, R.id.w_bar2),
    )

    private fun limits(context: Context, s: Store): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_limits)
        val l = Repo.get(context).ledger
        val ym = YearMonth.now()
        val p = l.period(ym)
        val list = s.accounts.sortedBy { it.order }.filter { (it.monthlyLimit ?: 0) > 0 }.take(3)
        val left = ym.lengthOfMonth() - LocalDate.now().dayOfMonth
        v.setTextViewText(R.id.w_label, "${month(ym)} limits")
        v.setTextViewText(R.id.w_sub, if (left == 1) "1 day left" else "$left days left")
        v.setViewVisibility(R.id.w_empty, if (list.isEmpty()) View.VISIBLE else View.GONE)
        v.setTextViewText(R.id.w_empty, "Set a monthly limit on an account in Purrse to see it here.")
        limitIds.forEachIndexed { i, r ->
            val row = r[0]; val name = r[1]; val value = r[2]; val bar = r[3]
            val a = list.getOrNull(i)
            v.setViewVisibility(row, if (a == null) View.GONE else View.VISIBLE)
            if (a != null) {
                val limit = a.monthlyLimit!!
                val used = l.spent(s, p, a.id)
                val over = used > limit
                v.setTextViewText(name, a.name)
                v.setTextViewText(value, "${Money.short(used, a.currency)} of ${Money.short(limit, a.currency)}")
                v.setTextColor(value, if (over) RED else INK)
                v.setProgressBar(bar, 100, ((used * 100) / limit).coerceIn(0, 100).toInt(), false)
                if (Build.VERSION.SDK_INT >= 31) {
                    val color = if (over) RED else runCatching { android.graphics.Color.parseColor(s.settings.accent) }.getOrDefault(0xFF0F766E.toInt())
                    v.setColorStateList(bar, "setProgressTintList", ColorStateList.valueOf(color))
                    v.setColorStateList(bar, "setProgressBackgroundTintList", ColorStateList.valueOf(0xFFEEEAE3.toInt()))
                }
            }
        }
        v.setOnClickPendingIntent(R.id.w_root, open(context, 7))
        return v
    }

    private fun masked(code: String = Currencies.SGD) = "${Currencies.of(code).symbol} •••••"

    /** An account's icon as a picture, drawn the way the app draws it: a bank tile, the user's picture or letters. */
    private fun iconBitmap(context: Context, icon: String?, name: String, color: String): Bitmap {
        val size = 96
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val r = size * 0.3f
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        val set = IconSet.find(icon)
        val photo = IconFiles.file(context, icon)?.let { runCatching { BitmapFactory.decodeFile(it.path) }.getOrNull() }
        val accent = runCatching { android.graphics.Color.parseColor(color) }.getOrDefault(0xFF0F766E.toInt())
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        fun label(t: String, fg: Int, scale: Float) {
            text.color = fg; text.textSize = size * scale
            c.drawText(t, size / 2f, size / 2f - (text.descent() + text.ascent()) / 2f, text)
        }
        when {
            set?.res != null -> {
                val b = BitmapFactory.decodeResource(context.resources, set.res)
                if (b != null) return rounded(Bitmap.createScaledBitmap(b, size, size, true), r)
            }
            set?.short != null -> {
                c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = set.bg.toInt() })
                label(set.short, set.fg.toInt(), when (set.short.length) { 1, 2, 3 -> 0.34f; 4 -> 0.3f; 5 -> 0.25f; 6 -> 0.22f; else -> 0.19f })
                return out
            }
            photo != null -> return rounded(Bitmap.createScaledBitmap(photo, size, size, true), r)
        }
        c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = (accent and 0x00FFFFFF) or 0x2E000000 })
        label(name.trim().take(2).uppercase().ifEmpty { "·" }, accent, 0.36f)
        return out
    }
}

/** Base for Purrse's widgets: any update redraws them all from the data on the phone. */
abstract class PurrseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Widgets.refreshAsync(context) { pending.finish() }
    }
}

class CoverWidget : PurrseWidget()
class SpentWidget : PurrseWidget()
class AlertsWidget : PurrseWidget()
class AccountsWidget : PurrseWidget()
class LimitsWidget : PurrseWidget()
