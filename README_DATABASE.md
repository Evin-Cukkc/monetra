# Monetra – Panduan Database (Firebase)

Sejak **v2.0.0** seluruh data Monetra tersimpan di **Firebase** milik akun pengguna. Tidak ada Room, SQLite, SharedPreferences,
DataStore, maupun file lokal yang dipakai untuk menyimpan data akun atau data keuangan.

| Layanan | Dipakai untuk |
|---|---|
| **Firebase Authentication** | Registrasi, login, logout, reset password (email + password). Password dikelola Firebase, tidak pernah disimpan aplikasi. |
| **Cloud Firestore** | Profil, pengaturan per akun, transaksi, anggaran, tagihan, kategori, notifikasi. |
| **Firebase Storage** | Satu foto profil per pengguna: `users/{uid}/profile.jpg`. |
| **Security Rules** | `firebase/firestore.rules` dan `firebase/storage.rules` – hanya pemilik akun yang bisa membaca/menulis datanya. |

> ## Status verifikasi – baca dulu
> Kode ini ditulis di lingkungan **tanpa Android SDK, Gradle, internet, maupun Firebase Emulator**. Artinya:
> - **Belum dikompilasi dan belum pernah terhubung ke Firebase sungguhan.** Tidak ada APK yang dibuat.
> - **Security Rules belum diuji** (belum dijalankan di emulator atau Rules Playground). Uji sendiri dengan checklist di bagian 11 sebelum dipakai data nyata.
> - Yang sudah dilakukan: validasi statis (XML, referensi resource, id ViewBinding, import Kotlin) dan unit test yang **ditulis tetapi belum dijalankan**.
> - `google-services.json` **tidak disertakan** dan tidak dipalsukan – kamu harus membuatnya (bagian 1).

---

## 1. Menghubungkan proyek ke Firebase (langkah demi langkah)

1. Buka <https://console.firebase.google.com> → **Add project** → beri nama (mis. `monetra`). Google Analytics boleh dimatikan (aplikasi tidak memakainya).
2. **Project settings → General → Your apps → Android**:
   - **Android package name:** `com.monetra.app` (sama dengan `applicationId` di `app/build.gradle.kts`; jika diubah, ubah keduanya).
   - Nickname bebas. SHA-1 **tidak diperlukan** untuk login email/password.
   - Klik **Register app** → **Download `google-services.json`**.
3. Letakkan file itu di **`app/google-services.json`** (sejajar dengan `app/build.gradle.kts`).
   Tanpa file ini proyek tetap bisa dikompilasi, tetapi aplikasi menampilkan layar "Firebase belum dikonfigurasi".
4. **Build → Authentication → Get started → Sign-in method → Email/Password → Enable** (opsi "Email link" tidak perlu).
5. **Build → Firestore Database → Create database**:
   - Pilih lokasi yang dekat dengan pengguna (mis. `asia-southeast2` Jakarta). **Lokasi tidak bisa diubah setelah dibuat.**
   - Mode: **Production mode** (rules akan kamu deploy di langkah 7).
6. **Build → Storage → Get started** → pilih lokasi.
   Catatan: kebijakan Firebase untuk bucket Storage baru dapat mensyaratkan paket **Blaze** (bayar sesuai pemakaian, tetap ada kuota gratis). Periksa halaman Storage di Console; tanpa Storage, seluruh fitur kecuali foto profil tetap berfungsi.
7. **Deploy Security Rules** (pilih salah satu):
   - **Firebase CLI**
     ```bash
     npm install -g firebase-tools
     firebase login
     cd firebase
     firebase use --add            # pilih proyekmu
     firebase deploy --only firestore:rules,storage
     ```
   - **Console (manual):** Firestore → *Rules* → tempel isi `firebase/firestore.rules` → *Publish*. Storage → *Rules* → tempel `firebase/storage.rules` → *Publish*.
8. Build aplikasi: `./gradlew assembleDebug` → `dist/Monetra.apk`.

