package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.suhasdissa.printerapp.print.LabelElement
import top.suhasdissa.printerapp.print.LabelKind
import top.suhasdissa.printerapp.print.PrintMedia
import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.PrinterSpec
import kotlin.math.roundToInt

@Composable
fun CreateLabelScreen(vm: PrinterViewModel, onBack: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("Label") }
    var widthMm by remember { mutableStateOf(40) }
    var heightMm by remember { mutableStateOf(30) }
    OnBack(enabled = step == 1) { step = 0 }
    if (step == 0) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            ToolHeader("Create Label", onBack)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name") },
                colors = fieldColors()
            )
            Spacer(Modifier.height(8.dp))
            QuantityStepper("Width mm", widthMm, { widthMm = it.coerceIn(10, PrinterSpec.PRINT_WIDTH_MM) }, 10, PrinterSpec.PRINT_WIDTH_MM)
            QuantityStepper("Height mm", heightMm, { heightMm = it.coerceIn(10, 200) }, 10, 200)
            Spacer(Modifier.height(16.dp))
            MachineButton("Continue", filled = true, modifier = Modifier.fillMaxWidth(), onClick = { step = 1 })
        }
    } else {
        LabelCanvasScreen(
            vm = vm,
            name = name,
            widthMm = widthMm,
            heightMm = heightMm,
            onBack = { step = 0 }
        )
    }
}

