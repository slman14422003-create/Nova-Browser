package com.nova.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class BraveShieldTest {
    @Test
    fun infersRequestType() {
        assertEquals("script", BraveShield.kindOf("/a/ads.js", "*/*"))
        assertEquals("image", BraveShield.kindOf("/p", "image/avif,image/webp,*/*"))
        assertEquals("stylesheet", BraveShield.kindOf("/s", "text/css,*/*;q=0.1"))
        assertEquals("subdocument", BraveShield.kindOf("/frame", "text/html,application/xhtml+xml"))
        assertEquals("xmlhttprequest", BraveShield.kindOf("/api/v1.2/data", "*/*"))
    }
}
