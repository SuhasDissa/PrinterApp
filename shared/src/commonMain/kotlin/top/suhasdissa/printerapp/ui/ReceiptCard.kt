package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ReceiptCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .shadow(6.dp, ambientColor = ThermalInk.ink.copy(alpha = 0.18f))
            .background(ThermalInk.slip)
            .border(1.dp, ThermalInk.platen.copy(alpha = 0.16f))
            .heightIn(min = 72.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
        Spacer(Modifier.height(8.dp))
        TearEdge()
    }
}

@Composable
fun TearEdge() {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val dash = 7.dp.toPx()
        val gap = 5.dp.toPx()
        var x = 0f
        val y = 3.dp.toPx()
        while (x < size.width) {
            val x2 = (x + dash).coerceAtMost(size.width)
            drawLine(
                color = ThermalInk.platen.copy(alpha = 0.55f),
                start = Offset(x, y),
                end = Offset(x2, y),
                strokeWidth = 2.dp.toPx()
            )
            x += dash + gap
        }
        var cx = 6.dp.toPx()
        val r = 3.2.dp.toPx()
        while (cx < size.width) {
            drawCircle(
                color = ThermalInk.paperWell,
                radius = r,
                center = Offset(cx, size.height - r * 0.2f)
            )
            cx += r * 2.4f
        }
    }
}

@Composable
fun ReceiptLine(
    text: String,
    align: TextAlign = TextAlign.Start,
    bold: Boolean = false,
    large: Boolean = false
) {
    Text(
        text = text.ifBlank { " " },
        modifier = Modifier.fillMaxWidth(),
        color = ThermalInk.ink,
        fontSize = if (large) 20.sp else 13.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = align,
        lineHeight = if (large) 24.sp else 18.sp
    )
}
