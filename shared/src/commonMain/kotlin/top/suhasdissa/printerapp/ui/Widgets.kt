package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.suhasdissa.printerapp.print.PrintMedia
import top.suhasdissa.printerapp.printer.PackedRaster

val ControlShape = RoundedCornerShape(12.dp)
val ChipShape = RoundedCornerShape(20.dp)
val CardShape = RoundedCornerShape(16.dp)

@Composable
fun ToolHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Back" }
        ) {
            Canvas(Modifier.size(22.dp)) {
                val s = size.minDimension
                drawLine(
                    ThermalInk.ink,
                    Offset(s * 0.62f, s * 0.18f),
                    Offset(s * 0.28f, s * 0.5f),
                    strokeWidth = s * 0.12f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    ThermalInk.ink,
                    Offset(s * 0.28f, s * 0.5f),
                    Offset(s * 0.62f, s * 0.82f),
                    strokeWidth = s * 0.12f,
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            title,
            color = ThermalInk.ink,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
fun Stamp(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) ThermalInk.heat else ThermalInk.paperWell
    val fg = if (selected) ThermalInk.slip else ThermalInk.ink
    Box(
        Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(ChipShape)
            .background(bg)
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, ThermalInk.platen.copy(alpha = 0.22f), ChipShape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = fg,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ThermalInk.heat,
    unfocusedBorderColor = ThermalInk.platen.copy(alpha = 0.28f),
    focusedLabelColor = ThermalInk.heat,
    unfocusedLabelColor = ThermalInk.platen,
    cursorColor = ThermalInk.heat,
    focusedTextColor = ThermalInk.ink,
    unfocusedTextColor = ThermalInk.ink,
    focusedContainerColor = ThermalInk.slip,
    unfocusedContainerColor = ThermalInk.slip
)

@Composable
fun QuantityStepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    min: Int = 1,
    max: Int = 400
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = ThermalInk.platen, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            Modifier
                .clip(ControlShape)
                .background(ThermalInk.paperWell)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onChange((value - 1).coerceIn(min, max)) },
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Decrease $label" }
            ) {
                Text("−", color = ThermalInk.ink, fontSize = 22.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                "$value",
                modifier = Modifier.width(44.dp),
                color = ThermalInk.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            IconButton(
                onClick = { onChange((value + 1).coerceIn(min, max)) },
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Increase $label" }
            ) {
                Text("+", color = ThermalInk.ink, fontSize = 22.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ThresholdSlider(value: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text("Threshold  $value", color = ThermalInk.platen, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(64, 192)) },
            valueRange = 64f..192f,
            colors = SliderDefaults.colors(
                thumbColor = ThermalInk.heat,
                activeTrackColor = ThermalInk.heat,
                inactiveTrackColor = ThermalInk.paperWell
            )
        )
    }
}

@Composable
fun RasterPreview(raster: PackedRaster?, modifier: Modifier = Modifier) {
    val bitmap: ImageBitmap? = remember(raster) {
        raster?.let { PrintMedia.packedPreview(it) }
    }
    ReceiptCard(modifier) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Print preview",
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth
            )
        } else {
            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
fun PrintRow(
    printing: Boolean,
    enabled: Boolean,
    copies: Int,
    onCopies: (Int) -> Unit,
    onPrint: () -> Unit
) {
    QuantityStepper("Copies", copies, onCopies, min = 1, max = 50)
    Spacer(Modifier.height(8.dp))
    MachineButton(
        text = if (printing) "Printing" else "Print",
        filled = true,
        enabled = enabled && !printing,
        loading = printing,
        modifier = Modifier.fillMaxWidth(),
        onClick = onPrint
    )
}

@Composable
fun SectionHint(text: String) {
    Text(
        text,
        color = ThermalInk.platenSoft,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
fun MachineButton(
    text: String,
    filled: Boolean,
    enabled: Boolean = true,
    loading: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = if (filled) {
        ButtonDefaults.buttonColors(
            containerColor = ThermalInk.heat,
            contentColor = ThermalInk.slip,
            disabledContainerColor = ThermalInk.paperWell,
            disabledContentColor = ThermalInk.platenSoft
        )
    } else {
        ButtonDefaults.outlinedButtonColors(
            contentColor = ThermalInk.platen,
            disabledContentColor = ThermalInk.platenSoft
        )
    }
    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = if (filled) ThermalInk.slip else ThermalInk.heat,
                    strokeWidth = 2.dp
                )
            }
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
            shape = ControlShape,
            colors = colors,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
            shape = ControlShape,
            colors = colors,
            border = BorderStroke(1.dp, ThermalInk.platen.copy(alpha = 0.35f)),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) { content() }
    }
}
