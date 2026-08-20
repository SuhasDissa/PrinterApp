package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.suhasdissa.printerapp.print.PrintMedia
import top.suhasdissa.printerapp.print.ScaleMode
import top.suhasdissa.printerapp.printer.DitherKind
import top.suhasdissa.printerapp.printer.HalftoneMode
import top.suhasdissa.printerapp.printer.PackedRaster
import top.suhasdissa.printerapp.printer.PrinterSpec
import kotlin.math.roundToInt

@Composable
fun PhotoPrintScreen(vm: PrinterViewModel, onBack: () -> Unit) {
    var images by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var selected by remember { mutableStateOf(0) }
    var widthMm by remember { mutableStateOf(PrinterSpec.PRINT_WIDTH_MM) }
    var heightMm by remember { mutableStateOf(48) }
    var scale by remember { mutableStateOf(ScaleMode.FitXy) }
    var rotate by remember { mutableStateOf(0) }
    var mirror by remember { mutableStateOf(false) }
    var halftone by remember { mutableStateOf(HalftoneMode.Image) }
    var dither by remember { mutableStateOf(DitherKind.Jarvis) }
    var threshold by remember { mutableStateOf(128) }
    var copies by remember { mutableStateOf(1) }
    var labelMode by remember { mutableStateOf(false) }
    var startIndex by remember { mutableStateOf(1) }
    var endIndex by remember { mutableStateOf(1) }
    var preview by remember { mutableStateOf<PackedRaster?>(null) }

    val pick = rememberImagesPicker { picked ->
        if (picked.isNotEmpty()) {
            images = picked
            selected = 0
            startIndex = 1
            endIndex = picked.size
            PrintMedia.imageSize(picked[0])?.let { (w, h) ->
                val aspect = if (rotate == 90) w.toFloat() / h else h.toFloat() / w
                heightMm = (aspect * widthMm).roundToInt().coerceIn(10, 300)
            }
        }
    }

    LaunchedEffect(images, selected, widthMm, heightMm, scale, rotate, mirror, halftone, threshold, dither) {
        val src = images.getOrNull(selected) ?: run {
            preview = null
            return@LaunchedEffect
        }
        preview = withContext(Dispatchers.Default) {
            PrintMedia.rasterPhoto(src, widthMm, heightMm, scale, rotate, mirror, halftone, threshold, dither)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolHeader("Photo Print", onBack)
        RasterPreview(preview)
        Spacer(Modifier.height(12.dp))
        if (images.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                images.forEachIndexed { i, bytes ->
                    val thumb = remember(bytes) { runCatching { bytes.decodeToImageBitmap() }.getOrNull() }
                    if (thumb != null) {
                        Image(
                            bitmap = thumb,
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .border(2.dp, if (i == selected) ThermalInk.heat else ThermalInk.platen.copy(alpha = 0.25f))
                                .clickable { selected = i },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        MachineButton("Pick images", filled = false, onClick = pick)
        Spacer(Modifier.height(8.dp))
        QuantityStepper("Width mm", widthMm, { widthMm = it.coerceIn(8, PrinterSpec.PRINT_WIDTH_MM) }, 8, PrinterSpec.PRINT_WIDTH_MM)
        QuantityStepper("Height mm", heightMm, { heightMm = it.coerceIn(8, 300) }, 8, 300)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("Fit XY", scale == ScaleMode.FitXy) { scale = ScaleMode.FitXy }
            Stamp("Center inside", scale == ScaleMode.CenterInside) { scale = ScaleMode.CenterInside }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("0°", rotate == 0) { rotate = 0 }
            Stamp("90°", rotate == 90) { rotate = 90 }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Mirror", color = ThermalInk.platen, fontSize = 13.sp)
            Switch(
                checked = mirror,
                onCheckedChange = { mirror = it },
                colors = SwitchDefaults.colors(checkedTrackColor = ThermalInk.heat)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("Text", halftone == HalftoneMode.Text) { halftone = HalftoneMode.Text }
            Stamp("Image", halftone == HalftoneMode.Image) { halftone = HalftoneMode.Image }
        }
        if (halftone == HalftoneMode.Text) {
            ThresholdSlider(threshold) { threshold = it }
        } else {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Stamp("Jarvis", dither == DitherKind.Jarvis) { dither = DitherKind.Jarvis }
                Stamp("Floyd–Steinberg", dither == DitherKind.FloydSteinberg) { dither = DitherKind.FloydSteinberg }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("Continuous", !labelMode) { labelMode = false }
            Stamp("Label", labelMode) { labelMode = true }
        }
        if (images.size > 1) {
            QuantityStepper("Start", startIndex, { startIndex = it.coerceIn(1, images.size) }, 1, images.size)
            QuantityStepper("End", endIndex, { endIndex = it.coerceIn(startIndex, images.size) }, 1, images.size)
        }
        PrintRow(
            printing = vm.isPrinting,
            enabled = vm.isConnected && images.isNotEmpty(),
            copies = copies,
            onCopies = { copies = it }
        ) {
            vm.printPhotos(
                images = images,
                startIndex = startIndex - 1,
                endIndex = endIndex - 1,
                widthMm = widthMm,
                heightMm = heightMm,
                scale = scale,
                rotate = rotate,
                mirror = mirror,
                halftone = halftone,
                threshold = threshold,
                dither = dither,
                copies = copies,
                labelMode = labelMode
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
