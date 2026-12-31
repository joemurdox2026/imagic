# Imagic — Image & Motion

Aplikasi Android berbasis **Kotlin** dan **Jetpack Compose (Material Design 3)** untuk memindai sketsa/foto, menyempurnakan gambar dengan perbandingan *Before/After*, lalu mengubahnya menjadi *Short Movie* sinematik.

## Identitas Aplikasi
- **Nama App**: `Imagic`
- **Tagline**: `Image & Motion`
- **Version**: `v1.0.0`
- **Copyright**: `Copyright © t.n 2026`

## Fitur Utama
1. **Scan (CameraX + Photo Picker + Preset Simulasi)**
   - Pemindaian kamera langsung dengan **CameraX**.
   - **Upload dari Galeri** menggunakan Android Photo Picker sistem (tanpa izin penyimpanan penuh).
   - 3 preset simulasi cepat: *Sketsa Kopi*, *Gambar Mobil*, *Coretan Kucing*.
2. **Image (Before/After Slider)**
   - Perbandingan interaktif `BEFORE` vs `AFTER (IMAGE)`.
   - Export PNG ke galeri via `MediaStore` (Scoped Storage).
   - Pilihan gaya animasi: *Cinematic Zoom*, *Pan & Parallax*, *Floating Particles*.
3. **Motion (Short Movie Studio)**
   - Pratinjau animasi sinematik & partikel emas langsung di layar.
   - Export video **MP4 (H.264)** via `MediaCodec` + `MediaMuxer` ke `Movies/Imagic`.
4. **AI Engine (Gemini API) & Keamanan**
   - *Bring Your Own Key* (BYOK) terenkripsi menggunakan **Android Keystore + EncryptedSharedPreferences** (`AES256_SIV` / `AES256_GCM`).
   - Koneksi HTTPS-only ke `generativelanguage.googleapis.com` dengan header `x-goog-api-key`.
   - Fallback otomatis ke **Mode Lokal / Simulasi (Offline)** jika API key kosong, offline, atau kuota habis.
   - Dikecualikan dari Android Auto Backup (`android:allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`).
   - ProGuard/R8 release obfuscation aktif (`isMinifyEnabled = true`, debug log stripped).
   - Izin minimal: hanya `CAMERA` dan `INTERNET`.
   - CI otomatis (`.github/workflows/android-build.yml`) dengan **Gitleaks** secret scanning, lint, build `app-debug.apk`, dan upload artifact.

## Build Lokal
```bash
./gradlew assembleDebug
```
APK debug akan tersedia di `app/build/outputs/apk/debug/app-debug.apk`.
