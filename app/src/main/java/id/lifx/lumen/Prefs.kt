package id.lifx.lumen

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Pengaturan tampilan yang bisa dikustom pengguna. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("lumen", Context.MODE_PRIVATE)

    /** Kemampuan perangkat (RAM, Android, refresh rate). */
    val device = DeviceProfile(ctx.applicationContext)

    var theme by mutableIntStateOf(sp.getInt("theme", 0)); private set      // 0 gelap, 1 terang, 2 amoled
    var accent by mutableIntStateOf(sp.getInt("accent", 0)); private set
    var glass by mutableFloatStateOf(sp.getFloat("glass", 0.12f)); private set
    var corner by mutableIntStateOf(sp.getInt("corner", 24)); private set
    var cols by mutableIntStateOf(sp.getInt("cols", 3)); private set
    var realism by mutableFloatStateOf(sp.getFloat("realism", 0.6f)); private set
    var autoThumb by mutableStateOf(sp.getBoolean("autoThumb", false)); private set
    var favs by mutableStateOf<Set<String>>(sp.getStringSet("fav", emptySet())?.toSet() ?: emptySet()); private set
    var autoLive by mutableStateOf(sp.getBoolean("autoLive", true)); private set
    var perfMode by mutableIntStateOf(sp.getInt("perfMode", 0)); private set   // 0 otomatis, 1 hemat, 2 seimbang, 3 penuh

    /** Tingkat performa yang berlaku: pilihan pengguna, atau hasil deteksi perangkat saat mode otomatis. */
    val tier: Tier get() = when (perfMode) { 1 -> Tier.LOW; 2 -> Tier.MID; 3 -> Tier.FULL; else -> device.autoTier }
    /** Nilai yang benar-benar dipakai. Pengaturan pengguna tidak diubah; hanya dibatasi oleh tingkat performa. */
    val blurOn: Boolean get() = device.blurSupported && tier != Tier.LOW
    val realismEff: Float get() = realism.coerceAtMost(tier.realismCap(device.refreshHz))
    val autoThumbOn: Boolean get() = autoThumb && tier == Tier.FULL
    val autoLiveOn: Boolean get() = autoLive && tier != Tier.LOW

    fun ubahTheme(v: Int) { theme = v; sp.edit().putInt("theme", v).apply() }
    fun ubahAccent(v: Int) { accent = v; sp.edit().putInt("accent", v).apply() }
    fun ubahGlass(v: Float) { glass = v; sp.edit().putFloat("glass", v).apply() }
    fun ubahCorner(v: Int) { corner = v; sp.edit().putInt("corner", v).apply() }
    fun ubahCols(v: Int) { cols = v; sp.edit().putInt("cols", v).apply() }
    fun ubahRealism(v: Float) { realism = v; sp.edit().putFloat("realism", v).apply() }
    fun ubahAutoThumb(v: Boolean) { autoThumb = v; sp.edit().putBoolean("autoThumb", v).apply() }
    fun isFav(id: Long): Boolean = favs.contains(id.toString())
    fun toggleFav(id: Long) {
        val k = id.toString()
        favs = if (favs.contains(k)) favs - k else favs + k
        sp.edit().putStringSet("fav", HashSet(favs)).apply()
    }
    fun ubahPerfMode(v: Int) { perfMode = v; sp.edit().putInt("perfMode", v).apply() }
    fun ubahAutoLive(v: Boolean) { autoLive = v; sp.edit().putBoolean("autoLive", v).apply() }
}
