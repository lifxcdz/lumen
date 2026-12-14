package id.lifx.lumen

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val p = Prefs(this)
        val lib = Library(applicationContext)
        val action = intent.action

        // Foto yang dikirim dari aplikasi lain: Buka dengan, Edit, Bagikan (satu atau banyak)
        val exts: List<Uri> = when (action) {
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> listOfNotNull(intent.data)
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java) ?: emptyList()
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
                Ambient(p) {
                    Viewer(list, 0, p, loader, startEditing = action == Intent.ACTION_EDIT, onClose = { finish() })
                }
            } else {
                LumenApp(lib, p, intent.type, onPick, loader)
            }
        }
    }
}
