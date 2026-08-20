package top.suhasdissa.printerapp

import top.suhasdissa.printerapp.printer.DitherKind
import top.suhasdissa.printerapp.printer.EscPos
import top.suhasdissa.printerapp.printer.HalftoneMode
import top.suhasdissa.printerapp.printer.MonoRaster
import top.suhasdissa.printerapp.printer.PackedRaster
import top.suhasdissa.printerapp.printer.Tspl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedCommonTest {

    @Test
    fun escPosInitStartsWithEscAt() {
        val bytes = EscPos().init().toByteArray()
        assertTrue(bytes.size >= 2)
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])
    }

    @Test
    fun tsplJobStartsWithSizeAndInvertsBits() {
        val packed = PackedRaster(byteArrayOf(0xFF.toByte(), 0x00), 8, 2)
        val job = Tspl.bitmapJob(40, 30, packed, density = 8, speed = "01")
        val ascii = job.decodeToString().substringBefore("BITMAP")
        assertTrue(ascii.startsWith("SIZE 40 mm,30 mm\n"))
        assertTrue(ascii.contains("SPEED 01\n"))
        assertTrue(ascii.contains("DENSITY 8\n"))
        assertTrue(ascii.contains("CLS\n"))
        assertTrue(ascii.contains("DIRECTION 0\n"))
        val header = "BITMAP 0,0,1,2,0,".encodeToByteArray()
        val idx = job.indexOfSlice(header)
        assertTrue(idx >= 0)
        assertEquals(0x00.toByte(), job[idx + header.size])
        assertEquals(0xFF.toByte(), job[idx + header.size + 1])
    }

    @Test
    fun monoRasterPacksMsbLeftBlack() {
        val luma = IntArray(8) { if (it < 4) 0 else 255 }
        val r = MonoRaster.fromLuma(luma, 8, 1, HalftoneMode.Text, 128, DitherKind.Jarvis)
        assertEquals(1, r.data.size)
        assertEquals(0xF0.toByte(), r.data[0])
    }

    private fun ByteArray.indexOfSlice(slice: ByteArray): Int {
        if (slice.size > size) return -1
        for (i in 0..size - slice.size) {
            var ok = true
            for (j in slice.indices) {
                if (this[i + j] != slice[j]) {
                    ok = false
                    break
                }
            }
            if (ok) return i
        }
        return -1
    }
}