Yang **harus kamu berikan/lakukan** (tidak bisa dilakukan dari kode): membuat proyek Firebase, `google-services.json`, mengaktifkan Email/Password,
membuat Firestore & Storage, men-deploy rules. **Jangan** pernah memasukkan service-account key / Admin SDK ke aplikasi.

---

## 2. Struktur Firestore

Semua data berada di bawah dokumen pengguna `users/{uid}` (uid = Firebase Auth UID). Tidak ada koleksi data di luar `users`.

```
users/{uid}
 ├─ transactions/{autoId}
 ├─ budgets/{yyyyMM_<categoryId|all>}
 ├─ bills/{autoId}
 ├─ categories/{slug}
 └─ notifications/{autoId}
```

### `users/{uid}` – profil + pengaturan
| Field | Tipe | Keterangan |
|---|---|---|
| `name` | string (1–80) | Nama lengkap |
| `email` | string | Sama dengan email Firebase Auth (huruf kecil); tidak bisa diubah via rules |
| `photoUrl` | string | Download URL foto di Storage; `""` jika tidak ada |
| `currency` | `IDR` \| `USD` \| `EUR` | **Format tampilan saja**, nominal tidak dikonversi |
| `theme` | `system` \| `light` \| `dark` | *(tambahan)* tema aplikasi |
| `onboardingDone` | bool | *(tambahan)* sudah melihat onboarding |
| `remindersEnabled` | bool | *(tambahan)* pengingat tagihan/anggaran |
| `notifPermissionAsked` | bool | *(tambahan)* izin notifikasi sudah pernah diminta |
| `pinHash` | string | *(tambahan, opsional)* hash PBKDF2 `iterasi:salt:hash`; **bukan PIN-nya** |
| `createdAt`, `updatedAt` | timestamp | Server time; `createdAt` tidak bisa diubah |

> Password **tidak** ada di Firestore. Field bertanda *(tambahan)* ada karena pengaturan yang dulu disimpan di SharedPreferences kini harus tinggal di cloud.

### `transactions/{id}`
`name` (string 1–60) · `amount` (number > 0) · `categoryId` (string \| null) · `type` (`INCOME` \| `EXPENSE` \| `BILL`) ·
`dateMillis` (number, tanggal+jam) · `note` (string ≤ 500) · `paymentMethod` (string ≤ 40) · `createdAt` · `updatedAt`

### `budgets/{yyyyMM_<categoryId|all>}`
`categoryId` (string \| null = anggaran total) · `limitAmount` (number > 0) · `month` (number, `yyyyMM`) ·
`lastAlertKey` (string, opsional – penanda notifikasi 80%/100% yang sudah terkirim) · `createdAt` · `updatedAt`
ID dokumen **deterministik** (mis. `202612_makan`, `202612_all`) sehingga tidak mungkin ada dua anggaran untuk kategori+bulan yang sama.

### `bills/{id}`
`name` · `amount` · `dueMillis` · `paid` (bool) · `paidMillis` (number \| null) · `category` (nama kategori, string) · `reminderDays` (0–30) ·
`lastReminderKey` (string, opsional – penanda pengingat yang sudah terkirim, memuat tanggal jatuh tempo) · `createdAt` · `updatedAt`
Status **Pending/Overdue** dihitung dari `dueMillis`; hanya `paid` yang disimpan.

### `categories/{slug}`
`name` · `icon` (nama drawable) · `color` (hex) · `type` (`INCOME` \| `EXPENSE`).
Dibuat otomatis saat akun baru: `gaji, bonus, investasi, makan, belanja, transportasi, hiburan, utilitas, internet, kesehatan, pendidikan, ewallet, lainnya`.

### `notifications/{id}`
`title` · `message` · `createdAt` (timestamp) · `isRead` (bool) · `kind` (`BUDGET` \| `BILL` \| `INFO`)

### Contoh dokumen transaksi
```json
{
  "name": "Belanja Groceries",
  "amount": 320000,
  "categoryId": "belanja",
  "type": "EXPENSE",
  "dateMillis": 1764750000000,
  "note": "",
  "paymentMethod": "QRIS",
  "createdAt": "<server timestamp>",
  "updatedAt": "<server timestamp>"
}
```

