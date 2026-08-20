package top.suhasdissa.printerapp.printer

/**
 * ESC/POS command builder for PT210L / POS58 clones.
 * Pure Kotlin: no android.graphics, no java.io.
 */
class EscPos(
    private val maxDots: Int = PrinterSpec.MAX_DOTS
) {
    private val out = ByteBuf()

    fun bytes(): ByteArray = out.toByteArray()
    fun toByteArray(): ByteArray = bytes()
    fun clear() { out.clear() }

    fun raw(vararg data: Int): EscPos {
        out.write(ByteArray(data.size) { data[it].toByte() })
        return this
    }

    fun raw(data: ByteArray): EscPos {
        out.write(data)
        return this
    }

    fun init(): EscPos = raw(0x1B, 0x40)

    fun lf(): EscPos = raw(0x0A)

    fun feed(lines: Int): EscPos = raw(0x1B, 0x64, lines)
    fun feedLines(n: Int): EscPos = feed(n)
    fun feedDots(n: Int): EscPos = raw(0x1B, 0x4A, n)

    fun align(align: TextAlign): EscPos = raw(
        0x1B, 0x61,
        when (align) {
            TextAlign.LEFT -> 0
            TextAlign.CENTER -> 1
            TextAlign.RIGHT -> 2
        }
    )

    /** Character size. [width] and [height] are 1–8 (GS !). */
    fun size(width: Int = 1, height: Int = 1): EscPos {
        val w = (width - 1).coerceIn(0, 7)
        val h = (height - 1).coerceIn(0, 7)
        return raw(0x1D, 0x21, (w shl 4) or h)
    }

    /** ESC ! n — Font A/B + emphasize + double H/W + underline. */
    fun printMode(
        fontB: Boolean = false,
        bold: Boolean = false,
        doubleHeight: Boolean = false,
        doubleWidth: Boolean = false,
        underline: Boolean = false
    ): EscPos {
        var n = 0
        if (fontB) n = n or 0x01
        if (bold) n = n or 0x08
        if (doubleHeight) n = n or 0x10
        if (doubleWidth) n = n or 0x20
        if (underline) n = n or 0x80
        return raw(0x1B, 0x21, n)
    }

    fun text(s: String): EscPos {
        raw(encodeText(s))
        return this
    }

    fun textLn(s: String): EscPos = text(s).lf()

    fun cut(full: Boolean = false): EscPos =
        if (full) raw(0x1D, 0x56, 0x00) else raw(0x1D, 0x56, 0x42, 0x00)

    fun gsFf(): EscPos = raw(0x1D, 0x0C)

    /**
     * Raster image GS v 0. [mono] is packed 1bpp, MSB leftmost, 1 = black.
     * [widthDots] must be a multiple of 8 and ≤ [maxDots].
     * Eleph uses [mode] = 0x30 (ASCII '0'); binary 0 is also accepted.
     */
    fun raster(mono: ByteArray, widthDots: Int, height: Int, mode: Int = 0): EscPos {
        val w = ((widthDots + 7) / 8) * 8
        require(w in 8..maxDots) { "widthDots=$widthDots not in 8..$maxDots" }
        val widthBytes = w / 8
        require(mono.size >= widthBytes * height) { "raster data too short" }
        raw(
            0x1D, 0x76, 0x30, mode,
            widthBytes and 0xFF, widthBytes shr 8,
            height and 0xFF, height shr 8
        )
        raw(mono.copyOf(widthBytes * height))
        return this
    }

    enum class BarcodeType(val m: Int) {
        UPC_A(65), UPC_E(66), EAN13(67), EAN8(68),
        CODE39(69), ITF(70), CODABAR(71), CODE93(72), CODE128(73)
    }

    fun barcode(
        type: BarcodeType,
        data: String,
        moduleWidth: Int = 2,
        height: Int = 80,
        hri: Int = 2
    ): EscPos {
        raw(0x1D, 0x77, moduleWidth.coerceIn(2, 6))
        raw(0x1D, 0x68, height.coerceIn(1, 255))
        raw(0x1D, 0x48, hri.coerceIn(0, 3))
        val payload = encodeBarcodePayload(type, data)
        raw(0x1D, 0x6B, type.m, payload.size)
        raw(payload)
        return this
    }

    enum class QrEc(val code: Int) { L(0x4C), M(0x4D), Q(0x51), H(0x48) }

    /** OEM 2D command: GS Z 2 + ESC Z. */
    fun qr(data: String, moduleSize: Int = 5, ec: QrEc = QrEc.M, version: Int = 0): EscPos {
        val payload = latin1(data)
        raw(0x1D, 0x5A, 0x02)
        raw(
            0x1B, 0x5A,
            version,
            ec.code,
            moduleSize.coerceIn(1, 16),
            payload.size and 0xFF,
            payload.size shr 8
        )
        raw(payload)
        return this
    }

    fun dleEot(n: Int): EscPos = raw(0x10, 0x04, n)
    fun autoStatusBack(n: Int = 0): EscPos = raw(0x1D, 0x61, n)

    companion object {
        fun encodeBarcodePayload(type: BarcodeType, data: String): ByteArray {
            if (type != BarcodeType.CODE128) return latin1(data)
            return encodeCode128(data)
        }

        fun encodeCode128(data: String): ByteArray {
            val out = ArrayList<Byte>(data.length + 8)
            var inC = false
            fun startB() {
                out.add('{'.code.toByte())
                out.add('B'.code.toByte())
                inC = false
            }
            fun startC() {
                out.add('{'.code.toByte())
                out.add('C'.code.toByte())
                inC = true
            }
            var i = 0
            var started = false
            while (i < data.length) {
                var digitsLeft = 0
                while (i + digitsLeft < data.length && data[i + digitsLeft].isDigit()) {
                    digitsLeft++
                }
                if (digitsLeft >= 8 && digitsLeft % 2 == 0 || (inC && digitsLeft >= 2 && digitsLeft % 2 == 0)) {
                    if (!inC) startC()
                    else if (!started) startC()
                    started = true
                    val a = data[i] - '0'
                    val b = data[i + 1] - '0'
                    out.add((a * 10 + b).toByte())
                    i += 2
                } else {
                    if (!started || inC) startB()
                    started = true
                    out.add(data[i].code.toByte())
                    i++
                }
            }
            if (!started) startB()
            return out.toByteArray()
        }

        private fun latin1(s: String): ByteArray {
            val out = ByteArray(s.length)
            for (i in s.indices) {
                out[i] = (s[i].code and 0xFF).toByte()
            }
            return out
        }
    }
}

private class ByteBuf {
    private var buf = ByteArray(256)
    private var size = 0

    fun write(data: ByteArray) {
        ensure(data.size)
        data.copyInto(buf, size)
        size += data.size
    }

    fun toByteArray(): ByteArray = buf.copyOf(size)

    fun clear() {
        size = 0
    }

    private fun ensure(n: Int) {
        if (size + n > buf.size) {
            buf = buf.copyOf(maxOf(buf.size * 2, size + n))
        }
    }
}
