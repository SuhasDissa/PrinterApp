package top.suhasdissa.printerapp.printer

actual fun encodeText(s: String): ByteArray {
    return try {
        s.toByteArray(charset("GBK"))
    } catch (_: Exception) {
        s.encodeToByteArray()
    }
}
