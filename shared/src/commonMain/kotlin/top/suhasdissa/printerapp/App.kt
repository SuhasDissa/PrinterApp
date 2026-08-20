package top.suhasdissa.printerapp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.tooling.preview.Preview
import top.suhasdissa.printerapp.ui.AppTab
import top.suhasdissa.printerapp.ui.ConnectScreen
import top.suhasdissa.printerapp.ui.CreateLabelScreen
import top.suhasdissa.printerapp.ui.HomeScreen
import top.suhasdissa.printerapp.ui.NavGlyph
import top.suhasdissa.printerapp.ui.OnBack
import top.suhasdissa.printerapp.ui.PdfPrintScreen
import top.suhasdissa.printerapp.ui.PhotoPrintScreen
import top.suhasdissa.printerapp.ui.PrintTool
import top.suhasdissa.printerapp.ui.PrintheadBar
import top.suhasdissa.printerapp.ui.PrinterViewModel
import top.suhasdissa.printerapp.ui.TextEditingScreen
import top.suhasdissa.printerapp.ui.ThermalInk
import top.suhasdissa.printerapp.ui.thermalColorScheme

@Composable
@Preview
fun App() {
    MaterialTheme(colorScheme = thermalColorScheme()) {
        val vm: PrinterViewModel = viewModel { PrinterViewModel() }
        PrinterApp(vm)
    }
}

@Composable
private fun PrinterApp(vm: PrinterViewModel) {
    var tab by remember { mutableStateOf(AppTab.Home) }
    var tool by remember { mutableStateOf<PrintTool?>(null) }
    val snackbar = remember { SnackbarHostState() }

    OnBack(enabled = tool != null) { tool = null }
    OnBack(enabled = tool == null && tab == AppTab.Connect) { tab = AppTab.Home }

    LaunchedEffect(vm.errorMessage) {
        val msg = vm.errorMessage ?: return@LaunchedEffect
        snackbar.showSnackbar(msg)
        vm.clearError()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ThermalInk.paper,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column(Modifier.statusBarsPadding()) {
                PrintheadBar(connected = vm.isConnected, printing = vm.isPrinting)
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = ThermalInk.platen,
                contentColor = ThermalInk.paper,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { item ->
                    val selected = tab == item
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            tab = item
                            if (item == AppTab.Home) tool = null
                        },
                        icon = {
                            NavGlyph(
                                item,
                                if (selected) ThermalInk.heat else ThermalInk.paper.copy(alpha = 0.7f)
                            )
                        },
                        label = {
                            Text(item.label)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ThermalInk.heat,
                            selectedTextColor = ThermalInk.heat,
                            unselectedIconColor = ThermalInk.paper.copy(alpha = 0.7f),
                            unselectedTextColor = ThermalInk.paper.copy(alpha = 0.7f),
                            indicatorColor = ThermalInk.ink.copy(alpha = 0.35f)
                        )
                    )
                }
            }
        }
    ) { inner ->
        Column(Modifier.padding(inner)) {
            when (tab) {
                AppTab.Connect -> ConnectScreen(vm)
                AppTab.Home -> when (tool) {
                    null -> HomeScreen { tool = it }
                    PrintTool.PhotoPrint -> PhotoPrintScreen(vm, onBack = { tool = null })
                    PrintTool.TextEditing -> TextEditingScreen(vm, onBack = { tool = null })
                    PrintTool.PdfPrint -> PdfPrintScreen(vm, onBack = { tool = null })
                    PrintTool.CreateLabel -> CreateLabelScreen(vm, onBack = { tool = null })
                }
            }
        }
    }
}