### Relasi
- `transactions.categoryId` → `categories/{id}`. Nama/ikon/warna digabung di sisi aplikasi (`FinanceRepository`), seperti JOIN. Kategori tak ditemukan → tampil "Tanpa kategori".
- `budgets.categoryId` → `categories/{id}`; `null` = anggaran total bulan itu.
- `bills.category` menyimpan **nama** kategori; saat tagihan dibayar, nama dipetakan ke `categoryId` (tidak dikenal → `lainnya`).
- Membayar tagihan **atomik**: `bills/{id}.paid = true` dan dokumen `transactions` bertipe `BILL` dibuat dalam satu transaksi Firestore; bila sudah lunas, tidak ada yang ditulis (tidak bisa tercatat ganda).

### Indeks
Tidak ada indeks komposit yang dibutuhkan (hanya query satu-field). `firebase/firestore.indexes.json` sengaja kosong.

---

## 3. Security Rules (ringkas)

`firebase/firestore.rules`
- Semua akses wajib login (`request.auth != null`) **dan** `request.auth.uid == uid` pada path `users/{uid}/...`.
- Pengguna lain tidak bisa membaca/menulis meskipun mengetahui UID atau ID dokumen. Path di luar `users` ditutup (`allow ... if false`).
- Penulisan divalidasi: kumpulan field yang diizinkan (`hasOnly`), tipe, panjang, rentang nominal, nilai enum (`type`, `currency`, `theme`, `kind`).
- `updatedAt` harus sama dengan `request.time` (server time); `createdAt` dan `email` profil tidak bisa diubah setelah dibuat.
- Notifikasi: setelah dibuat hanya field `isRead` yang boleh berubah.
- Profil tidak bisa dihapus dari klien.

`firebase/storage.rules`
- Hanya `users/{uid}/profile.jpg`, hanya pemilik; **ukuran < 2 MB** dan **contentType `image/jpeg`** (aplikasi selalu mengecilkan dan mengonversi foto ke JPEG sebelum upload). Semua path lain ditutup.

Batasan Rules: tidak ada pembatasan *jumlah* dokumen per pengguna dan tidak ada App Check. Untuk produksi, pertimbangkan mengaktifkan **App Check** dan anggaran/alert biaya di Google Cloud.

---

## 4. Foto profil
1. Pengguna memilih foto lewat **system photo picker** (tanpa izin penyimpanan).
2. Foto diperkecil (sisi terpanjang 768 px), diputar sesuai EXIF, dikompres ke JPEG **di memori** – tidak ada file sementara.
3. Diunggah ke `users/{uid}/profile.jpg` (menimpa foto lama), lalu **download URL** disimpan di `users/{uid}.photoUrl`.
4. Tampilan: foto diunduh langsung ke memori (`AvatarLoader`, cache memori kecil) – **tanpa cache disk** (tidak memakai Glide/Coil).
5. Hapus foto: objek Storage dihapus lalu `photoUrl` dikosongkan. Indikator loading tampil saat upload/hapus; kegagalan menampilkan pesan.

Foto selalu dikaitkan dengan **UID**, bukan nama/email.

---

## 4b. Alur autentikasi
- **Registrasi:** nama, email, password (min. 8, huruf + angka), konfirmasi → akun Auth dibuat → dokumen `users/{uid}` + kategori default + notifikasi sambutan dibuat dalam **satu transaksi**. Jika pembuatan profil gagal, akun Auth dibatalkan (tidak ada akun yatim).
- **Login:** email + password; pesan error dipetakan ke bahasa Indonesia (tanpa membocorkan apakah email terdaftar).
- **Sesi:** dikelola SDK Firebase Auth; aplikasi tidak menyimpan token/kredensial sendiri. Layar awal memeriksa sesi → login / onboarding / beranda.
- **Logout:** menghentikan pengingat latar belakang, menghapus cache foto di memori, `signOut()`, dan kembali ke Login dengan back stack dibersihkan. Sesi yang dicabut/kedaluwarsa memicu hal yang sama.
- **Lupa password:** email reset melalui Firebase (pesan netral: "jika email terdaftar...").

