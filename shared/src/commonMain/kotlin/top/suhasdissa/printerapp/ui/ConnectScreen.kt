package top.suhasdissa.printerapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.suhasdissa.printerapp.printer.DeviceKind
import top.suhasdissa.printerapp.printer.PrinterDevice

@Composable
fun ConnectScreen(vm: PrinterViewModel) {
    val askPerms = rememberPrinterPermissionLauncher { granted ->
        if (granted) vm.refreshDevices()
    }
    LaunchedEffect(Unit) {
        askPerms()
        vm.refreshDevices()
    }
    DisposableEffect(Unit) {
        onDispose { vm.stopScan() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HandheldPrinterMark(Modifier.size(64.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    "Handheld 58 mm",
                    color = ThermalInk.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    "Classic Bluetooth or USB. Pair PIN 0000 or 1234.",
                    color = ThermalInk.platenSoft,
                    fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        StatusChip(
            connected = vm.isConnected,
            label = vm.connectedLabel,
            paperOut = vm.paperOut
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (vm.isConnected) {
                MachineButton(text = "Disconnect", filled = false, onClick = vm::disconnect)
            }
            MachineButton(
                text = if (vm.scanning) "Scanning" else "Scan",
                filled = true,
                loading = vm.scanning,
                onClick = {
                    askPerms()
                    if (vm.scanning) vm.stopScan() else vm.startScan()
                }
            )
            MachineButton(
                text = "Refresh",
                filled = false,
                onClick = {
                    askPerms()
                    vm.refreshDevices()
                }
            )
        }
        Spacer(Modifier.height(20.dp))
        SectionLabel("Bluetooth")
        if (vm.bluetoothDevices.isEmpty()) {
            EmptyHint("No bonded printers yet. Scan, or pair in system settings.")
        } else {
            vm.bluetoothDevices.forEach { device ->
                DeviceRow(device, selected = vm.connectedLabel?.contains(device.address) == true) {
                    vm.connect(device)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SectionLabel("USB")
        if (vm.usbDevices.isEmpty()) {
            EmptyHint("Plug in the printer. Class 7 or any bulk pair is accepted.")
        } else {
            vm.usbDevices.forEach { device ->
                DeviceRow(device, selected = vm.connectedLabel?.contains(device.address) == true) {
                    vm.connect(device)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatusChip(connected: Boolean, label: String?, paperOut: Boolean?) {
    val bg = when {
        paperOut == true -> ThermalInk.warn
        connected -> ThermalInk.ready
        else -> ThermalInk.platen
    }
    val status = when {
        paperOut == true -> "Paper out"
        connected -> "Ready"
        else -> "Not connected"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(bg, ControlShape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(status, color = ThermalInk.slip, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            label ?: "Pick a printer below",
            color = ThermalInk.slip.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = ThermalInk.platen,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, color = ThermalInk.platenSoft, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun DeviceRow(device: PrinterDevice, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(ControlShape)
            .border(
                1.dp,
                if (selected) ThermalInk.heat else ThermalInk.platen.copy(alpha = 0.18f),
                ControlShape
            )
            .background(if (selected) ThermalInk.heat.copy(alpha = 0.08f) else ThermalInk.slip)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(if (device.kind == DeviceKind.USB) ThermalInk.platen else ThermalInk.heat)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(device.name, color = ThermalInk.ink, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            Text(device.address, color = ThermalInk.platenSoft, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Text(
            if (device.kind == DeviceKind.USB) "USB" else "SPP",
            color = ThermalInk.platen,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun HandheldPrinterMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            ThermalInk.platen,
            Offset(w * 0.18f, h * 0.28f),
            Size(w * 0.64f, h * 0.62f),
            CornerRadius(w * 0.06f)
        )
        drawRect(
            ThermalInk.slip,
            Offset(w * 0.26f, h * 0.02f),
            Size(w * 0.48f, h * 0.38f)
        )
        drawRect(
            ThermalInk.heat,
            Offset(w * 0.22f, h * 0.36f),
            Size(w * 0.56f, h * 0.07f)
        )
        drawRoundRect(
            ThermalInk.ink.copy(alpha = 0.35f),
            Offset(w * 0.32f, h * 0.52f),
            Size(w * 0.36f, h * 0.22f),
            CornerRadius(w * 0.03f),
            style = Stroke(w * 0.03f)
        )
    }
}
