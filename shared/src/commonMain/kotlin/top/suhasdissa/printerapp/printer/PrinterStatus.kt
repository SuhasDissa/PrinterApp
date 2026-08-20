package top.suhasdissa.printerapp.printer

data class PrinterStatus(
    val raw: ByteArray,
    val paperOut: Boolean,
    val coverOpen: Boolean,
    val error: Boolean
) {
    companion object {
        fun fromDleEot4(b: Byte): PrinterStatus {
            val v = b.toInt() and 0xFF
            return PrinterStatus(
                raw = byteArrayOf(b),
                paperOut = (v and 0x60) != 0,
                coverOpen = false,
                error = false
            )
        }

        fun fromGsA(raw: ByteArray): PrinterStatus? {
            if (raw.size < 3) return null
            val b0 = raw[0].toInt() and 0xFF
            val b1 = raw[1].toInt() and 0xFF
            val b2 = raw[2].toInt() and 0xFF
            return PrinterStatus(
                raw = raw.copyOf(minOf(4, raw.size)),
                paperOut = (b2 and 0x0C) == 0x0C,
                coverOpen = (b0 and 0x20) != 0,
                error = (b1 and 0x48) != 0
            )
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PrinterStatus) return false
        return paperOut == other.paperOut && coverOpen == other.coverOpen &&
            error == other.error && raw.contentEquals(other.raw)
    }

    override fun hashCode(): Int {
        var result = raw.contentHashCode()
        result = 31 * result + paperOut.hashCode()
        result = 31 * result + coverOpen.hashCode()
        result = 31 * result + error.hashCode()
        return result
    }
}
