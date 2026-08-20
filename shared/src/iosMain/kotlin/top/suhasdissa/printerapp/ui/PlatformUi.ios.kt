package top.suhasdissa.printerapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit {
    return remember(onPicked) { { onPicked(null) } }
}

@Composable
actual fun rememberImagesPicker(onPicked: (List<ByteArray>) -> Unit): () -> Unit {
    return remember(onPicked) { { onPicked(emptyList()) } }
}

@Composable
actual fun rememberPdfPicker(onPicked: (ByteArray?) -> Unit): () -> Unit {
    return remember(onPicked) { { onPicked(null) } }
}

@Composable
actual fun rememberPrinterPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit {
    return remember(onResult) { { onResult(true) } }
}

@Composable
actual fun OnBack(enabled: Boolean, onBack: () -> Unit) {
}
