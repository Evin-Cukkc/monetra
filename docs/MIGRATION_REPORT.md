# Laporan Migrasi Room → Firebase (Monetra 2.0.0)

## 1. Analisis awal (apa yang menyimpan data)
| Lokasi | Isi | Tindakan |
|---|---|---|
| Room `MonetraDatabase` + 6 DAO + `Migrations` | transaksi, anggaran, tagihan, kategori, user, notifikasi | **Dihapus**; diganti `FinanceRepository`/`UserRepository` (Firestore) |
| `AppPrefs` (SharedPreferences) | tema, mata uang, onboarding, seeded, pengingat, izin notifikasi, hash PIN, penanda notifikasi terkirim, penghitung PIN | **Dihapus**; lihat tabel di bawah |
| `DatabaseSeeder` | kategori + data demo + user | Diganti: kategori dibuat per akun saat registrasi; demo opsional ke Firestore |
| `cacheDir/exports` | CSV/PDF sementara untuk share | Dipertahankan sebagai berkas sementara (dibersihkan agresif) – tidak bisa dihindari untuk Share Sheet |
| WorkManager | jadwal pengingat | Dipertahankan (SDK menyimpan jadwalnya sendiri); worker kini membaca Firestore dan berhenti bila logout |

Pemindahan pengaturan: tema/mata uang/pengingat/onboarding/izin notifikasi/hash PIN → field `users/{uid}`; penanda "sudah diingatkan" → `bills.lastReminderKey`, `budgets.lastAlertKey`;
penghitung salah-PIN → memori proses (`PinGuard`).

## 2. Perubahan arsitektur
- `data/entity` menjadi kelas Kotlin biasa; **id berubah dari `Long` ke `String`** (ID dokumen) di entity, ViewModel, adapter, argumen navigasi, dialog, dan test.
- `RemoteExecutor`: satu pintu operasi jaringan (cek koneksi → timeout → pemetaan error). Penulisan = transaksi Firestore (tidak diantrikan offline).
- Repository membaca lewat `callbackFlow` + snapshot listener yang dikunci ke `SessionManager.uidFlow` (`flatMapLatest`) → saat logout/ganti akun aliran data otomatis berpindah/berhenti.
- JOIN SQL transaksi+kategori diganti `combine(transactions, categories)` di repository.
- `BaseViewModel.launchSafe` memetakan error ke pesan Indonesia yang ditampilkan sebagai Snackbar di semua layar.
- Navigasi: tambah `loginFragment`/`registerFragment`; splash menjadi *session gate*; `MainActivity` mengamati sesi (logout/sesi dicabut → Login, back stack dibersihkan), koneksi (banner), profil (PIN, FLAG_SECURE, mata uang).
- Build tanpa `google-services.json` tetap bisa dikompilasi; aplikasi menampilkan layar setup alih-alih crash (injeksi Firebase di `MainActivity` memakai `dagger.Lazy`).

## 3. Keputusan yang perlu kamu ketahui (konflik dengan permintaan)
1. **PIN & pengaturan "tidak boleh di SharedPreferences"** → disimpan di Firestore. Konsekuensi: hash PIN ada di cloud (hanya pemilik akun yang bisa membaca) dan penghitung salah-PIN tidak tahan terhadap *force-stop*. Alternatif: hapus fitur PIN (tidak dilakukan agar fitur lama tetap ada).
2. **File ekspor** harus ada di disk sesaat agar app lain bisa membacanya. Batasan: dihapus tiap app start/logout/ekspor; umur maks. 10 menit.
3. **WorkManager & Firebase Auth** menulis penyimpanan internal mereka sendiri (jadwal, token sesi). Tidak bisa dimatikan; bukan data keuangan.
4. **Cache memori Firestore** dipakai (persistensi disk dimatikan). Tidak ada salinan di disk, tetapi data ada di RAM selama listener aktif.
5. **Pembayaran tagihan** tetap "tepat satu kali" lewat transaksi Firestore (pengganti `UPDATE ... WHERE paid=0` di Room).
6. **Data lokal v1.x dihapus otomatis** tanpa migrasi (lihat `README_DATABASE.md` §7).

## 4. Penambahan field di luar rancangan awal
`users`: `theme`, `onboardingDone`, `remindersEnabled`, `notifPermissionAsked`, `pinHash` · `budgets.lastAlertKey` · `bills.lastReminderKey`.
Alasan: pengganti SharedPreferences yang tidak boleh dipakai.

## 5. Verifikasi
| Item | Status |
|---|---|
| XML (110 file), referensi resource, id ViewBinding, import Kotlin, keseimbangan kurung | ✅ diperiksa skrip |
| Tidak ada `androidx.room`, `SharedPreferences`, `DataStore`, `SQLite`, DAO tersisa di kode | ✅ grep |
| Kompilasi Kotlin/KSP/Hilt, AAPT2, Gradle | ❌ belum (tanpa SDK/Gradle/internet) |
| Unit test | ✍️ ditulis, belum dijalankan |
| Koneksi ke Firebase, alur login/registrasi/upload, Security Rules | ❌ belum diuji |
| APK | ❌ tidak dibuat |

**Titik paling berisiko di kompilasi pertama** (agar cepat dicari): nama API `MemoryCacheSettings.setGcSettings`/`MemoryEagerGcSettings` di `FirebaseModule` (versi Firestore dari BoM 33.5.1),
inferensi tipe `Transaction.Function` di `RemoteExecutor.write`, dan lambda `return@write` di `UserRepository`/`FinanceRepository`.
Bila `MemoryEagerGcSettings` tidak dikenali, ganti dengan `MemoryCacheSettings.newBuilder().build()` (tetap tanpa disk).

## 6. Belum ada
Impor data lama, ganti email, hapus akun, verifikasi email, login sosial, App Check, test integrasi dengan Firebase Emulator.
