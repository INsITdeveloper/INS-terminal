# INS Terminal & System Optimizer

Android terminal utility and system-level performance optimizer built with modern Kotlin and Jetpack Compose.

## Features

- **Terminal Environment**: Command execution engine supporting built-in UNIX utilities, custom pipelines, media previews, and interactive shell sessions.
- **Hardware & Performance Tweaks**: Kernel governor presets, CPU throttle management, ZRAM swap tuning, TCP congestion algorithms, and background throttling control.
- **System Diagnostics**: Real-time hardware telemetry, thermal sensors monitoring, memory allocation tracking, and battery health analytics.
- **Package & Symlink Manager**: Custom binary path management and environment variable configuration.
- **Audio & Display Routing**: Direct system audio routing toggles, display refresh rate switcher, and floating booster overlay.

## Tech Stack

- **Language**: Kotlin 2.0+
- **UI Framework**: Jetpack Compose with Material Design 3
- **Local Persistence**: Room Database
- **Networking & Async**: OkHttp, Retrofit, Kotlin Coroutines & Flow
- **Architecture**: MVVM with unidirectional data flow

## Status Nyata (v1.12)

Versi ini menghapus sebagian besar output "palsu" dan menggantinya dengan eksekusi nyata
yang dilaporkan apa adanya:

- **Terminal** — perintah POSIX dijalankan oleh shell Linux Android sungguhan per tab
  (`/system/bin/sh`), jadi `ls`, `ps`, `uname`, `id`, `ping`, `curl`, `grep`, pipe,
  redirect, globbing, variabel, `&&`/`||`, dan `cd` yang menetap benar-benar bekerja.
  Output yang tidak tersedia di HP akan muncul sebagai `not found` — bukan dikarang.
- **Kamera** — CameraX `ImageCapture` asli: preview, foto disimpan ke
  `DCIM/Camera` via MediaStore, dan senter lewat Camera2 `setTorchMode`.
- **Tweak sistem** — semua jalan lewat satu jalur privilege: **Root → Shizuku → ADB
  nirkabel → shell app**. Setiap setting dibaca ulang untuk verifikasi; yang gagal
  dilaporkan gagal beserta alasannya.
- **FPS / refresh rate** — target dikunci ke mode yang memang dilaporkan panel
  (`display.supportedModes`). 144Hz tidak akan dijanjikan di layar 120Hz.
- **Ping / jaringan** — pengukuran ping nyata (TCP 443 + jitter) sebelum dan sesudah
  tuning. Kernel TCP (`BBR`, buffer, FastOpen) hanya berubah kalau ada root/Shizuku,
  dan aplikasi akan bilang terus terang kalau ditolak.
- **Game boost** — Game Mode API Android 12+, battery whitelist, `am set-inactive`,
  animasi 0.5x; governor CPU & thermal hanya bila root.

### Batas yang tidak bisa ditembus aplikasi (dan tidak dipalsukan di sini)

- Kekuatan sinyal operator (dBm) tidak bisa dipaksa naik oleh app — hanya bisa
  dicegah tidur, DNS terdekat, dan TCP tanpa bloat.
- Refresh rate di atas mode panel mustahil tanpa modul kernel khusus.
- Tweak `/proc` & `/sys` serta `setprop` butuh root atau Shizuku/ADB.
- APK ditandatangani v1 + v2 + v3. Agar update bisa menimpa instalasi lama,
  APK harus ditandatangani dengan **keystore yang sama** dengan rilis sebelumnya.

## Signing (v1 + v2 + v3)

`app/build.gradle.kts` mengaktifkan ketiga skema. Secara lokal:

```bash
export KEYSTORE_PATH=/path/keystore.jks STORE_PASSWORD=... KEY_ALIAS=upload KEY_PASSWORD=...
gradle assembleRelease
```

Verifikasi:

```bash
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --verbose --min-sdk-version 21 app-release.apk
```

Untuk CI, simpan keystore sebagai `secrets.KEYSTORE_BASE64` (satu baris base64) plus
`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` — workflow akan memakainya secara
persisten sehingga rilis berikutnya bisa update-install di atas rilis sebelumnya.

## Building from Source

Prerequisites:
- Android Studio Narwhal or newer
- JDK 21
- Android SDK 36 (platform 36 / 36.1, build-tools 36.0.0)
- Gradle 9.3.1 (AGP 9.1.1 mewajibkan minimal 9.3.1)

```bash
git clone https://github.com/INsITdeveloper/INS-terminal.git
cd INS-terminal
cp .env.example .env
gradle assembleDebug
```

## License

MIT License.
