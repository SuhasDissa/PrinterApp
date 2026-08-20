# PrinterApp

Kotlin Multiplatform Compose app for a **PT210L-GZP** 58 mm thermal printer (384 dots, 203 dpi). Speaks ESC/POS over Classic Bluetooth SPP and USB bulk. Android prints; iOS can compose a job but cannot open the printer’s RFCOMM socket without MFi.

## Modules

* `/androidApp` — Android application (`top.suhasdissa.printerapp`)
* `/iosApp` — iOS entry point wrapping the shared Compose UI
* `/shared` — ESC/POS builder, printer controller, and Compose screens

## Running

- Android: `./gradlew :androidApp:assembleDebug` then install the APK, or use the IDE run configuration.
- iOS: open `/iosApp` in Xcode and run. Printing is Android-only.

## Tests

- `./gradlew :shared:testAndroidHostTest`
- `./gradlew :shared:iosSimulatorArm64Test`

Pair the printer over Bluetooth (PIN `0000` or `1234`) or plug it in over USB. Grant Bluetooth / USB permission on the Connect screen, then print from Text, Barcode, Image, or Test.
