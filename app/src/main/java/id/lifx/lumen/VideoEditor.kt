package id.lifx.lumen

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

val VideoFilters = listOf("Asli", "Hitam putih", "Vivid", "Pudar", "Hangat")

/** Salin hasil export ke galeri (Movies/Lumen). */
fun saveVideoToGallery(ctx: Context, file: File): Boolean = try {
    val name = "Lumen_${System.currentTimeMillis()}.mp4"
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, name)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= 29) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Lumen")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Lumen")
            dir.mkdirs()
            @Suppress("DEPRECATION")
            put(MediaStore.Video.Media.DATA, File(dir, name).absolutePath)
        }
    }
    val u = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)!!
    file.inputStream().use { i -> ctx.contentResolver.openOutputStream(u)!!.use { o -> i.copyTo(o) } }
    if (Build.VERSION.SDK_INT >= 29) {
        val v2 = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
        ctx.contentResolver.update(u, v2, null, null)
    }
    true
} catch (e: Throwable) { false }

@OptIn(UnstableApi::class)
@Composable
fun VideoEditor(m: Media, p: Prefs, onClose: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ac = p.accentColor()

    var dur by remember { mutableLongStateOf(m.duration) }
    LaunchedEffect(m.uri) {
        if (dur <= 0L) {
            dur = withContext(Dispatchers.IO) {
                try {
                    val r = MediaMetadataRetriever()
                    r.setDataSource(ctx, m.uri)
                    val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    r.release()
                    d
                } catch (e: Throwable) { 0L }
            }
        }
    }

    var startF by remember { mutableFloatStateOf(0f) }
    var endF by remember { mutableFloatStateOf(1f) }
    var mute by remember { mutableStateOf(false) }
    var rot by remember { mutableIntStateOf(0) }
    var filter by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var tf by remember { mutableStateOf<Transformer?>(null) }

    LaunchedEffect(saving) {
        while (saving) {
            val t = tf
            if (t != null) {
                val h = ProgressHolder()
                if (t.getProgress(h) == Transformer.PROGRESS_STATE_AVAILABLE) progress = h.progress
            }
            delay(300)
        }
    }
    DisposableEffect(Unit) { onDispose { tf?.cancel() } }

    BackHandler { if (!saving) onClose() }

    fun export() {
        if (saving) return
        saving = true
        progress = 0
        val out = File(ctx.cacheDir, "edit_${System.currentTimeMillis()}.mp4")
        val mi = MediaItem.Builder().setUri(m.uri).apply {
            if (dur > 0 && (startF > 0f || endF < 1f)) {
                setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs((startF * dur).toLong())
                        .setEndPositionMs((endF * dur).toLong())
                        .build(),
                )
            }
        }.build()
        val vfx = mutableListOf<Effect>()
        if (rot != 0) vfx += ScaleAndRotateTransformation.Builder().setRotationDegrees(rot * 90f).build()
        when (filter) {
            1 -> vfx += HslAdjustment.Builder().adjustSaturation(-100f).build()
            2 -> { vfx += HslAdjustment.Builder().adjustSaturation(45f).build(); vfx += Contrast(0.12f) }
            3 -> { vfx += Contrast(-0.2f); vfx += Brightness(0.08f) }
            4 -> vfx += RgbAdjustment.Builder().setRedScale(1.1f).setBlueScale(0.9f).build()
        }
        val edited = EditedMediaItem.Builder(mi).setRemoveAudio(mute).setEffects(Effects(emptyList(), vfx)).build()
        val t = Transformer.Builder(ctx).addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { saveVideoToGallery(ctx, out) }
                    out.delete()
                    saving = false
                    if (ok) {
                        Toast.makeText(ctx, "Video tersimpan sebagai salinan baru", Toast.LENGTH_SHORT).show()
                        onSaved(); onClose()
                    } else Toast.makeText(ctx, "Gagal menyimpan video", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                out.delete()
                saving = false
                Toast.makeText(ctx, "Gagal mengedit video: ${exportException.errorCodeName}", Toast.LENGTH_LONG).show()
            }
        }).build()
        tf = t
        t.start(edited, out.absolutePath)
    }

    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassButton(p, { if (!saving) onClose() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Batal", tint = Color.White) }
                Text("Edit Video", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                GlassButton(p, { export() }) {
                    if (saving) Text("$progress%", color = Color.White, fontSize = 11.sp) else Icon(Icons.Rounded.Check, "Simpan", tint = ac)
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                VideoView(m.uri, controller = true, modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rot * 90f })
            }

            Glass(p, Modifier.fillMaxWidth().padding(10.dp).navigationBarsPadding(), radius = 28.dp) {
                Column(Modifier.padding(14.dp)) {
                    if (dur > 0) {
                        SliderRow("Mulai", fmt((startF * dur).toLong()), startF, 0f..1f, 0, Color.White, ac) { startF = it.coerceAtMost(endF - 0.02f) }
                        SliderRow("Selesai", fmt((endF * dur).toLong()), endF, 0f..1f, 0, Color.White, ac) { endF = it.coerceAtLeast(startF + 0.02f) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(if (mute) "Suara mati" else "Suara hidup", mute, ac) { mute = !mute }
                        Pill("Putar 90°", rot != 0, ac) { rot = (rot + 1) % 4 }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoFilters.forEachIndexed { i, n -> Pill(n, filter == i, ac) { filter = i } }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (saving) "Menyimpan video… jangan tutup aplikasi" else "Filter terlihat setelah video disimpan. Hasil disimpan sebagai salinan baru.",
                        color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                    )
                }
            }
        }
    }
}
