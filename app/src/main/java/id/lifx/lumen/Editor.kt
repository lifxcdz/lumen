package id.lifx.lumen

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import android.graphics.ColorMatrix as AColorMatrix

data class Preset(val name: String, val b: Float, val c: Float, val s: Float, val w: Float)

val Presets = listOf(
    Preset("Asli", 0f, 1f, 1f, 0f),
    Preset("Vivid", 0.03f, 1.12f, 1.55f, 0.05f),
    Preset("Mono", 0f, 1.12f, 0f, 0f),
    Preset("Sepia", 0.02f, 1.05f, 0.30f, 0.85f),
    Preset("Dingin", 0f, 1.05f, 1.05f, -0.7f),
    Preset("Hangat", 0.02f, 1.03f, 1.1f, 0.7f),
    Preset("Pudar", 0.08f, 0.85f, 0.8f, 0.05f),
)
val Ratios = listOf<Float?>(null, 1f, 4f / 3f, 3f / 4f, 16f / 9f, 9f / 16f)
val RatioNames = listOf("Asli", "1:1", "4:3", "3:4", "16:9", "9:16")

fun colorArray(bright: Float, contrast: Float, sat: Float, warm: Float): FloatArray {
    val cm = AColorMatrix()
    cm.setSaturation(sat)
    val t = (-0.5f * contrast + 0.5f) * 255f + bright * 120f
    cm.postConcat(
        AColorMatrix(
            floatArrayOf(
                contrast * (1f + 0.2f * warm), 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast * (1f - 0.2f * warm), 0f, t,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    return cm.array
}

private fun decodeLegacy(ctx: Context, uri: Uri, max: Int): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    val s = maxOf(1, maxOf(o.outWidth, o.outHeight) / max)
    ctx.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s })
    }
} catch (e: Throwable) { null }

fun loadBitmap(ctx: Context, uri: Uri, max: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= 28) {
        try {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
                val s = maxOf(1, maxOf(info.size.width, info.size.height) / max)
                d.setTargetSampleSize(s)
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (e: Throwable) { /* lanjut ke cara cadangan */ }
    }
    return decodeLegacy(ctx, uri, max)
}

fun transformBmp(b: Bitmap, rot: Int, flip: Boolean): Bitmap {
    if (rot == 0 && !flip) return b
    val m = Matrix()
    if (flip) m.postScale(-1f, 1f)
    m.postRotate(rot * 90f)
    return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
}

/** Simpan hasil edit sebagai salinan baru di Pictures/Lumen (foto asli tidak ditimpa). */
suspend fun saveEdited(ctx: Context, uri: Uri, rot: Int, flip: Boolean, target: Float, arr: FloatArray): Uri? =
    withContext(Dispatchers.IO) {
        try {
            val src = loadBitmap(ctx, uri, 3072) ?: return@withContext null
            var b = transformBmp(src, rot, flip)
            if (target > 0f) {
                val w = b.width
                val h = b.height
                var nw = w
                var nh = h
                if (w.toFloat() / h > target) nw = (h * target).toInt() else nh = (w / target).toInt()
                b = Bitmap.createBitmap(b, (w - nw) / 2, (h - nh) / 2, nw, nh)
            }
            val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            paint.colorFilter = ColorMatrixColorFilter(AColorMatrix(arr))
            Canvas(out).drawBitmap(b, 0f, 0f, paint)

            val name = "Lumen_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Lumen")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                } else {
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lumen")
                    dir.mkdirs()
                    @Suppress("DEPRECATION")
                    put(MediaStore.Images.Media.DATA, File(dir, name).absolutePath)
                }
            }
            val u = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            ctx.contentResolver.openOutputStream(u)!!.use { out.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            if (Build.VERSION.SDK_INT >= 29) {
                val v2 = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                ctx.contentResolver.update(u, v2, null, null)
            }
            u
        } catch (e: Throwable) { null }
    }

