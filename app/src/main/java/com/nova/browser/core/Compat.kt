package com.nova.browser

import android.os.Build
import android.view.View
import android.webkit.WebSettings

/** استدعاءات WebView/View التي لا توجد قبل أندرويد 8 (استدعاؤها مباشرة يُسقط التطبيق على أندرويد 6/7 بـ NoSuchMethodError). */
object Wv {
    /** يمنع صفحات file:// من قراءة ملفات أخرى (الافتراضي آمن من أندرويد 4.1 لكن نثبّته صراحةً). */
    @Suppress("DEPRECATION")
    fun lockFiles(s: WebSettings) {
        s.allowFileAccess = false; s.allowContentAccess = false
        s.allowFileAccessFromFileURLs = false; s.allowUniversalAccessFromFileURLs = false
    }

    fun safeBrowsing(s: WebSettings) { if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true) }

    fun autofill(v: View, on: Boolean) {
        if (Build.VERSION.SDK_INT >= 26)
            v.importantForAutofill = if (on) View.IMPORTANT_FOR_AUTOFILL_YES else View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }
}
