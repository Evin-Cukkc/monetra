# MONETRA – Premium Personal Finance Tracker (v2.0.0, Firebase)

Aplikasi pencatat keuangan pribadi untuk Android (Kotlin, XML, MVVM, Hilt) dengan desain premium, Light & Dark mode, dan Rupiah sebagai format default.
**Sejak v2.0 seluruh data tersimpan di Firebase** (Authentication, Cloud Firestore) – tidak ada database atau penyimpanan lokal, dan **tidak butuh paket berbayar** (cukup paket gratis Spark).

➡️ **Panduan database & setup Firebase: [`README_DATABASE.md`](README_DATABASE.md)** (wajib dibaca sebelum build).

> ## Status verifikasi
> Dibuat di lingkungan **tanpa Android SDK, Gradle, internet, atau Firebase Emulator**:
> - **Belum dikompilasi, belum dijalankan, belum pernah terhubung ke Firebase. APK belum dibuat.**
> - **Security Rules belum diuji** – gunakan checklist di `README_DATABASE.md` bagian 11.
> - Sudah dilakukan: validasi statis (110 file XML valid; referensi `R.*`, id ViewBinding, import Kotlin, kurung) dan unit test yang **ditulis tetapi belum dijalankan**.
> - `app/google-services.json` **tidak disertakan** (harus dari proyek Firebase milikmu).
> Build pertama kemungkinan menampilkan beberapa error kompilasi kecil – kirim log-nya untuk diperbaiki.

## Fitur
Registrasi / login / logout / lupa password · foto profil (galeri → disimpan di profil Firestore) · dashboard, transaksi (tambah, edit, hapus, detail, filter, cari, urut),
anggaran + peringatan 80%, tagihan + pengingat, analitik 7H–1T, notifikasi, ekspor CSV/PDF, PIN lock, tema, format mata uang, onboarding, empty/loading/error state,
banner offline, data demo opsional.

## Build
Butuh JDK 17, Android SDK (platform 34, build-tools 34.0.0), internet (Maven Central, Google, jitpack.io).
```bash
# 1. Siapkan Firebase dan taruh app/google-services.json  (lihat README_DATABASE.md)
export ANDROID_HOME=$HOME/Android/Sdk        # atau salin local.properties.sample -> local.properties
./gradlew clean testDebugUnitTest assembleDebug     # hasil: dist/Monetra.apk
```
Windows: `gradlew.bat ...`. `gradle-wrapper.jar` tidak disertakan; `./gradlew` mengunduhnya otomatis saat pertama kali.
Release bertanda tangan: `./create-keystore.sh`, salin `keystore.properties.sample` → `keystore.properties`, lalu `./gradlew assembleRelease` → `dist/Monetra-release.apk`
(tanpa keystore hasilnya tidak bertanda tangan). Minify/R8 dimatikan karena belum bisa diuji.

## Identitas aplikasi
`applicationId`/`namespace` `com.monetra.app` (juga nama paket saat mendaftarkan app di Firebase), nama kelas dan tema internal, serta semua teks UI memakai nama **Monetra**.

## Dokumen
- `README_DATABASE.md` – setup Firebase, struktur Firestore, rules, perilaku offline, troubleshooting, checklist uji
- `docs/MIGRATION_REPORT.md` – laporan migrasi Room → Firebase, keputusan desain, risiko yang belum terverifikasi
- `docs/CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/AUDIT_REPORT.md` (audit v1.1, sebelum migrasi)
- `firebase/` – `firestore.rules`, `firebase.json`