@Composable
private fun LabelCanvasScreen(
    vm: PrinterViewModel,
    name: String,
    widthMm: Int,
    heightMm: Int,
    onBack: () -> Unit
) {
    var elements by remember { mutableStateOf(listOf<LabelElement>()) }
    var selected by remember { mutableStateOf(-1) }
    var copies by remember { mutableStateOf(1) }
    var nextId by remember { mutableStateOf(1) }
    val pickImage = rememberImagePicker { bytes ->
        if (bytes != null) {
            val id = "e${nextId++}"
            elements = elements + LabelElement(
                id = id,
                kind = LabelKind.Image,
                xMm = 4f,
                yMm = 4f,
                wMm = 20f,
                hMm = 20f,
                image = bytes
            )
            selected = elements.lastIndex
        }
    }

    fun add(kind: LabelKind) {
        val id = "e${nextId++}"
        val el = when (kind) {
            LabelKind.Text -> LabelElement(id, kind, 4f, 4f, 28f, 8f, text = "Text", fontSize = 24)
            LabelKind.Barcode -> LabelElement(id, kind, 4f, 10f, 32f, 12f, payload = "12345678", barcodeKind = BarcodeKind.CODE128)
            LabelKind.Qr -> LabelElement(id, kind, 4f, 4f, 16f, 16f, payload = "PrinterApp")
            LabelKind.Line -> LabelElement(id, kind, 2f, heightMm / 2f, (widthMm - 4).toFloat(), 1f)
            LabelKind.Image -> return
        }
        elements = elements + el
        selected = elements.lastIndex
    }

    fun update(i: Int, el: LabelElement) {
        elements = elements.toMutableList().also { it[i] = el }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolHeader(name.ifBlank { "Create Label" }, onBack)
        LabelPaper(
            widthMm = widthMm,
            heightMm = heightMm,
            elements = elements,
            selected = selected,
            onSelect = { selected = it },
            onMove = { i, dx, dy ->
                update(i, elements[i].moved(dx, dy, widthMm.toFloat(), heightMm.toFloat()))
            },
            onResize = { i, dw, dh ->
                update(i, elements[i].resized(dw, dh, widthMm.toFloat(), heightMm.toFloat()))
            }
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("Text", false) { add(LabelKind.Text) }
            Stamp("Barcode", false) { add(LabelKind.Barcode) }
            Stamp("QR", false) { add(LabelKind.Qr) }
            Stamp("Image", false, onClick = pickImage)
            Stamp("Line", false) { add(LabelKind.Line) }
        }
        Spacer(Modifier.height(8.dp))
        if (selected in elements.indices) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Stamp("Delete", false) {
                    elements = elements.toMutableList().also { it.removeAt(selected) }
                    selected = -1
                }
                Stamp("Duplicate", false) {
                    val src = elements[selected]
                    elements = elements + src.copy(
                        id = "e${nextId++}",
                        xMm = (src.xMm + 2f).coerceAtMost((widthMm - src.wMm).coerceAtLeast(0f)),
                        yMm = (src.yMm + 2f).coerceAtMost((heightMm - src.hMm).coerceAtLeast(0f))
                    )
                    selected = elements.lastIndex
                }
                Stamp("Rotate 90°", false) {
                    val src = elements[selected]
                    update(selected, src.copy(rotation = (src.rotation + 90) % 360))
                }
            }
            val el = elements[selected]
            Spacer(Modifier.height(8.dp))
            when (el.kind) {
                LabelKind.Text -> {
                    OutlinedTextField(
                        value = el.text,
                        onValueChange = { update(selected, el.copy(text = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Text") },
                        colors = fieldColors()
                    )
                    Stamp("Bold", el.bold) { update(selected, el.copy(bold = !el.bold)) }
                    Text("Size  ${el.fontSize}", color = ThermalInk.platen, fontSize = 12.sp)
                    Slider(
                        value = el.fontSize.toFloat(),
                        onValueChange = { update(selected, el.copy(fontSize = it.toInt().coerceIn(12, 72))) },
                        valueRange = 12f..72f,
                        colors = SliderDefaults.colors(
                            thumbColor = ThermalInk.heat,
                            activeTrackColor = ThermalInk.heat,
                            inactiveTrackColor = ThermalInk.paperWell
                        )
                    )
                }
                LabelKind.Barcode -> {
                    OutlinedTextField(
                        value = el.payload,
                        onValueChange = { update(selected, el.copy(payload = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Barcode data") },
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stamp("CODE128", el.barcodeKind == BarcodeKind.CODE128) {
                            update(selected, el.copy(barcodeKind = BarcodeKind.CODE128))
                        }
                        Stamp("CODE39", el.barcodeKind == BarcodeKind.CODE39) {
                            update(selected, el.copy(barcodeKind = BarcodeKind.CODE39))
                        }
                        Stamp("EAN13", el.barcodeKind == BarcodeKind.EAN13) {
                            update(selected, el.copy(barcodeKind = BarcodeKind.EAN13))
                        }
                    }
                }
                LabelKind.Qr -> {
                    OutlinedTextField(
                        value = el.payload,
                        onValueChange = { update(selected, el.copy(payload = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("QR payload") },
                        colors = fieldColors()
                    )
                }
                LabelKind.Image, LabelKind.Line -> {}
            }
        }
        PrintRow(
            printing = vm.isPrinting,
            enabled = vm.isConnected,
            copies = copies,
            onCopies = { copies = it }
        ) {
            vm.printLabel(widthMm, heightMm, elements, copies)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LabelPaper(
    widthMm: Int,
    heightMm: Int,
    elements: List<LabelElement>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onMove: (Int, Float, Float) -> Unit,
    onResize: (Int, Float, Float) -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val maxW = maxWidth
        val paperW = (widthMm * 8).dp
        val paperH = (heightMm * 8).dp
        val scale = if (paperW > maxW) maxW / paperW else 1f
        Box(
            Modifier
                .width(paperW * scale)
                .height(paperH * scale)
                .background(ThermalInk.slip)
                .border(1.dp, ThermalInk.platen.copy(alpha = 0.35f))
                .clipToBounds()
        ) {
            elements.forEachIndexed { i, el ->
                val x = (el.xMm * 8 * scale).dp
                val y = (el.yMm * 8 * scale).dp
                val w = (el.wMm * 8 * scale).dp
                val h = (el.hMm * 8 * scale).dp
                Box(
                    Modifier
                        .offset { IntOffset(x.roundToPx(), y.roundToPx()) }
                        .size(w, h)
                        .graphicsLayer { rotationZ = el.rotation.toFloat() }
                        .then(
                            if (i == selected) Modifier.border(1.dp, ThermalInk.heat)
                            else Modifier
                        )
                        .pointerInput(el.id, scale) {
                            detectDragGestures(
                                onDragStart = { onSelect(i) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    val dxMm = with(density) { amount.x.toDp().value / (8f * scale) }
                                    val dyMm = with(density) { amount.y.toDp().value / (8f * scale) }
                                    onMove(i, dxMm, dyMm)
                                }
                            )
                        }
                ) {
                    LabelElementBody(el)
                    if (i == selected) {
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(14.dp)
                                .background(ThermalInk.heat)
                                .pointerInput(el.id, scale) {
                                    detectDragGestures { change, amount ->
                                        change.consume()
                                        val dw = with(density) { amount.x.toDp().value / (8f * scale) }
                                        val dh = with(density) { amount.y.toDp().value / (8f * scale) }
                                        onResize(i, dw, dh)
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelElementBody(el: LabelElement) {
    when (el.kind) {
        LabelKind.Text -> {
            Text(
                el.text.ifBlank { " " },
                color = ThermalInk.ink,
                fontSize = el.fontSize.sp,
                fontWeight = if (el.bold) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.fillMaxSize().padding(2.dp)
            )
        }
        LabelKind.Barcode -> {
            val bmp = remember(el.payload, el.barcodeKind, el.wMm, el.hMm) {
                PrintMedia.barcodeImage(
                    el.barcodeKind,
                    el.payload,
                    (el.wMm * 8).roundToInt().coerceAtLeast(8),
                    (el.hMm * 8).roundToInt().coerceAtLeast(8)
                )
            }
            if (bmp != null) {
                Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
        }
        LabelKind.Qr -> {
            val bmp = remember(el.payload, el.wMm, el.hMm) {
                val side = (minOf(el.wMm, el.hMm) * 8).roundToInt().coerceAtLeast(8)
                PrintMedia.qrImage(el.payload, side)
            }
            if (bmp != null) {
                Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
        LabelKind.Image -> {
            val bmp = remember(el.image) {
                el.image?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
            }
            if (bmp != null) {
                Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
        LabelKind.Line -> {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(vertical = 2.dp)
                    .background(ThermalInk.ink)
            )
        }
    }
}
