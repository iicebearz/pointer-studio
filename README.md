# Pointer Studio

Aplikasi Android untuk mengganti ikon pointer mouse.

![Mockup preview halaman depan Pointer Studio](preview/dashboard.png)

*Mockup preview halaman depan (bukan screenshot perangkat).*

## Download APK (debug)

[**pointer-studio-0.1.0-100-debug.apk**](apk/pointer-studio-0.1.0-100-debug.apk) — build debug `0.1.0` (versionCode `100`), belum diuji di perangkat.

---

## Fitur

- 23 tipe pointer (edit per TYPE)
- 12 preset bentuk bawaan + 22 preset AOSP
- Editor hotspot & upload gambar
- Size, Opacity, Rotation, Auto-tema
- Default global & reset
- Canvas interaktif + Cursor Tester
- Animasi (reduced motion aware)
- 4 bahasa
- Halaman Dev (update, bahasa, sosial)
- Cek pembaruan app

---

## Info aplikasi

| Item | Nilai |
|---|---|
| Nama | Pointer Studio |
| Package / Application ID | `com.iicebearz.pointerstudio` |
| Versi | `0.1.0` (versionCode `100`) |
| `minSdk` / `targetSdk` / `compileSdk` | 27 / 35 / 35 |
| Bahasa | English (US) default, Indonesia, Русский, 简体中文 |
| Modul | LSPosed / Vector dengan **libxposed API 102**, scope `system` |
| Developer | [@iicebearz](https://github.com/iicebearz) |

---

## Tech stack

| Lapisan | Teknologi |
|---|---|
| UI | Kotlin 2.1.0, Jetpack Compose (BOM 2024.12.01), Material 3, AppCompat 1.6.1 untuk locale per-app |
| State | ViewModel, StateFlow, Kotlin Coroutines 1.9.0 |
| Data | Room 2.6.1 + KSP (metadata saja, tanpa blob bitmap), DataStore Preferences 1.1.1 |
| Core native | Rust (edition 2021), crate `jni` 0.21, `resvg`/`usvg` 0.44 + `tiny-skia` untuk raster SVG, `image` 0.25 |
| Jembatan | JNI `libpointer_core.so` (arm64-v8a, armeabi-v7a, x86_64) |
| Modul sistem | libxposed API `102.0.0` (`compileOnly`), entry `XposedModule` di `system_server`, **hanya Hook A** (`PointerIcon.getLoadedSystemIcon` / `getSystemIcon`) |
| Data app → sistem | ContentProvider read-only + laporan status hook di `/data/local/tmp` |
| Root | pemanggilan `su` langsung via `ProcessBuilder` (`settings put system pointer_speed`) |
| Build | Gradle 8.9, AGP 8.7.3, JDK 17 bytecode (build dengan JDK 21), `cargo-ndk` + Android NDK |
| Font | Instrument Serif & DM Sans (dibundel, SIL OFL) |

Struktur repo:

```
pointer-studio/
├── app/                          
│   ├── src/main/assets/licenses/ 
│   ├── src/main/res/values*/     
│   └── src/main/resources/META-INF/xposed/  
├── core-rust/                    
│   ├── assets/presets/aosp/
│   └── tests/core.rs
├── .github/workflows/build.yml
└── README.md
```

---

## Build dari source

Prasyarat: Android SDK (platform 35, build-tools), Android NDK, JDK 17+, Rust (stable, edition 2024 untuk dependensi transitif), target Rust Android, dan `cargo-ndk`.

```bash
rustup target add aarch64-linux-android armeabi-v7a-linux-androideabi x86_64-linux-android
cargo install cargo-ndk

# set JAVA_HOME, ANDROID_HOME, ANDROID_NDK_HOME bila perlu
./gradlew :app:assembleDebug
./gradlew :app:assembleDebug -PskipRust

cd core-rust && cargo test
cargo run --example sheet -- sheet.png
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Pasang dan aktifkan

1. Perangkat **root** (Magisk/KernelSU) dengan **LSPosed/Vector 2.x** yang mendukung **libxposed API 102**. Pasang APK.
2. LSPosed → Modul → aktifkan **Pointer Studio**, centang scope **Sistem (`system`)**. **Reboot.**
3. Buka app; kartu status harus **Connected / Terhubung**.
4. Log: `adb logcat | grep -E "PointerStudio|LSPosed|Xposed"` (tag `PointerStudio`).
5. Untuk ROM selain AOSP/Pixel yang belum masuk profil: aktifkan mode coba dengan `su -c touch /data/local/tmp/pointerstudio.trial`, lalu reboot. `[uji]`

---

## Developer & dukungan

- **Developer:** [@iicebearz](https://github.com/iicebearz)
- **GitHub:** https://github.com/iicebearz/pointer-studio
- **Telegram:** https://t.me/iiceberr (@iiceberr)
- **Grup Telegram:** https://t.me/maincloudch (maincloudch)
- **Instagram:** https://instagram.com/bi.achmd (@bi.achmd)
- **Threads:** https://threads.net/@bi.achmd (@bi.achmd)

Laporan bug dan saran fitur lewat GitHub Issues atau Telegram.

