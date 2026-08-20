package top.suhasdissa.printerapp.printer

enum class HalftoneMode { Text, Image }

enum class DitherKind { Jarvis, FloydSteinberg }

object MonoRaster {

    fun fromLuma(
        luma: IntArray,
        width: Int,
        height: Int,
        mode: HalftoneMode,
        threshold: Int = 128,
        dither: DitherKind = DitherKind.Jarvis
    ): PackedRaster {
        require(width > 0 && width % 8 == 0) { "width must be a multiple of 8" }
        require(luma.size >= width * height) { "luma too short" }
        val mono = when (mode) {
            HalftoneMode.Text -> threshold(luma, width * height, threshold)
            HalftoneMode.Image -> when (dither) {
                DitherKind.Jarvis -> jarvis(luma, width, height)
                DitherKind.FloydSteinberg -> floydSteinberg(luma, width, height)
            }
        }
        return PackedRaster(packMsb(mono, width, height), width, height)
    }

    fun threshold(luma: IntArray, count: Int, cut: Int): ByteArray {
        val t = cut.coerceIn(1, 254)
        val out = ByteArray(count)
        for (i in 0 until count) {
            out[i] = if (luma[i] < t) 1 else 0
        }
        return out
    }

    fun jarvis(luma: IntArray, width: Int, height: Int): ByteArray {
        val err = FloatArray(width * height)
        val out = ByteArray(width * height)
        val w48 = 1f / 48f
        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = y * width + x
                val old = (luma[i] + err[i]).coerceIn(0f, 255f)
                val dark = old < 128f
                out[i] = if (dark) 1 else 0
                val e = old - if (dark) 0f else 255f
                fun add(xx: Int, yy: Int, n: Int) {
                    if (xx in 0 until width && yy in 0 until height) {
                        err[yy * width + xx] += e * n * w48
                    }
                }
                add(x + 1, y, 7)
                add(x + 2, y, 5)
                add(x - 2, y + 1, 3)
                add(x - 1, y + 1, 5)
                add(x, y + 1, 7)
                add(x + 1, y + 1, 5)
                add(x + 2, y + 1, 3)
                add(x - 2, y + 2, 1)
                add(x - 1, y + 2, 3)
                add(x, y + 2, 5)
                add(x + 1, y + 2, 3)
                add(x + 2, y + 2, 1)
            }
        }
        return out
    }

    fun floydSteinberg(luma: IntArray, width: Int, height: Int): ByteArray {
        val err = FloatArray(width * height)
        val out = ByteArray(width * height)
        val w16 = 1f / 16f
        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = y * width + x
                val old = (luma[i] + err[i]).coerceIn(0f, 255f)
                val dark = old < 128f
                out[i] = if (dark) 1 else 0
                val e = old - if (dark) 0f else 255f
                fun add(xx: Int, yy: Int, n: Int) {
                    if (xx in 0 until width && yy in 0 until height) {
                        err[yy * width + xx] += e * n * w16
                    }
                }
                add(x + 1, y, 7)
                add(x - 1, y + 1, 3)
                add(x, y + 1, 5)
                add(x + 1, y + 1, 1)
            }
        }
        return out
    }

    fun packMsb(pixels01: ByteArray, width: Int, height: Int): ByteArray {
        val widthBytes = width / 8
        val out = ByteArray(widthBytes * height)
        var si = 0
        var di = 0
        for (y in 0 until height) {
            var x = 0
            while (x < width) {
                var b = 0
                var bit = 0x80
                for (k in 0 until 8) {
                    if (pixels01[si + k].toInt() != 0) b = b or bit
                    bit = bit shr 1
                }
                out[di++] = b.toByte()
                si += 8
                x += 8
            }
        }
        return out
    }
}
