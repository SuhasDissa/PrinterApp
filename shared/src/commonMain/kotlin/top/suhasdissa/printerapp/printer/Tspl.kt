package top.suhasdissa.printerapp.printer

/**
 * TSPL subset used by Eleph-label for PT210L: SIZE/SPEED/DENSITY/CLS/DIRECTION/BITMAP/PRINT.
 * ASCII headers are GBK (same bytes as ASCII). BITMAP payload is inverted vs ESC/POS.
 * No GAP on the wire.
 */
object Tspl {
    private const val NL = "\n"

    fun bitmapJob(
        widthMm: Int,
        heightMm: Int,
        raster: PackedRaster,
        density: Int = 8,
        speed: String = "01"
    ): ByteArray {
        val widthBytes = raster.widthDots / 8
        val header = encodeText(
            "SIZE ${widthMm} mm,${heightMm} mm$NL" +
                "SPEED $speed$NL" +
                "DENSITY $density$NL" +
                "CLS$NL" +
                "DIRECTION 0$NL" +
                "BITMAP 0,0,$widthBytes,${raster.height},0,"
        )
        val payload = ByteArray(raster.data.size) { i ->
            (raster.data[i].toInt() xor 0xFF).toByte()
        }
        val tail = encodeText("${NL}PRINT 1,1$NL")
        return header + payload + tail
    }
}
