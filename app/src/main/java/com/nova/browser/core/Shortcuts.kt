package com.nova.browser

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

class Shortcut(val title: String, val url: String)

object Shortcuts {
    private const val KEY = "shortcuts"
    private const val MAX = 16
    val items = mutableStateListOf<Shortcut>()
    private var store: ConfStore? = null

    fun init(c: Context) {
        val conf = ConfStore.open(c.applicationContext)
        store = conf
        items.clear()
        val saved = conf.getString(KEY, "")
        if (saved.isEmpty()) {
            items.addAll(listOf(
                Shortcut("Google", "https://www.google.com"),
                Shortcut("Gmail", "https://mail.google.com"),
                Shortcut("Maps", "https://maps.google.com"),
                Shortcut("Translate", "https://translate.google.com"),
                Shortcut("Wikipedia", "https://www.wikipedia.org"),
                Shortcut("GitHub", "https://github.com")
            ))
        } else runCatching {
            val array = JSONArray(saved)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                items.add(Shortcut(o.getString("t"), o.getString("u")))
            }
        }
    }

    fun add(title: String, url: String): Boolean {
        if (!url.startsWith("http") || items.size >= MAX || items.any { it.url == url }) return false
        items.add(Shortcut(title.ifBlank { hostOf(url) }.take(40), url))
        save()
        return true
    }

    fun remove(item: Shortcut) {
        items.remove(item)
        save()
    }

    private fun save() {
        val array = JSONArray()
        items.forEach { array.put(JSONObject().put("t", it.title).put("u", it.url)) }
        store?.putString(KEY, array.toString())
    }
}
