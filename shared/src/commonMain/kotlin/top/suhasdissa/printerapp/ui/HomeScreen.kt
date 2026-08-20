package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class PrintTool(val title: String) {
    PhotoPrint("Photo Print"),
    TextEditing("Text editing"),
    PdfPrint("PDF Print"),
    CreateLabel("Create Label")
}

@Composable
fun HomeScreen(onOpen: (PrintTool) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "Print",
            color = ThermalInk.ink,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp
        )
        Text(
            "Local tools for 58 mm thermal paper.",
            color = ThermalInk.platenSoft,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ToolTile(PrintTool.PhotoPrint, Modifier.weight(1f), onOpen)
            ToolTile(PrintTool.TextEditing, Modifier.weight(1f), onOpen)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ToolTile(PrintTool.PdfPrint, Modifier.weight(1f), onOpen)
            ToolTile(PrintTool.CreateLabel, Modifier.weight(1f), onOpen)
        }
    }
}

@Composable
private fun ToolTile(tool: PrintTool, modifier: Modifier, onOpen: (PrintTool) -> Unit) {
    Column(
        modifier
            .aspectRatio(1f)
            .clip(CardShape)
            .background(ThermalInk.slip)
            .border(1.dp, ThermalInk.platen.copy(alpha = 0.14f), CardShape)
            .clickable { onOpen(tool) }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(Modifier.height(40.dp).fillMaxWidth()) {
            drawToolGlyph(tool, ThermalInk.heat)
        }
        Text(
            tool.title,
            color = ThermalInk.ink,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}

private fun DrawScope.drawToolGlyph(tool: PrintTool, tint: Color) {
    val s = size.minDimension
    when (tool) {
        PrintTool.PhotoPrint -> {
            drawRoundRect(tint, Offset(s * 0.08f, s * 0.16f), Size(s * 0.84f, s * 0.68f), CornerRadius(s * 0.06f), Stroke(s * 0.07f))
            drawCircle(tint, s * 0.08f, Offset(s * 0.32f, s * 0.4f))
            drawLine(tint, Offset(s * 0.18f, s * 0.72f), Offset(s * 0.48f, s * 0.48f), s * 0.07f)
            drawLine(tint, Offset(s * 0.48f, s * 0.48f), Offset(s * 0.82f, s * 0.72f), s * 0.07f)
        }
        PrintTool.TextEditing -> {
            drawLine(tint, Offset(s * 0.1f, s * 0.28f), Offset(s * 0.9f, s * 0.28f), s * 0.08f)
            drawLine(tint, Offset(s * 0.1f, s * 0.5f), Offset(s * 0.72f, s * 0.5f), s * 0.08f)
            drawLine(tint, Offset(s * 0.1f, s * 0.72f), Offset(s * 0.55f, s * 0.72f), s * 0.08f)
        }
        PrintTool.PdfPrint -> {
            drawRoundRect(tint, Offset(s * 0.22f, s * 0.1f), Size(s * 0.56f, s * 0.8f), CornerRadius(s * 0.04f), Stroke(s * 0.07f))
            drawLine(tint, Offset(s * 0.34f, s * 0.32f), Offset(s * 0.66f, s * 0.32f), s * 0.06f)
            drawLine(tint, Offset(s * 0.34f, s * 0.48f), Offset(s * 0.58f, s * 0.48f), s * 0.06f)
            drawLine(tint, Offset(s * 0.34f, s * 0.64f), Offset(s * 0.62f, s * 0.64f), s * 0.06f)
        }
        PrintTool.CreateLabel -> {
            drawRoundRect(tint, Offset(s * 0.12f, s * 0.22f), Size(s * 0.76f, s * 0.56f), CornerRadius(s * 0.04f), Stroke(s * 0.07f))
            drawLine(tint, Offset(s * 0.28f, s * 0.42f), Offset(s * 0.72f, s * 0.42f), s * 0.06f)
            drawLine(tint, Offset(s * 0.28f, s * 0.58f), Offset(s * 0.52f, s * 0.58f), s * 0.06f)
        }
    }
}