---

## 5. Perilaku offline (tidak ada penyimpanan lokal)
- **Persistensi offline Firestore dimatikan**: hanya cache **memori** (dibersihkan agresif saat tidak ada listener) – tidak ada salinan data di disk.
- Semua **penulisan** memakai *transaksi Firestore* melalui `RemoteExecutor`. Berbeda dengan `set()`/`update()` biasa, transaksi **tidak diantrikan** saat offline: berhasil di server atau gagal. Ditambah pemeriksaan koneksi di depan dan batas waktu 20 detik.
- Tanpa koneksi: banner merah "Tidak ada koneksi internet..." dan pesan "Koneksi internet diperlukan" – perubahan **tidak** disimpan untuk disinkronkan nanti.
- Catatan jujur: jika koneksi pulih tepat saat batas waktu habis, transaksi yang sedang berjalan bisa saja tetap tersimpan di server walau layar sudah menampilkan error. Tidak ada antrean di perangkat.

## 6. Pengaturan per akun (dulu SharedPreferences)
Tema, format mata uang, pengingat, penanda onboarding, penanda izin notifikasi, dan hash PIN kini field di `users/{uid}`; penanda "notifikasi sudah terkirim" ada di dokumen `bills`/`budgets`.
Perubahan hanya diterapkan setelah Firestore mengonfirmasi. Karena itu tema/mata uang mengikuti akun di semua perangkat.

**PIN:** hash PBKDF2-SHA256 (salt acak, 120.000 iterasi) disimpan di profil cloud, diverifikasi di perangkat, dengan penguncian 30 detik setelah 5 kali salah. Penghitung percobaan hanya di memori (hilang bila aplikasi dimatikan paksa), sehingga ini perlindungan layar sederhana – bukan pengganti keamanan akun. Siapa pun yang berhasil login ke akun dapat membaca hash itu.

## 7. Audit penyimpanan lokal
| Dulu (v1.x) | Sekarang (v2.0) |
|---|---|
| Room `monetra.db` (6 entitas) | Dihapus. Database lama **dihapus otomatis** saat aplikasi v2.0 pertama kali dibuka |
| SharedPreferences `monetra_prefs` | Dihapus. File lama dihapus otomatis; nilai pindah ke Firestore |
| Seeder data demo lokal | Data demo opsional ditulis ke Firestore (Pengaturan → Muat Data Demo; hanya jika akun kosong) |
| `cacheDir/exports` (CSV/PDF) | Tetap ada sebagai **berkas sementara** untuk Share Sheet (tidak bisa dihindari agar app lain bisa membacanya); dihapus saat app start, logout, dan tiap ekspor berikutnya (umur maks. 10 menit) |

**Yang masih ditulis SDK pihak ketiga di perangkat (di luar kendali aplikasi, bukan data keuangan):**
- Firebase Auth menyimpan **sesi/token** miliknya sendiri (itulah "mekanisme sesi internal" yang diminta).
- **WorkManager** (pengingat harian) menyimpan antrean pekerjaan di database internalnya; isinya hanya jadwal, tanpa data pengguna.
- Firebase Installations menyimpan ID instalasi.

> ⚠️ **Upgrade dari v1.x:** data lokal lama (transaksi di perangkat) **tidak dimigrasikan dan akan dihapus** saat v2.0 dibuka pertama kali.
> Jika masih dibutuhkan, **ekspor CSV dulu dari versi lama** sebelum memperbarui. Tidak ada fitur impor CSV ke Firebase; setelah login, gunakan "Muat Data Demo" hanya untuk mencoba.

## 8. Biaya dan kuota
Firestore menagih per dokumen yang dibaca/ditulis. Aplikasi memasang *snapshot listener* pada koleksi `transactions`, `budgets`, `bills`, `categories`, `notifications`:
saat dibuka, **setiap dokumen dibaca sekali**, lalu hanya perubahan yang dibaca. Layar yang memakai query yang sama umumnya berbagi satu target listener di SDK. Pengguna dengan ribuan transaksi
akan memakai kuota lebih banyak; untuk skala besar pertimbangkan paginasi/agregasi per bulan. Pantau di Firebase Console → Usage.

