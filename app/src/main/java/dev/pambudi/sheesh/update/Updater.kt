package dev.pambudi.sheesh.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppRelease(
    val tag: String,
    val version: String,
    val notes: String,
    val apkUrl: String,
    val shaUrl: String?,
)

class ChecksumMismatchException : Exception("checksum mismatch")

/**
 * Self-updater berbasis GitHub Releases. Semua fungsi jaringan dan file bersifat blocking,
 * jadi panggil dari luar main thread (Dispatchers.IO).
 */
object Updater {
    const val REPO = "GilangPambudi/sheesh"
    private const val APK_ASSET = "Sheesh.apk"
    private const val SHA_ASSET = "Sheesh.apk.sha256"

    /** Rilis terbaru (bukan draft/pre-release), atau null bila belum ada rilis yang punya APK. */
    fun latest(): AppRelease? {
        val conn = open("https://api.github.com/repos/$REPO/releases/latest")
        try {
            if (conn.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            return parseRelease(json)
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseRelease(json: JSONObject): AppRelease? {
        val tag = json.optString("tag_name").takeIf { it.isNotBlank() } ?: return null
        val assets = json.optJSONArray("assets") ?: return null
        var apk: String? = null
        var sha: String? = null
        var fallbackApk: String? = null
        var fallbackSha: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            when {
                name == APK_ASSET -> apk = url
                name == SHA_ASSET -> sha = url
                name.endsWith(".apk") && fallbackApk == null -> fallbackApk = url
                name.endsWith(".apk.sha256") && fallbackSha == null -> fallbackSha = url
            }
        }
        val apkUrl = apk ?: fallbackApk ?: return null
        return AppRelease(
            tag = tag,
            version = tag.removePrefix("v"),
            notes = json.optString("body"),
            apkUrl = apkUrl,
            shaUrl = sha ?: fallbackSha,
        )
    }

    /** True bila [remote] ("1.3.0") lebih baru dari [current] ("1.2.1" atau "1.2.1-debug"). */
    fun isNewer(remote: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").substringBefore('-')
            .split('.').map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val c = parts(current)
        for (i in 0 until maxOf(r.size, c.size)) {
            val diff = r.getOrElse(i) { 0 } - c.getOrElse(i) { 0 }
            if (diff != 0) return diff > 0
        }
        return false
    }

    /** Ringkas catatan rilis Markdown menjadi teks polos pendek untuk dialog. */
    fun trimNotes(notes: String, maxLines: Int = 10, maxChars: Int = 600): String {
        val lines = notes.replace("\r", "").lines()
            .map { line ->
                line.trim()
                    .replace(Regex("^#+\\s*"), "")
                    .replace(Regex("^[-*]\\s+"), "• ")
                    .replace("**", "")
                    .replace("`", "")
            }
            .filter { it.isNotBlank() }
            .take(maxLines)
        val text = lines.joinToString("\n")
        return if (text.length > maxChars) text.take(maxChars).trimEnd() + "…" else text
    }

    /** Unduh APK ke cacheDir/update dengan progres 0..100, lalu cocokkan SHA-256. */
    fun download(context: Context, release: AppRelease, onProgress: (Int) -> Unit): File {
        val dir = File(context.cacheDir, "update").apply {
            deleteRecursively()
            mkdirs()
        }
        val file = File(dir, "update.apk")
        val conn = open(release.apkUrl)
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong
            var lastPercent = -1
            conn.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        done += n
                        if (total > 0) {
                            val percent = (done * 100 / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }

        release.shaUrl?.let { url ->
            val shaConn = open(url)
            val expected = try {
                if (shaConn.responseCode !in 200..299) error("HTTP ${shaConn.responseCode}")
                shaConn.inputStream.bufferedReader().use { it.readText() }
                    .trim().substringBefore(' ').lowercase()
            } finally {
                shaConn.disconnect()
            }
            if (expected != sha256(file)) {
                file.delete()
                throw ChecksumMismatchException()
            }
        }
        return file
    }

    /** Serahkan APK ke PackageInstaller; [UpdateReceiver] membuka layar konfirmasi Android. */
    fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                Intent(context, UpdateReceiver::class.java),
                flags,
            )
            session.commit(pending.intentSender)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Sheesh-Android")
        }
}