@Composable
fun Pill(text: String, sel: Boolean, ac: Color, onClick: () -> Unit) {
    Box(
        Modifier.jellyPress(0.9f).clip(RoundedCornerShape(50)).waveTouch(90.dp)
            .background(if (sel) ac.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun Editor(m: Media, p: Prefs, onClose: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var src by remember { mutableStateOf<Bitmap?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(m.uri) {
        src = withContext(Dispatchers.IO) { loadBitmap(ctx, m.uri, 2048) }
        if (src == null) failed = true
    }

    var bright by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var sat by remember { mutableFloatStateOf(1f) }
    var warm by remember { mutableFloatStateOf(0f) }
    var preset by remember { mutableIntStateOf(0) }
    var rot by remember { mutableIntStateOf(0) }
    var flip by remember { mutableStateOf(false) }
    var ratio by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }

    val view = remember(src, rot, flip) { src?.let { transformBmp(it, rot, flip) } }
    val arr = colorArray(bright, contrast, sat, warm)
    val target = Ratios[ratio]
    val ac = p.accentColor()

    BackHandler { onClose() }

    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassButton(p, onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Batal", tint = Color.White) }
                Text("Edit", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                GlassButton(p, {
                    if (!saving && view != null) {
                        saving = true
                        scope.launch {
                            val u = saveEdited(ctx, m.uri, rot, flip, target ?: 0f, arr)
                            saving = false
                            if (u != null) {
                                Toast.makeText(ctx, "Tersimpan sebagai salinan baru", Toast.LENGTH_SHORT).show()
                                onSaved(); onClose()
                            } else Toast.makeText(ctx, "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    if (saving) Text("…", color = Color.White) else Icon(Icons.Rounded.Check, "Simpan", tint = ac)
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                val v = view
                if (v == null) {
                    Text(if (failed) "Foto ini tidak bisa dimuat untuk diedit" else "Memuat…", color = Color.White.copy(alpha = 0.7f))
                } else {
                    val t = target ?: (v.width.toFloat() / v.height)
                    val boxR = maxWidth.value / maxHeight.value
                    val w = if (boxR > t) maxHeight * t else maxWidth
                    val h = if (boxR > t) maxHeight else maxWidth / t
                    Image(
                        v.asImageBitmap(), null,
                        Modifier.size(w, h).clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(arr)),
                    )
                }
            }

            Glass(p, Modifier.fillMaxWidth().padding(10.dp).navigationBarsPadding(), radius = 28.dp) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Filter", "Sesuaikan", "Potong").forEachIndexed { i, t -> Pill(t, tab == i, ac) { tab = i } }
                    }
                    Spacer(Modifier.height(12.dp))
                    when (tab) {
                        0 -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Presets.forEachIndexed { i, pr ->
                                Pill(pr.name, preset == i, ac) { preset = i; bright = pr.b; contrast = pr.c; sat = pr.s; warm = pr.w }
                            }
                        }
                        1 -> Column {
                            SliderRow("Kecerahan", "${(bright * 100).toInt()}", bright, -1f..1f, 0, Color.White, ac) { bright = it }
                            SliderRow("Kontras", "${(contrast * 100).toInt()}", contrast, 0.5f..1.5f, 0, Color.White, ac) { contrast = it }
                            SliderRow("Saturasi", "${(sat * 100).toInt()}", sat, 0f..2f, 0, Color.White, ac) { sat = it }
                            SliderRow("Hangat", "${(warm * 100).toInt()}", warm, -1f..1f, 0, Color.White, ac) { warm = it }
                        }
                        else -> Column {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RatioNames.forEachIndexed { i, n -> Pill(n, ratio == i, ac) { ratio = i } }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Pill("Putar 90°", false, ac) { rot = (rot + 1) % 4 }
                                Pill("Balik", flip, ac) { flip = !flip }
                            }
                        }
                    }
                }
            }
        }
    }
}
