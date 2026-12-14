package id.lifx.lumen

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val p = Prefs(this)
        val lib = Library(applicationContext)
        val action = intent.action
        val ext: Uri? = if (action == Intent.ACTION_VIEW) intent.data else null
        val picking = action == Intent.ACTION_PICK || action == Intent.ACTION_GET_CONTENT
        val onPick: ((Uri) -> Unit)? = if (picking) { uri ->
            setResult(RESULT_OK, Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            finish()
        } else null

        setContent {
            val loader = rememberLoader()
            if (ext != null) {
                val type = contentResolver.getType(ext) ?: ""
                val m = Media(ext.hashCode().toLong(), ext, type.startsWith("video"), "", "", 0)
                Ambient(p) { Viewer(listOf(m), 0, p, loader) { finish() } }
            } else {
                LumenApp(lib, p, intent.type, onPick, loader)
            }
        }
    }
}
