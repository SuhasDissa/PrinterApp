package top.suhasdissa.printerapp.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

@Composable
fun PrintheadBar(
    connected: Boolean,
    printing: Boolean,
    modifier: Modifier = Modifier
) {
    val fill by animateFloatAsState(
        targetValue = when {
            printing -> 1f
            connected -> 1f
            else -> 0f
        },
        animationSpec = tween(450),
        label = "printhead-fill"
    )
    val sweep = if (printing) {
        val inf = rememberInfiniteTransition(label = "head")
        val x by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "head-x"
        )
        x
    } else {
        0f
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(5.dp)
            .background(ThermalInk.platen)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fill)
                .background(if (connected) ThermalInk.heat else ThermalInk.platen)
        )
        if (printing) {
            Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
                val w = size.width * 0.18f
                val x = (size.width + w) * sweep - w
                drawRect(
                    color = ThermalInk.heatHot,
                    topLeft = Offset(x, 0f),
                    size = androidx.compose.ui.geometry.Size(w, size.height)
                )
            }
        }
    }
}