## 9. Troubleshooting
| Gejala | Penyebab / solusi |
|---|---|
| Layar "Firebase belum dikonfigurasi" | `app/google-services.json` belum ada → langkah 1.3, lalu build ulang |
| "Akses ditolak oleh Firebase" (`PERMISSION_DENIED`) | Rules belum di-deploy / terpublikasi versi lama; atau Firestore belum dibuat. Deploy ulang rules |
| Login: "Login email/password belum diaktifkan" | Aktifkan provider Email/Password (langkah 1.4) |
| Registrasi ok tetapi profil gagal | Rules Firestore belum di-deploy. Akun Auth otomatis dibatalkan; ulangi setelah rules aktif |
| Foto gagal diunggah: "Akses ke penyimpanan foto ditolak" | Storage belum dibuat / rules belum di-deploy / file > 2 MB (aplikasi sudah mengecilkan) |
| "Koneksi internet diperlukan" padahal online | Jaringan belum tervalidasi (captive portal). Cek koneksi; coba lagi |
| Notifikasi tidak muncul | Izin notifikasi (Android 13+) belum diberikan; aktifkan di Pengaturan sistem. Pengingat latar belakang dijalankan sistem (Doze) kira-kira harian |
| Build: *google-services.json is missing* | Tidak terjadi (plugin hanya aktif bila file ada); bila muncul, periksa nama/lokasi file |

## 10. Menjalankan unit test
```bash
./gradlew testDebugUnitTest
```
Mencakup perhitungan saldo/anggaran/analitik, validator registrasi, hashing & penguncian PIN, ID budget deterministik, kategori default, format Rupiah.
Tidak ada test integrasi Firebase (butuh Firebase Emulator – belum disiapkan).

## 11. Checklist uji keamanan & fungsi (lakukan sebelum produksi)
**Dengan Firebase Emulator Suite atau Rules Playground:**
- [ ] Tanpa login: baca/tulis `users/X/...` → ditolak.
- [ ] Login sebagai A: baca `users/B/transactions/*` → ditolak; tulis ke `users/B/...` → ditolak.
- [ ] A membuat transaksi valid → diterima; `amount` ≤ 0, `type` salah, field asing, `note` > 500 → ditolak.
- [ ] `updatedAt` bukan server time → ditolak.
- [ ] A mengubah `createdAt`/`email` profil → ditolak. A menghapus profil → ditolak.
- [ ] Notifikasi: ubah `title` → ditolak; ubah `isRead` → diterima.
- [ ] Storage: A upload `users/A/profile.jpg` (jpeg < 2 MB) → ok; PNG, > 2 MB, atau path `users/B/...` → ditolak.

**Di dua perangkat:**
- [ ] Daftar akun di perangkat 1, tambah transaksi → login akun yang sama di perangkat 2 → data & foto sama.
- [ ] Edit/hapus di satu perangkat → perangkat lain ter-update tanpa refresh manual.
- [ ] Mode pesawat: tambah transaksi → pesan "koneksi diperlukan"; nyalakan jaringan → transaksi **tidak** muncul sendiri.
- [ ] Logout → kembali ke Login; tombol Back tidak membuka data; login akun lain → tidak ada data akun pertama.
- [ ] Bayar tagihan dengan tap ganda cepat → hanya satu transaksi `BILL`.
- [ ] Inspeksi perangkat (`adb shell run-as com.monetra.app ls databases files shared_prefs`): tidak ada `monetra.db` maupun `monetra_prefs`.

## 12. Tidak dilakukan / batasan
- Ganti email, hapus akun (dan datanya), verifikasi email, login Google/Apple belum ada.
- Tidak ada migrasi data lokal v1.x → cloud (lihat peringatan di bagian 7).
- App Check, enkripsi sisi-klien, dan paginasi data belum ada.
- Konversi kurs mata uang tidak ada (hanya format tampilan).
