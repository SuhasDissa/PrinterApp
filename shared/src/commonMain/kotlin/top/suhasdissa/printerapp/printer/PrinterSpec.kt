package top.suhasdissa.printerapp.printer

/**
 * PT210L-GZP / POS58 geometry: 58 mm paper, 48 mm printable = 384 dots at 203 dpi.
 */
object PrinterSpec {
    const val PAPER_WIDTH_MM = 58
    const val PRINT_WIDTH_MM = 48
    const val DPI = 203
    const val DOTS_PER_MM = 8
    const val MAX_DOTS = 384
    const val MAX_BYTES_PER_ROW = MAX_DOTS / 8

    fun mmToDots(mm: Int, max: Int = MAX_DOTS): Int {
        val d = (mm.coerceAtLeast(1) * DOTS_PER_MM).coerceAtMost(max)
        return ((d + 7) / 8) * 8
    }

    fun mmToDotsUncapped(mm: Int): Int {
        val d = mm.coerceAtLeast(1) * DOTS_PER_MM
        return ((d + 7) / 8) * 8
    }

    const val SPP_UUID = "00001101-0000-1000-8000-00805f9b34fb"
    const val USB_CHUNK = 64
    const val USB_PRINTER_CLASS = 7
}
