package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.suhasdissa.printerapp.print.PrintMedia
import top.suhasdissa.printerapp.print.ReceiptBlock
import top.suhasdissa.printerapp.print.ReceiptFontSize
import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.PackedRaster
import top.suhasdissa.printerapp.printer.TextAlign

@Composable
fun TextEditingScreen(vm: PrinterViewModel, onBack: () -> Unit) {
    var blocks by remember { mutableStateOf(listOf<ReceiptBlock>()) }
    var selected by remember { mutableStateOf(-1) }
    var copies by remember { mutableStateOf(1) }
    var preview by remember { mutableStateOf<PackedRaster?>(null) }
    var nextId by remember { mutableStateOf(1) }
    val pickImage = rememberImagePicker { bytes ->
        if (bytes != null) {
            val id = "b${nextId++}"
            blocks = blocks + ReceiptBlock.Image(id, bytes)
            selected = blocks.lastIndex
        }
    }

    LaunchedEffect(blocks) {
        preview = withContext(Dispatchers.Default) {
            if (blocks.isEmpty()) null else PrintMedia.rasterReceipt(blocks)
        }
    }

    fun add(block: ReceiptBlock) {
        blocks = blocks + block
        selected = blocks.lastIndex
    }

    fun updateSelected(block: ReceiptBlock) {
        if (selected !in blocks.indices) return
        blocks = blocks.toMutableList().also { it[selected] = block }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolHeader("Text editing", onBack)
        RasterPreview(preview)
        Spacer(Modifier.height(12.dp))
        Text("Add", color = ThermalInk.platen, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Stamp("Text", false) {
                add(ReceiptBlock.Text("b${nextId++}", "Text"))
            }
            Stamp("Barcode", false) {
                add(ReceiptBlock.Barcode("b${nextId++}", "12345678"))
            }
            Stamp("QR", false) {
                add(ReceiptBlock.Qr("b${nextId++}", "PrinterApp"))
            }
            Stamp("Image", false, onClick = pickImage)
            Stamp("Line", false) {
                add(ReceiptBlock.Line("b${nextId++}"))
            }
        }
        Spacer(Modifier.height(12.dp))
        blocks.forEachIndexed { i, block ->
            val label = when (block) {
                is ReceiptBlock.Text -> "Text  ${block.content.take(24)}"
                is ReceiptBlock.Barcode -> "Barcode  ${block.kind.name}  ${block.data.take(16)}"
                is ReceiptBlock.Qr -> "QR  ${block.data.take(20)}"
                is ReceiptBlock.Image -> "Image"
                is ReceiptBlock.Line -> "Line"
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .border(1.dp, if (i == selected) ThermalInk.heat else ThermalInk.platen.copy(alpha = 0.25f))
                    .clickable { selected = i }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, color = ThermalInk.ink, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Stamp("↑", false) {
                        if (i > 0) {
                            blocks = blocks.toMutableList().also {
                                val t = it.removeAt(i)
                                it.add(i - 1, t)
                            }
                            selected = i - 1
                        }
                    }
                    Stamp("↓", false) {
                        if (i < blocks.lastIndex) {
                            blocks = blocks.toMutableList().also {
                                val t = it.removeAt(i)
                                it.add(i + 1, t)
                            }
                            selected = i + 1
                        }
                    }
                    Stamp("×", false) {
                        blocks = blocks.toMutableList().also { it.removeAt(i) }
                        selected = -1
                    }
                }
            }
        }
        val current = blocks.getOrNull(selected)
        if (current != null) {
            Spacer(Modifier.height(8.dp))
            when (current) {
                is ReceiptBlock.Text -> {
                    OutlinedTextField(
                        value = current.content,
                        onValueChange = { updateSelected(current.copy(content = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        label = { Text("Text") },
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stamp("Small", current.size == ReceiptFontSize.Small) {
                            updateSelected(current.copy(size = ReceiptFontSize.Small))
                        }
                        Stamp("Medium", current.size == ReceiptFontSize.Medium) {
                            updateSelected(current.copy(size = ReceiptFontSize.Medium))
                        }
                        Stamp("Large", current.size == ReceiptFontSize.Large) {
                            updateSelected(current.copy(size = ReceiptFontSize.Large))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stamp("Bold", current.bold) { updateSelected(current.copy(bold = !current.bold)) }
                        Stamp("L", current.align == TextAlign.LEFT) { updateSelected(current.copy(align = TextAlign.LEFT)) }
                        Stamp("C", current.align == TextAlign.CENTER) { updateSelected(current.copy(align = TextAlign.CENTER)) }
                        Stamp("R", current.align == TextAlign.RIGHT) { updateSelected(current.copy(align = TextAlign.RIGHT)) }
                    }
                }
                is ReceiptBlock.Barcode -> {
                    OutlinedTextField(
                        value = current.data,
                        onValueChange = { updateSelected(current.copy(data = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Barcode data") },
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stamp("CODE128", current.kind == BarcodeKind.CODE128) {
                            updateSelected(current.copy(kind = BarcodeKind.CODE128))
                        }
                        Stamp("CODE39", current.kind == BarcodeKind.CODE39) {
                            updateSelected(current.copy(kind = BarcodeKind.CODE39))
                        }
                        Stamp("EAN13", current.kind == BarcodeKind.EAN13) {
                            updateSelected(current.copy(kind = BarcodeKind.EAN13))
                        }
                    }
                    QuantityStepper("Height dots", current.heightDots, {
                        updateSelected(current.copy(heightDots = it))
                    }, 40, 200)
                }
                is ReceiptBlock.Qr -> {
                    OutlinedTextField(
                        value = current.data,
                        onValueChange = { updateSelected(current.copy(data = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("QR payload") },
                        colors = fieldColors()
                    )
                }
                is ReceiptBlock.Image, is ReceiptBlock.Line -> {}
            }
        }
        PrintRow(
            printing = vm.isPrinting,
            enabled = vm.isConnected && blocks.isNotEmpty(),
            copies = copies,
            onCopies = { copies = it }
        ) {
            vm.printReceipt(blocks, copies)
        }
        Spacer(Modifier.height(24.dp))
    }
}
