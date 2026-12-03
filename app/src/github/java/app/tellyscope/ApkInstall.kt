// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import app.tellyscope.data.RELEASES
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val MAX_BYTES = 64L shl 20

/**
 * Downloads the update APK from this app's releases and hands it to Android's installer. The first time,
 * Android asks to allow installs from Ping Remot; after allowing it, tap Update again.
 */
internal fun installApk(context: Context, url: String) {
    if (!url.startsWith("$RELEASES/download/")) return
    val app = context.applicationContext
    val ui = Handler(Looper.getMainLooper())
    fun say(m: String) = ui.post { Toast.makeText(app, m, Toast.LENGTH_LONG).show() }
    Thread {
        try {
            say("T\u00e9l\u00e9chargement de la mise \u00e0 jour...")
            val dir = File(app.cacheDir, "updates").apply { mkdirs() }
            val file = File(dir, "PingRemot.apk")
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 20_000
            c.readTimeout = 60_000
            c.instanceFollowRedirects = true
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            var total = 0L
            c.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf).takeIf { it >= 0 } ?: break
                        total += n
                        if (total > MAX_BYTES) throw java.io.IOException("too large")
                        out.write(buf, 0, n)
                    }
                }
            }
            if (total < 100_000) throw java.io.IOException("too small")
            ui.post {
                if (!app.packageManager.canRequestPackageInstalls()) {
                    Toast.makeText(app, "Autorise l'installation depuis Ping Remot, puis reviens et appuie sur Mettre \u00e0 jour.", Toast.LENGTH_LONG).show()
                    app.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } else {
                    val uri = FileProvider.getUriForFile(app, app.packageName + ".updates", file)
                    app.startActivity(
                        Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        } catch (_: Exception) {
            say("\u00c9chec du t\u00e9l\u00e9chargement. R\u00e9essaie.")
        }
    }.start()
}
