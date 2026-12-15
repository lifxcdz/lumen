package id.lifx.lumen

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class Media(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val name: String,
    val album: String,
    val date: Long,
    val duration: Long = 0,
    val pair: Uri? = null, // video pasangan (gaya Live Photo iOS: IMG_1.HEIC + IMG_1.MOV)
)

class Library(private val ctx: Context) {
    var items by mutableStateOf<List<Media>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    /** id foto yang ternyata Motion Photo (video tertanam di dalam JPEG). */
    val motion = mutableStateMapOf<Long, Boolean>()

    suspend fun load(detect: Boolean = true) {
        loading = true
        val list = withContext(Dispatchers.IO) { query() }
        items = list
        loading = false
    }

    private val checked = HashSet<Long>()

    /** Cek Motion Photo satu foto (sekali saja). Dipanggil hanya untuk foto yang terlihat di layar. */
    suspend fun detect(m: Media) {
        if (m.isVideo || m.pair != null || !checked.add(m.id)) return
        val n = m.name.lowercase()
        if (!(n.endsWith(".jpg") || n.endsWith(".jpeg"))) return
        if (withContext(Dispatchers.IO) { isMotion(ctx, m.uri) }) motion[m.id] = true
    }

    /** Cek semua foto (dipakai saat filter Live dibuka). Bisa dibatalkan kapan saja. */
    suspend fun detectAll() {
        val snap = items
        for (m in snap) {
            detect(m)
            kotlinx.coroutines.yield()
        }
    }

    private fun query(): List<Media> {
        val imgs = mutableListOf<Media>()
        val vids = mutableListOf<Media>()
        val iu = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        ctx.contentResolver.query(
            iu,
            arrayOf(
                MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME, MediaStore.Images.Media.DATE_ADDED,
            ),
            null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                imgs += Media(id, ContentUris.withAppendedId(iu, id), false, c.getString(1) ?: "", c.getString(2) ?: "Lainnya", c.getLong(3) * 1000)
            }
        }
        val vu = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ctx.contentResolver.query(
            vu,
            arrayOf(
                MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME, MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.DURATION,
            ),
            null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                vids += Media(-id, ContentUris.withAppendedId(vu, id), true, c.getString(1) ?: "", c.getString(2) ?: "Lainnya", c.getLong(3) * 1000, c.getLong(4))
            }
        }
        // Pasangkan foto + video pendek bernama sama => Live Photo
        val short = vids.filter { it.duration in 1..4500 }.associateBy { key(it) }
        val used = HashSet<Long>()
        val paired = imgs.map { im ->
            val v = short[key(im)]
            if (v != null) { used += v.id; im.copy(pair = v.uri) } else im
        }
        return (paired + vids.filter { it.id !in used }).sortedByDescending { it.date }
    }

    private fun key(m: Media) = m.album + "/" + m.name.substringBeforeLast('.').lowercase()
}

/** Cek penanda XMP Motion Photo / MicroVideo di header JPEG. */
fun isMotion(ctx: Context, uri: Uri): Boolean = try {
    ctx.contentResolver.openInputStream(uri)?.use { s ->
        val buf = ByteArray(131072)
        val n = s.read(buf)
        if (n <= 0) false else {
            val h = String(buf, 0, n, Charsets.ISO_8859_1)
            h.contains("MotionPhoto=\"1\"") || h.contains("MicroVideo=\"1\"")
        }
    } ?: false
} catch (e: Exception) { false }

/** Ambil video yang tertanam di akhir file Motion Photo, simpan ke cache. */
fun extractMotion(ctx: Context, uri: Uri): File? = try {
    val out = File(ctx.cacheDir, "live_${uri.toString().hashCode()}.mp4")
    if (out.exists() && out.length() > 0) out else {
        val total = ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
        val head = ctx.contentResolver.openInputStream(uri)?.use { s ->
            val b = ByteArray(131072)
            val n = s.read(b)
            String(b, 0, maxOf(n, 0), Charsets.ISO_8859_1)
        } ?: ""
        val micro = Regex("MicroVideoOffset=\"(\\d+)\"").find(head)?.groupValues?.get(1)?.toLongOrNull()
        val len = micro ?: Regex("<Container:Item[^>]*video/mp4[^>]*>").find(head)?.value?.let {
            Regex("Item:Length=\"(\\d+)\"").find(it)?.groupValues?.get(1)?.toLongOrNull()
        }
        if (total <= 0 || len == null || len <= 0 || len >= total) null else {
            ctx.contentResolver.openInputStream(uri)!!.use { s ->
                var skip = total - len
                while (skip > 0) {
                    val k = s.skip(skip)
                    if (k <= 0) break
                    skip -= k
                }
                out.outputStream().use { o -> s.copyTo(o) }
            }
            out
        }
    }
} catch (e: Exception) { null }
