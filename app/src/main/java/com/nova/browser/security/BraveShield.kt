package com.nova.browser

import android.content.Context
import android.net.Uri
import android.os.Process
import android.util.LruCache
import android.webkit.WebResourceRequest
import android.webkit.WebView
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

object AdblockNative {
    external fun restore(cache: String): Boolean
    external fun compile(rules: String, cache: String): Boolean
    external fun matches(url: String, source: String, kind: String, method: String): Boolean
    external fun styles(url: String): String?
}

object BraveShield {
    @Volatile var ready = false; private set

    private val verdicts = LruCache<String, Boolean>(4096)
    private val worker = Executors.newSingleThreadExecutor()

    fun init(c: Context) {
        val app = c.applicationContext
        Thread {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            runCatching { load(app) }
        }.start()
    }

    private fun load(app: Context) {
        System.loadLibrary("nova_adblock")
        val dir = File(app.noBackupFilesDir, "adblock").apply { mkdirs() }
        val cache = File(dir, "engine-${BuildConfig.VERSION_CODE}.dat")
        val marker = File(dir, "loading")
        if (marker.exists()) {
            cache.delete()
            marker.delete()
            return
        }
        dir.listFiles()?.filter { it.name != cache.name }?.forEach { it.delete() }
        marker.createNewFile()
        try {
            ready = (cache.exists() && AdblockNative.restore(cache.path)) || compile(app, cache)
        } finally {
            marker.delete()
        }
    }

    private fun compile(app: Context, cache: File): Boolean {
        val names = app.assets.list("filters").orEmpty()
        if (names.isEmpty()) return false
        val rules = StringBuilder()
        for (name in names) {
            app.assets.open("filters/$name").bufferedReader().use { rules.append(it.readText()) }
            rules.append('\n')
        }
        return AdblockNative.compile(rules.toString(), cache.path)
    }

    fun shouldBlock(pageHost: String, r: WebResourceRequest): Boolean {
        if (!ready || r.isForMainFrame || pageHost.isEmpty() || isExempt(pageHost)) return false
        val url = r.url.toString()
        if (!url.startsWith("http") && !url.startsWith("ws")) return false
        val accept = r.requestHeaders?.entries?.firstOrNull { it.key.equals("Accept", true) }?.value.orEmpty()
        val kind = kindOf(r.url.path.orEmpty(), accept)
        val method = r.method.lowercase()
        val key = "$pageHost $kind $method $url"
        verdicts.get(key)?.let { return it }
        val blocked = runCatching { AdblockNative.matches(url, "https://$pageHost/", kind, method) }.getOrDefault(false)
        verdicts.put(key, blocked)
        return blocked
    }

    fun kindOf(path: String, accept: String): String {
        if (accept.startsWith("text/css")) return "stylesheet"
        if (accept.startsWith("image/")) return "image"
        if (accept.startsWith("text/html")) return "subdocument"
        return when (path.substringAfterLast('/').substringAfterLast('.', "").lowercase()) {
            "js", "mjs" -> "script"
            "css" -> "stylesheet"
            "png", "jpg", "jpeg", "gif", "webp", "svg", "avif", "ico" -> "image"
            "woff", "woff2", "ttf", "otf" -> "font"
            "mp4", "webm", "m3u8", "mpd", "m4s", "mp3" -> "media"
            else -> "xmlhttprequest"
        }
    }

    private fun isExempt(host: String): Boolean =
        host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"

    fun applyCosmetics(wv: WebView, url: String) {
        if (!ready || !Prefs.blockAds || !url.startsWith("http")) return
        val host = Uri.parse(url).host?.lowercase() ?: return
        if (isExempt(host)) return
        worker.execute {
            val css = runCatching { AdblockNative.styles(url) }.getOrNull()
            if (css.isNullOrEmpty()) return@execute
            val js = "(function(){if(location.href!==" + JSONObject.quote(url) + ")return;" +
                "var s=document.getElementById('nova-shield');" +
                "if(!s){s=document.createElement('style');s.id='nova-shield';(document.head||document.documentElement).appendChild(s)}" +
                "s.textContent=" + JSONObject.quote(css) + "})()"
            wv.post { runCatching { wv.evaluateJavascript(js, null) } }
        }
    }
}
