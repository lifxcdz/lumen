package id.lifx.lumen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch

/**
 * Animasi tekan "jelly/gummy": mengecil saat ditekan, lalu membal beberapa kali saat dilepas.
 * Tidak mengonsumsi sentuhan. Jika jari bergeser jauh (menggulir), langsung kembali normal.
 */
fun Modifier.jellyPress(pressedScale: Float = 0.9f): Modifier = composed {
    val scope = rememberCoroutineScope()
    val s = remember { Animatable(1f) }
    this
        .graphicsLayer { scaleX = s.value; scaleY = s.value }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                scope.launch { s.animateTo(pressedScale, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) }
                var back = false
                do {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull()
                    if (!back && c != null && (c.position - down.position).getDistance() > 28f) {
                        back = true
                        scope.launch { s.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow)) }
                    }
                } while (ev.changes.any { it.pressed })
                if (!back) scope.launch { s.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessLow)) }
            }
        }
}

/** Bentuk pita di tengah (tinggi [bandH]) dengan sudut [corner]; dipakai untuk animasi foto membesar dari thumbnail. */
class BandShape(private val bandH: Float, private val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val h = bandH.coerceIn(1f, size.height)
        val top = (size.height - h) / 2f
        return Outline.Rounded(RoundRect(0f, top, size.width, top + h, CornerRadius(corner.coerceAtLeast(0f))))
    }
}
