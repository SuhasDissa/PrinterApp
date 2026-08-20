package top.suhasdissa.printerapp.ui

import androidx.compose.runtime.Composable

@Composable
expect fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit

@Composable
expect fun rememberImagesPicker(onPicked: (List<ByteArray>) -> Unit): () -> Unit

@Composable
expect fun rememberPdfPicker(onPicked: (ByteArray?) -> Unit): () -> Unit

@Composable
expect fun rememberPrinterPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit

@Composable
expect fun OnBack(enabled: Boolean = true, onBack: () -> Unit)
