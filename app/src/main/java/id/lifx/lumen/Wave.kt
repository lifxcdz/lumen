package id.lifx.lumen

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private class Drop(val pos: Offset, val t0: Long)

/**
 * Gelombang cahaya putih: muncul di titik sentuh, lalu menjalar ke sekitarnya.
 * Saat jari digeser, gelombang baru terus muncul mengikuti arah gesekan.
 * Tidak mengonsumsi sentuhan, jadi klik tetap berjalan normal.
 */
fun Modifier.waveTouch(maxRadius: Dp = 140.dp, duration: Int = 800, color: Color = Color.White): Modifier = composed {
    val drops = remember { mutableStateListOf<Drop>() }
    var now by remember { mutableLongStateOf(0L) }

    LaunchedEffect(drops.size) {
        while (drops.isNotEmpty()) {
            withFrameMillis { now = SystemClock.uptimeMillis() }
            drops.removeAll { now - it.t0 > duration }
        }
    }

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                now = SystemClock.uptimeMillis()
                drops.add(Drop(down.position, now))
                var last = down.position
                do {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull()
                    if (c != null && c.pressed && (c.position - last).getDistance() > 30f) {
                        now = SystemClock.uptimeMillis()
                        drops.add(Drop(c.position, now))
                        last = c.position
                        if (drops.size > 24) drops.removeAt(0)
                    }
                } while (ev.changes.any { it.pressed })
            }
        }
        .drawWithContent {
            drawContent()
            val maxPx = maxRadius.toPx()
            drops.forEach { d ->
                val age = ((now - d.t0).toFloat() / duration).coerceIn(0f, 1f)
                val e = 1f - (1f - age) * (1f - age) * (1f - age)
                val r = (maxPx * 0.12f + maxPx * e).coerceAtLeast(1f)
                val a = 1f - age
                drawCircle(
                    Brush.radialGradient(
                        0f to color.copy(alpha = 0.18f * a),
                        0.55f to color.copy(alpha = 0.10f * a),
                        0.86f to color.copy(alpha = 0.50f * a),
                        1f to Color.Transparent,
                        center = d.pos, radius = r,
                    ),
                    radius = r, center = d.pos,
                )
            }
        }
}
