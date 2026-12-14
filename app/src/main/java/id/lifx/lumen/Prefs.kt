package id.lifx.lumen

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Pengaturan tampilan yang bisa dikustom pengguna. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("lumen", Context.MODE_PRIVATE)

    var theme by mutableIntStateOf(sp.getInt("theme", 0)); private set      // 0 gelap, 1 terang, 2 amoled
    var accent by mutableIntStateOf(sp.getInt("accent", 0)); private set
    var glass by mutableFloatStateOf(sp.getFloat("glass", 0.16f)); private set
    var corner by mutableIntStateOf(sp.getInt("corner", 24)); private set
    var cols by mutableIntStateOf(sp.getInt("cols", 3)); private set

    fun setTheme(v: Int) { theme = v; sp.edit().putInt("theme", v).apply() }
    fun setAccent(v: Int) { accent = v; sp.edit().putInt("accent", v).apply() }
    fun setGlass(v: Float) { glass = v; sp.edit().putFloat("glass", v).apply() }
    fun setCorner(v: Int) { corner = v; sp.edit().putInt("corner", v).apply() }
    fun setCols(v: Int) { cols = v; sp.edit().putInt("cols", v).apply() }
}
