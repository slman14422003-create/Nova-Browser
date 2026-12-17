package com.nova.browser

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

@SuppressLint("RequiresFeature")
object Incognito {
    private const val PROFILE = "incognito"
    private const val FLAG = "incognito_used"
    private var used = false

    val supported: Boolean by lazy { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }

    fun purgeOld(c: Context) {
        val conf = ConfStore.open(c.applicationContext)
        if (!conf.getBoolean(FLAG, false) || !supported) return
        runCatching { ProfileStore.getInstance().deleteProfile(PROFILE) }.onSuccess { conf.putBoolean(FLAG, false) }
    }

    fun attach(wv: WebView) {
        WebViewCompat.setProfile(wv, PROFILE)
        used = true
        ConfStore.open(wv.context.applicationContext).apply { putBoolean(FLAG, true); saveNow() }
    }

    fun cookies(wv: WebView): CookieManager = WebViewCompat.getProfile(wv).cookieManager

    fun wipe() {
        if (!used) return
        runCatching {
            ProfileStore.getInstance().getProfile(PROFILE)?.let {
                it.cookieManager.removeAllCookies(null)
                it.webStorage.deleteAllData()
                it.geolocationPermissions.clearAll()
            }
        }
    }
}
