package id.lifx.lumen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * Gelombang cahaya putih yang lembut.
 * - Muncul di titik sentuh, melebar halus sampai batas elemen (sudut terjauh), tepinya memudar.
 * - Saat jari digeser TIDAK muncul gelombang baru: satu gelombang yang sama mengikuti jari dengan gerak halus.
 * - Saat jari dilepas, gelombang memudar pelan sampai hilang.
 * Tidak mengonsumsi sentuhan, jadi klik tetap berjalan normal.
 * (Parameter maxRadius dipertahankan agar pemanggil lama tetap jalan; jangkauan selalu sampai batas elemen.)
 */
fun Modifier.waveTouch(@Suppress("UNUSED_PARAMETER") maxRadius: Dp = 0.dp, color: Color = Color.White): Modifier = composed {
    val scope = rememberCoroutineScope()
    val center = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val grow = remember { Animatable(0f) }   // 0..1: seberapa lebar gelombang
    val level = remember { Animatable(0f) }  // 0..1: seberapa terlihat

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                scope.launch {
                    center.snapTo(down.position)
                    grow.snapTo(0f)
                    level.snapTo(0.01f)
                    launch { grow.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
                    launch { level.animateTo(1f, tween(140)) }
                }
                do {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull()
                    if (c != null && c.pressed) {
                        // satu gelombang yang sama, bergerak halus menyusul jari
                        scope.launch {
                            center.animateTo(c.position, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow))
                        }
                    }
                } while (ev.changes.any { it.pressed })
                scope.launch { level.animateTo(0f, tween(600)) }
            }
        }
        .drawWithContent {
            drawContent()
            val lv = level.value
            if (lv > 0.005f) {
                val c = center.value
                val far = maxOf(
                    hypot(c.x, c.y),
                    hypot(size.width - c.x, c.y),
                    hypot(c.x, size.height - c.y),
                    hypot(size.width - c.x, size.height - c.y),
                )
                val r = (far * grow.value).coerceAtLeast(1f)
                // makin lebar makin tipis, jadi memudar halus menuju batas
                val a = lv * (1f - 0.6f * grow.value)
                drawCircle(
                    Brush.radialGradient(
                        0f to color.copy(alpha = 0.26f * a),
                        0.5f to color.copy(alpha = 0.13f * a),
                        1f to Color.Transparent,
                        center = c, radius = r,
                    ),
                    radius = r, center = c,
                )
            }
        }
}
