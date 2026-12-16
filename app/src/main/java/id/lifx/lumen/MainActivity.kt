package id.lifx.lumen

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Blokir screenshot, rekam layar, dan pratinjau di daftar aplikasi terbaru
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        val p = Prefs(this)
        val lib = Library(applicationContext)
        val action = intent.action

        // Aksi "buka foto/video" dari kamera, file manager, browser, dll (galeri default)
        val viewActions = setOf(
            Intent.ACTION_VIEW, Intent.ACTION_EDIT,
            "android.provider.action.REVIEW", "android.provider.action.REVIEW_SECURE", "com.android.camera.action.REVIEW",
        )
        val isView = action in viewActions

        val exts: List<Uri> = when {
            isView -> listOfNotNull(intent.data)
            action == Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            action == Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java) ?: emptyList()
            else -> emptyList()
        }

        val picking = action == Intent.ACTION_PICK || action == Intent.ACTION_GET_CONTENT
        val onPick: ((Uri) -> Unit)? = if (picking) { uri ->
            setResult(RESULT_OK, Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            finish()
        } else null

        setContent {
            val loader = rememberLoader()
            if (exts.isNotEmpty()) {
                val list = exts.map { u ->
                    val type = contentResolver.getType(u) ?: ""
                    Media(u.hashCode().toLong(), u, type.startsWith("video"), "", "", 0)
                }
                if (isView && list.size == 1) {
                    ExternalHost(lib, p, list[0], loader, edit = action == Intent.ACTION_EDIT, onClose = { finish() })
                } else {
                    Ambient(p) { Viewer(list, 0, p, loader, onClose = { finish() }) }
                }
            } else {
                LumenApp(lib, p, intent.type, onPick, loader)
            }
        }
    }
}
