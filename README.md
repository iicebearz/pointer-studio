# Pointer Studio

Aplikasi Android untuk mengganti ikon pointer mouse.

![Mockup preview halaman depan Pointer Studio](preview/dashboard.png)

*Mockup preview halaman depan (bukan screenshot perangkat).*

## Download APK (debug)

[**pointer-studio-0.1.0-100-debug.apk**](apk/pointer-studio-0.1.0-100-debug.apk) — build debug `0.1.0` (versionCode `100`), belum diuji di perangkat.

---

## Fitur

- **23 tipe pointer** (`PointerIcon.TYPE_*`, 22 bergambar + `TYPE_NULL`) dalam satu Dashboard, diedit **satu per satu per TYPE** (tanpa apply-all, tanpa salin antar-TYPE, tanpa apply pack).
- **12 preset bentuk bawaan** (Arrow, Ring, Blob, Solid Triangle, Chevron, Diamond, Flat Point, Flat Open, Glove, Neutral, Smile, Sleepy) dengan 3 varian warna (Charcoal, Cream, Taupe) + favorit.
- **22 preset AOSP** (Apache-2.0, SVG asli dari AOSP `frameworks/base/libs/hwui/tests/common/cursors_scalable`) dengan **warna asli tanpa recolor**, ditambahkan di samping 12 preset bawaan. Memilih preset AOSP langsung memakai hotspot dari metadata aslinya.
- **Editor per TYPE:** hotspot yang bisa diseret, upload gambar PNG/WebP/SVG (sisi terpanjang ≤ 256 px), override Size / Opacity / Rotation (ikut default global atau nilai sendiri), Auto-tema Material You (khusus preset bawaan, Android 12+).
- **Default global:** Size, Opacity, Rotation, Sensitivity, DPI ekuivalen, Acceleration, Auto-tema; tombol reset global ringkas dan reset ikon per TYPE.
- **Canvas interaktif:** pratinjau pointer, ganti latar (`◐`: Dark grid, Light grid, Blank, Paper) dengan transisi warna halus, dan **Cursor Tester** (`☰`) berisi 14 tipe dalam popup kartu ringkas 2 kolom yang bisa di-scroll.
- **Animasi:** transisi warna latar Canvas, elastic overscroll pada semua area scroll (Dashboard, Editor, Dev, popup Cursor Tester), dan particle burst halus pada tombol/slider terpilih. Semua animasi menghormati pengaturan *Remove animations* / Animator duration scale = 0.
- **4 bahasa:** English (US) sebagai default, Bahasa Indonesia, Русский, 简体中文. Pilihan bahasa tersimpan di DataStore dan diterapkan lewat AppCompat per-app locale.
- **Halaman Dev:** cek update Release/Debug dari GitHub, pilihan bahasa, dan tautan sosial. Kredit aset tidak ditampilkan di halaman Dev; lisensi pihak ketiga disertakan di `docs/licenses/` dan `app/src/main/assets/licenses/`.
- **Pembaruan app:** cek rilis GitHub; unduhan membuka browser (instal in-app dan cek signature belum ada).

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
| Aset preset AOSP | 22 SVG + `NOTICE` (Apache-2.0) di `core-rust/assets/presets/aosp/` |

Struktur repo:

```
pointer-studio/
├── app/                          # Kotlin, Compose, Room, DataStore, ContentProvider, hook LSPosed
│   ├── src/main/assets/licenses/ # NOTICE AOSP Cursors (Apache-2.0)
│   ├── src/main/res/values*/     # strings: en (default), in, ru, zh-rCN
│   └── src/main/resources/META-INF/xposed/  # java_init.list, module.prop, scope.list
├── core-rust/                    # render, AOSP presets, hotspot, speed, validasi upload
│   ├── assets/presets/aosp/      # 22 SVG + NOTICE
│   └── tests/core.rs             # 13 tes
├── docs/                         # status, arsitektur, UI/UX, audit ROM, lisensi
├── .github/workflows/build.yml   # CI build debug/release
└── README.md
```

---

## Build dari source

Prasyarat: Android SDK (platform 35, build-tools), Android NDK, JDK 17+, Rust (stable, edition 2024 untuk dependensi transitif), target Rust Android, dan `cargo-ndk`.

```bash
rustup target add aarch64-linux-android armeabi-v7a-linux-androideabi x86_64-linux-android
cargo install cargo-ndk

# set JAVA_HOME, ANDROID_HOME, ANDROID_NDK_HOME bila perlu
./gradlew :app:assembleDebug          # membangun .so Rust lalu APK debug
./gradlew :app:assembleDebug -PskipRust   # lewati Rust bila .so sudah ada

cd core-rust && cargo test            # 13 tes Rust
cargo run --example sheet -- sheet.png    # lembar kontak 12 preset bawaan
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

