package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun NavGlyph(kind: AppTab, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val s = size.minDimension
        when (kind) {
            AppTab.Connect -> {
                drawCircle(tint, s * 0.12f, Offset(s * 0.22f, s * 0.5f))
                drawCircle(tint, s * 0.12f, Offset(s * 0.78f, s * 0.5f))
                drawLine(tint, Offset(s * 0.34f, s * 0.5f), Offset(s * 0.66f, s * 0.5f), s * 0.08f)
                drawArc(
                    tint, -50f, 100f, false,
                    topLeft = Offset(s * 0.08f, s * 0.18f),
                    size = Size(s * 0.84f, s * 0.64f),
                    style = Stroke(s * 0.07f)
                )
            }
            AppTab.Home -> {
                val gap = s * 0.08f
                val tile = s * 0.34f
                drawRoundRect(tint, Offset(s * 0.12f, s * 0.12f), Size(tile, tile), CornerRadius(s * 0.04f))
                drawRoundRect(tint, Offset(s * 0.12f + tile + gap, s * 0.12f), Size(tile, tile), CornerRadius(s * 0.04f))
                drawRoundRect(tint, Offset(s * 0.12f, s * 0.12f + tile + gap), Size(tile, tile), CornerRadius(s * 0.04f))
                drawRoundRect(tint, Offset(s * 0.12f + tile + gap, s * 0.12f + tile + gap), Size(tile, tile), CornerRadius(s * 0.04f))
            }
        }
    }
}

enum class AppTab(val label: String) {
    Connect("Connect"),
    Home("Home")
}
