package id.lifx.lumen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * "Latar" yang direkam ke satu layer. Panel kaca yang berada di atasnya menggambar ulang
 * layer ini, lalu memburamkan dan memperbesarnya sedikit: efek kaca sungguhan (Android 12+).
 */
class Backdrop(val layer: GraphicsLayer, val version: () -> Int) {
    var origin by mutableStateOf(Offset.Zero)
}

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

/** [version] dibaca saat kaca digambar, supaya kaca ikut digambar ulang ketika latar bergulir. */
@Composable
fun rememberBackdrop(version: () -> Int): Backdrop {
    val layer = rememberGraphicsLayer()
    val v by rememberUpdatedState(version)
    return remember(layer) { Backdrop(layer) { v() } }
}

fun Modifier.recordBackdrop(bd: Backdrop, enabled: Boolean = true): Modifier = if (!enabled) this else this
    .onGloballyPositioned { bd.origin = it.positionInRoot() }
    .drawWithContent {
        bd.layer.record {
            this@drawWithContent.drawContent()
        }
        drawLayer(bd.layer)
    }
