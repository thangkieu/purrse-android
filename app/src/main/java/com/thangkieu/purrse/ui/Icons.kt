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

/** One picture of Purrse's icon set. Any account or category can use any of them. */
data class SetIcon(val name: String, val label: String, val res: Int)

/**
 * Purrse's icon set. To add one, put a square PNG in res/drawable-nodpi named ic_set_<name>.png and add a line here.
 * The bank pictures are the user's own artwork.
 */
object IconSet {
    val all = listOf(
        SetIcon("dbs", "DBS", R.drawable.ic_set_dbs),
        SetIcon("posb", "POSB", R.drawable.ic_set_posb),
        SetIcon("uob", "UOB", R.drawable.ic_set_uob),
        SetIcon("uob_tmrw", "UOB TMRW", R.drawable.ic_set_uob_tmrw),
        SetIcon("ocbc", "OCBC", R.drawable.ic_set_ocbc),
        SetIcon("sc", "Standard Chartered", R.drawable.ic_set_sc),
        SetIcon("hsbc", "HSBC", R.drawable.ic_set_hsbc),
        SetIcon("citi", "Citi", R.drawable.ic_set_citi),
        SetIcon("maybank", "Maybank", R.drawable.ic_set_maybank),
        SetIcon("trust", "Trust", R.drawable.ic_set_trust),
        SetIcon("maribank", "MariBank", R.drawable.ic_set_maribank),
        SetIcon("gxs", "GXS", R.drawable.ic_set_gxs),
        SetIcon("cimb", "CIMB", R.drawable.ic_set_cimb),
        SetIcon("rhb", "RHB", R.drawable.ic_set_rhb),
        SetIcon("boc", "Bank of China", R.drawable.ic_set_boc),
        SetIcon("icbc", "ICBC", R.drawable.ic_set_icbc),
        SetIcon("sbi", "SBI", R.drawable.ic_set_sbi),
        SetIcon("hlb", "HLB", R.drawable.ic_set_hlb),
        SetIcon("ibkr", "IBKR", R.drawable.ic_set_ibkr),
        SetIcon("srs", "SRS", R.drawable.ic_set_srs),
        SetIcon("food", "Food", R.drawable.ic_set_food),
        SetIcon("groceries", "Groceries", R.drawable.ic_set_groceries),
        SetIcon("transport", "Transport", R.drawable.ic_set_transport),
        SetIcon("shopping", "Shopping", R.drawable.ic_set_shopping),
        SetIcon("bills", "Bills", R.drawable.ic_set_bills),
        SetIcon("fun", "Fun", R.drawable.ic_set_fun),
        SetIcon("health", "Health", R.drawable.ic_set_health),
        SetIcon("gifts", "Gifts", R.drawable.ic_set_gifts),
        SetIcon("home", "Home", R.drawable.ic_set_home),
        SetIcon("travel", "Travel", R.drawable.ic_set_travel),
        SetIcon("learning", "Learning", R.drawable.ic_set_learning),
        SetIcon("pets", "Pets", R.drawable.ic_set_pets),
        SetIcon("car", "Car", R.drawable.ic_set_car),
        SetIcon("savings", "Savings", R.drawable.ic_set_savings),
        SetIcon("fitness", "Fitness", R.drawable.ic_set_fitness),
        SetIcon("other", "Other", R.drawable.ic_set_other),
    )

    fun find(icon: String?): SetIcon? = icon?.removePrefix("set:")?.let { n -> all.firstOrNull { it.name == n } }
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
        set != null -> Box(Modifier.size(size).clip(shape)) {
            // The pictures have a little white at their edge, so they are drawn slightly larger than their box.
            Image(painterResource(set.res), null, Modifier.size(size).scale(1.08f), contentScale = ContentScale.Crop)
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
