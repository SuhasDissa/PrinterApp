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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
fun PdfPrintScreen(vm: PrinterViewModel, onBack: () -> Unit) {
    var pdf by remember { mutableStateOf<ByteArray?>(null) }
    var pageCount by remember { mutableStateOf(0) }
    var currentPage by remember { mutableStateOf(0) }
    var startPage by remember { mutableStateOf(1) }
    var endPage by remember { mutableStateOf(1) }
    var widthMm by remember { mutableStateOf(PrinterSpec.PRINT_WIDTH_MM) }
    var heightMm by remember { mutableStateOf(64) }
    var scale by remember { mutableStateOf(ScaleMode.FitXy) }
    var rotate by remember { mutableStateOf(0) }
    var halftone by remember { mutableStateOf(HalftoneMode.Image) }
    var dither by remember { mutableStateOf(DitherKind.Jarvis) }
    var threshold by remember { mutableStateOf(128) }
    var copies by remember { mutableStateOf(1) }
    var thumbs by remember { mutableStateOf<List<ByteArray?>>(emptyList()) }
    var preview by remember { mutableStateOf<PackedRaster?>(null) }

    val pick = rememberPdfPicker { bytes ->
        if (bytes != null) {
            pdf = bytes
            val n = PrintMedia.pdfPageCount(bytes)
            pageCount = n
            currentPage = 0
            startPage = 1
            endPage = n.coerceAtLeast(1)
            PrintMedia.pdfPageSize(bytes, 0)?.let { (w, h) ->
                if (w > 0) heightMm = ((h.toFloat() / w) * widthMm).roundToInt().coerceIn(10, 400)
            }
        }
    }

    LaunchedEffect(pdf, pageCount) {
        val bytes = pdf
        if (bytes == null || pageCount <= 0) {
            thumbs = emptyList()
            return@LaunchedEffect
        }
        thumbs = withContext(Dispatchers.Default) {
            (0 until pageCount).map { PrintMedia.pdfThumbnail(bytes, it, 96) }
        }
    }

    LaunchedEffect(pdf, currentPage, widthMm, heightMm, scale, rotate, halftone, threshold, dither) {
        val bytes = pdf ?: run {
            preview = null
            return@LaunchedEffect
        }
        preview = withContext(Dispatchers.Default) {
            PrintMedia.rasterPdfPage(
                bytes, currentPage, widthMm, heightMm, scale, rotate, halftone, threshold, dither
            )
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolHeader("PDF Print", onBack)
        RasterPreview(preview)
        Spacer(Modifier.height(12.dp))
        if (thumbs.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                thumbs.forEachIndexed { i, png ->
                    val bmp = remember(png) { png?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            modifier = Modifier
                                .width(56.dp)
                                .height(72.dp)
                                .border(2.dp, if (i == currentPage) ThermalInk.heat else ThermalInk.platen.copy(alpha = 0.25f))
                                .clickable { currentPage = i },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        MachineButton("Pick PDF", filled = false, onClick = pick)
        Spacer(Modifier.height(8.dp))
        QuantityStepper("Width mm", widthMm, { widthMm = it.coerceIn(8, PrinterSpec.PRINT_WIDTH_MM) }, 8, PrinterSpec.PRINT_WIDTH_MM)
        QuantityStepper("Height mm", heightMm, { heightMm = it.coerceIn(8, 400) }, 8, 400)
        if (pageCount > 0) {
            QuantityStepper("Start page", startPage, { startPage = it.coerceIn(1, pageCount) }, 1, pageCount)
            QuantityStepper("End page", endPage, { endPage = it.coerceIn(startPage, pageCount) }, 1, pageCount)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("Fit XY", scale == ScaleMode.FitXy) { scale = ScaleMode.FitXy }
            Stamp("Center inside", scale == ScaleMode.CenterInside) { scale = ScaleMode.CenterInside }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("0°", rotate == 0) { rotate = 0 }
            Stamp("90°", rotate == 90) { rotate = 90 }
        }
        Spacer(Modifier.height(8.dp))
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
        PrintRow(
            printing = vm.isPrinting,
            enabled = vm.isConnected && pdf != null && pageCount > 0,
            copies = copies,
            onCopies = { copies = it }
        ) {
            val bytes = pdf ?: return@PrintRow
            vm.printPdf(
                pdfBytes = bytes,
                startPage = startPage - 1,
                endPage = endPage - 1,
                widthMm = widthMm,
                heightMm = heightMm,
                scale = scale,
                rotate = rotate,
                halftone = halftone,
                threshold = threshold,
                dither = dither,
                copies = copies
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
