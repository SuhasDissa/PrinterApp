package top.suhasdissa.printerapp.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme

object ThermalInk {
    val paper = Color(0xFFF4EFE4)
    val paperWell = Color(0xFFE6DFD0)
    val slip = Color(0xFFFFFFFF)
    val ink = Color(0xFF1A1714)
    val heat = Color(0xFFE85D04)
    val heatHot = Color(0xFFFF7A1A)
    val platen = Color(0xFF3D454C)
    val platenSoft = Color(0xFF5A646C)
    val ready = Color(0xFF2F9E44)
    val warn = Color(0xFFC2410C)
}

fun thermalColorScheme(): ColorScheme = lightColorScheme(
    primary = ThermalInk.heat,
    onPrimary = ThermalInk.slip,
    primaryContainer = Color(0xFFFFD4B0),
    onPrimaryContainer = ThermalInk.ink,
    secondary = ThermalInk.platen,
    onSecondary = ThermalInk.paper,
    secondaryContainer = ThermalInk.paperWell,
    onSecondaryContainer = ThermalInk.ink,
    tertiary = ThermalInk.ready,
    onTertiary = ThermalInk.paper,
    background = ThermalInk.paper,
    onBackground = ThermalInk.ink,
    surface = ThermalInk.paper,
    onSurface = ThermalInk.ink,
    surfaceVariant = ThermalInk.paperWell,
    onSurfaceVariant = ThermalInk.platen,
    outline = ThermalInk.platen,
    outlineVariant = Color(0xFFB7AFA0),
    error = ThermalInk.warn,
    onError = ThermalInk.paper
)
