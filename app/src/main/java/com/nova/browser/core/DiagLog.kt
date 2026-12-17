package com.nova.browser

object DiagLog {
    private val lines = ArrayDeque<String>()
    private val format = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)
    @Synchronized fun add(message: String) {
        lines.addLast(format.format(java.util.Date()) + "  " + message)
        while (lines.size > 160) lines.removeFirst()
    }
    @Synchronized fun text(): String = lines.joinToString("\n")
}
