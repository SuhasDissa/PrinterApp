package top.suhasdissa.printerapp

import top.suhasdissa.printerapp.printer.EscPos
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedLogicAndroidHostTest {

    @Test
    fun escPosInitStartsWithEscAt() {
        val bytes = EscPos().init().toByteArray()
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])
    }
}
