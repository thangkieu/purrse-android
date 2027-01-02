package com.thangkieu.purrse.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thangkieu.purrse.R
import java.io.File
import kotlin.math.max

/**
 * One icon of Purrse's icon set. Any account or category can use any of them.
 * A picture icon has [res]. A bank icon is its short name on a coloured tile, drawn by the app, with no logo.
 */
/** [flat] pictures have no tile of their own, so Purrse draws them on a soft tile in the item's colour. */
data class SetIcon(val name: String, val label: String, val res: Int? = null, val short: String? = null, val bg: Long = 0xFF0F766E, val fg: Long = 0xFFFFFFFF, val flat: Boolean = false) {
    /** Which Icons Store set it belongs to. */
    val pack: String get() = when { short != null -> "banks"; name.endsWith("_festive") -> "festive"; else -> "lines" }
}

/** A set in the Icons Store. All sets ship inside Purrse, so adding one needs no internet. */
data class IconPack(val id: String, val name: String, val about: String, val builtIn: Boolean)

/**
 * Purrse's icon set. To add a picture, put a square PNG in res/drawable-nodpi named ic_set_<name>.png and add a line here.
 * Banks are short names on tiles in a colour people link with the bank, so no bank's logo is used.
 */
object IconSet {
    val all = listOf(
        SetIcon("dbs", "DBS", short = "DBS", bg = 0xFFD7261E),
        SetIcon("posb", "POSB", short = "POSB", bg = 0xFF1F4FA3),
        SetIcon("uob", "UOB", short = "UOB", bg = 0xFF1B3A8C),
        SetIcon("ocbc", "OCBC", short = "OCBC", bg = 0xFFC8232B),
        SetIcon("sc", "Standard Chartered", short = "SCB", bg = 0xFF0F7B5F),
        SetIcon("hsbc", "HSBC", short = "HSBC", bg = 0xFFA3001B),
        SetIcon("citi", "Citi", short = "Citi", bg = 0xFF0A62B0),
        SetIcon("maybank", "Maybank", short = "Maybank", bg = 0xFFF2C200, fg = 0xFF1C1B19),
        SetIcon("trust", "Trust", short = "Trust", bg = 0xFF4B3FA8),
        SetIcon("maribank", "MariBank", short = "Mari", bg = 0xFFEE6A1F),
        SetIcon("gxs", "GXS", short = "GXS", bg = 0xFF6C3FB8),
        SetIcon("cimb", "CIMB", short = "CIMB", bg = 0xFF9E1B32),
        SetIcon("rhb", "RHB", short = "RHB", bg = 0xFF0067B1),
        SetIcon("boc", "Bank of China", short = "BOC", bg = 0xFFA71E22),
        SetIcon("icbc", "ICBC", short = "ICBC", bg = 0xFFC4161C),
        SetIcon("sbi", "SBI", short = "SBI", bg = 0xFF1A8BCB),
        SetIcon("hlb", "HLB", short = "HLB", bg = 0xFF0E3A83),
        SetIcon("ibkr", "IBKR", short = "IBKR", bg = 0xFFC8102E),
        SetIcon("srs", "SRS", short = "SRS", bg = 0xFF0F766E),
        SetIcon("food", "Food", R.drawable.ic_set_food, flat = true),
        SetIcon("groceries", "Groceries", R.drawable.ic_set_groceries, flat = true),
        SetIcon("coffee", "Coffee and drinks", R.drawable.ic_set_coffee, flat = true),
        SetIcon("transport", "Transport", R.drawable.ic_set_transport, flat = true),
        SetIcon("taxi", "Taxi and rides", R.drawable.ic_set_taxi, flat = true),
        SetIcon("shopping", "Shopping", R.drawable.ic_set_shopping, flat = true),
        SetIcon("bills", "Bills", R.drawable.ic_set_bills, flat = true),
        SetIcon("phone", "Phone and internet", R.drawable.ic_set_phone, flat = true),
        SetIcon("subscriptions", "Subscriptions", R.drawable.ic_set_subscriptions, flat = true),
        SetIcon("home", "Home", R.drawable.ic_set_home, flat = true),
        SetIcon("health", "Health", R.drawable.ic_set_health, flat = true),
        SetIcon("fitness", "Fitness", R.drawable.ic_set_fitness, flat = true),
        SetIcon("beauty", "Beauty and care", R.drawable.ic_set_beauty, flat = true),
        SetIcon("fun", "Fun", R.drawable.ic_set_fun, flat = true),
        SetIcon("travel", "Travel", R.drawable.ic_set_travel, flat = true),
        SetIcon("learning", "Learning", R.drawable.ic_set_learning, flat = true),
        SetIcon("kids", "Kids", R.drawable.ic_set_kids, flat = true),
        SetIcon("pets", "Pets", R.drawable.ic_set_pets, flat = true),
        SetIcon("gifts", "Gifts", R.drawable.ic_set_gifts, flat = true),
        SetIcon("other", "Other", R.drawable.ic_set_other, flat = true),
        // A Lunar New Year version of each, in red and gold, for anyone who wants a festive look.
        SetIcon("food_festive", "Food (festive)", R.drawable.ic_set_food_festive, flat = true),
        SetIcon("groceries_festive", "Groceries (festive)", R.drawable.ic_set_groceries_festive, flat = true),
        SetIcon("coffee_festive", "Coffee and drinks (festive)", R.drawable.ic_set_coffee_festive, flat = true),
        SetIcon("transport_festive", "Transport (festive)", R.drawable.ic_set_transport_festive, flat = true),
        SetIcon("taxi_festive", "Taxi and rides (festive)", R.drawable.ic_set_taxi_festive, flat = true),
        SetIcon("shopping_festive", "Shopping (festive)", R.drawable.ic_set_shopping_festive, flat = true),
        SetIcon("bills_festive", "Bills (festive)", R.drawable.ic_set_bills_festive, flat = true),
        SetIcon("phone_festive", "Phone and internet (festive)", R.drawable.ic_set_phone_festive, flat = true),
        SetIcon("subscriptions_festive", "Subscriptions (festive)", R.drawable.ic_set_subscriptions_festive, flat = true),
        SetIcon("home_festive", "Home (festive)", R.drawable.ic_set_home_festive, flat = true),
        SetIcon("health_festive", "Health (festive)", R.drawable.ic_set_health_festive, flat = true),
        SetIcon("fitness_festive", "Fitness (festive)", R.drawable.ic_set_fitness_festive, flat = true),
        SetIcon("beauty_festive", "Beauty and care (festive)", R.drawable.ic_set_beauty_festive, flat = true),
        SetIcon("fun_festive", "Fun (festive)", R.drawable.ic_set_fun_festive, flat = true),
        SetIcon("travel_festive", "Travel (festive)", R.drawable.ic_set_travel_festive, flat = true),
        SetIcon("learning_festive", "Learning (festive)", R.drawable.ic_set_learning_festive, flat = true),
        SetIcon("kids_festive", "Kids (festive)", R.drawable.ic_set_kids_festive, flat = true),
        SetIcon("pets_festive", "Pets (festive)", R.drawable.ic_set_pets_festive, flat = true),
        SetIcon("gifts_festive", "Gifts (festive)", R.drawable.ic_set_gifts_festive, flat = true),
        SetIcon("other_festive", "Other (festive)", R.drawable.ic_set_other_festive, flat = true),
    )

