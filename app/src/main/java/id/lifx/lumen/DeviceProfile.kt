package id.lifx.lumen

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display

/** Tingkat performa yang dipakai untuk mengatur efek kaca, blur, dan putar otomatis. */
enum class Tier(val label: String) {
    LOW("Hemat"),
    MID("Seimbang"),
    FULL("Penuh");

    /** Batas atas realisme kaca (0..1) untuk tingkat ini. */
    fun realismCap(refreshHz: Int): Float = when (this) {
        LOW -> 0.2f
        MID -> if (refreshHz >= 90) 0.35f else 0.5f
        FULL -> 1f
    }
}

/** Ringkasan kemampuan perangkat. Dibaca sekali saat aplikasi dibuka; sisa penyimpanan dibaca ulang saat diminta. */
class DeviceProfile(ctx: Context) {
    val model: String = run {
        val maker = Build.MANUFACTURER.orEmpty().trim()
        val name = Build.MODEL.orEmpty().trim()
        when {
            name.isEmpty() -> maker.ifEmpty { "Tidak diketahui" }
            maker.isEmpty() || name.startsWith(maker, ignoreCase = true) -> name
            else -> maker.replaceFirstChar { it.uppercase() } + " " + name
        }
    }

    val sdk: Int = Build.VERSION.SDK_INT
    val androidName: String = "Android ${Build.VERSION.RELEASE} (API $sdk)"

    /** Android 12 (API 31) ke atas: blur kaca sungguhan didukung. */
    val blurSupported: Boolean = sdk >= 31

    private val activityManager = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val ramBytes: Long = ActivityManager.MemoryInfo().also { activityManager?.getMemoryInfo(it) }.totalMem
    private val lowRamFlag: Boolean = activityManager?.isLowRamDevice == true

    /** Refresh rate layar tertinggi yang didukung pada resolusi saat ini (Hz). */
    val refreshHz: Int = run {
        val d = (ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)?.getDisplay(Display.DEFAULT_DISPLAY)
        if (d == null) 60 else {
            val cur = d.mode
            val same = d.supportedModes.filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
            val best = (same.ifEmpty { d.supportedModes.toList() }).maxOfOrNull { it.refreshRate } ?: d.refreshRate
            Math.round(best).coerceAtLeast(60)
        }
    }

    /**
     * Pilihan otomatis. Angka RAM dari sistem lebih kecil dari angka di kotak HP
     * (HP 4 GB biasanya terbaca sekitar 3,6 GB), jadi batasnya sedikit di bawah angka bulat.
     */
    val autoTier: Tier = run {
        val gb = ramBytes / 1_073_741_824.0
        when {
            lowRamFlag || gb < 3.3 -> Tier.LOW
            gb < 5.0 -> Tier.MID
            else -> Tier.FULL
        }
    }

    fun freeStorage(): Long = try { StatFs(Environment.getDataDirectory().path).availableBytes } catch (_: Exception) { -1L }
    fun totalStorage(): Long = try { StatFs(Environment.getDataDirectory().path).totalBytes } catch (_: Exception) { -1L }
}
