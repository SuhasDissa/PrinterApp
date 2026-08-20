package top.suhasdissa.printerapp.printer

actual fun encodeText(s: String): ByteArray {
    return try {
        buildString {
            for (ch in s) {
                append(if (ch.code <= 0xFF) ch else '?')
            }
        }.encodeToByteArray()
    } catch (_: Exception) {
        s.encodeToByteArray()
    }
}