    // UOB TMRW was an app, not a bank; accounts that picked it get the UOB tile.
    val packs = listOf(
        IconPack("banks", "Bank letters", "Short names on each bank's colour", builtIn = true),
        IconPack("lines", "Line icons", "Everyday categories", builtIn = true),
        IconPack("festive", "Lunar New Year", "Red and gold versions of the line icons", builtIn = false),
    )

    fun inPack(id: String) = all.filter { it.pack == id }

    // Car and Savings were older tiled pictures: categories that picked them get the closest picture in the set.
    private val renamed = mapOf("uob_tmrw" to "uob", "car" to "taxi", "savings" to "other")
    fun find(icon: String?): SetIcon? = icon?.removePrefix("set:")?.let { n -> (renamed[n] ?: n).let { m -> all.firstOrNull { it.name == m } } }
}

/** Pictures the user picked for icons, kept in files/icons. */
object IconFiles {
    fun dir(context: Context) = File(context.filesDir, "icons").apply { mkdirs() }

    fun file(context: Context, icon: String?): File? =
        icon?.takeIf { it.startsWith("photo:") }?.let { File(dir(context), it.removePrefix("photo:")) }?.takeIf { it.exists() }

    /** Copies a picked picture as a 256 px square PNG. Returns the icon value, or null if it can't be read. */
    fun import(context: Context, uri: Uri, name: String): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 512) sample *= 2
        val full = context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }!!
        val side = minOf(full.width, full.height)
        val square = Bitmap.createBitmap(full, (full.width - side) / 2, (full.height - side) / 2, side, side)
        val small = Bitmap.createScaledBitmap(square, 256, 256, true)
        val fileName = "$name-${System.currentTimeMillis()}.png"
        File(dir(context), fileName).outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
        "photo:$fileName"
    }.getOrNull()
}

/**
 * The icon of an account or category: a set icon, the user's picture, or its first letter on its colour.
 */
@Composable
fun ItemIcon(icon: String?, name: String, color: Color, size: Dp = 40.dp) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(size * 0.3f)
    val set = IconSet.find(icon)
    val photo = remember(icon) { IconFiles.file(context, icon)?.let { f -> runCatching { BitmapFactory.decodeFile(f.path)?.asImageBitmap() }.getOrNull() } }
    when {
        set?.res != null && set.flat -> Box(Modifier.size(size).clip(shape).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Image(painterResource(set.res), null, Modifier.size(size * 0.62f), contentScale = ContentScale.Fit)
        }
        set?.res != null -> Box(Modifier.size(size).clip(shape)) {
            // Drawn whole, so the words on the icon aren't cut off at the edges.
            Image(painterResource(set.res), null, Modifier.size(size), contentScale = ContentScale.Fit)
        }
        set?.short != null -> Box(Modifier.size(size).clip(shape).background(Color(set.bg)), contentAlignment = Alignment.Center) {
            // Longer names get a smaller size so they fit on one line.
            val scale = when (set.short.length) { 1, 2, 3 -> 0.34f; 4 -> 0.3f; 5 -> 0.25f; 6 -> 0.22f; else -> 0.19f }
            Text(
                set.short, color = Color(set.fg), maxLines = 1, softWrap = false,
                fontSize = (size.value * scale).sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        photo != null -> Image(photo, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
        else -> Box(Modifier.size(size).clip(shape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Text(
                name.trim().take(2).uppercase().ifEmpty { "·" }, color = color, fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp, style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
