# Laporan Audit Monetra

Metode: pembacaan ulang seluruh kode, grep terarah, validasi statis dengan skrip. **Tidak ada kompilasi atau uji di perangkat** (lihat README).

## A. Masalah nyata yang ditemukan dan diperbaiki
| # | Masalah | Dampak | Perbaikan |
|---|---|---|---|
| 1 | Seeder membuat profil "Carlina Adelia" + data transaksi otomatis | Identitas orang lain, data palsu tercampur data asli | Seed hanya kategori + profil kosong; demo opt-in dan hanya saat DB kosong; tombol hapus semua data |
| 2 | Inisialisasi async tanpa kunci | Potensi duplikasi/balapan | `Mutex` + `withTransaction` + `IGNORE`, cek `count()` |
| 3 | PIN: SHA-256 tanpa salt, tanpa batas percobaan | Mudah di-brute-force | PBKDF2 + salt acak + constant-time + lockout; migrasi hash lama |
| 4 | `allowBackup=true` | DB keuangan ikut cloud backup/adb | `allowBackup=false` + `dataExtractionRules` + `fullBackupContent` |
| 5 | `payBill` memakai entity basi dari UI | Tap ganda → dua transaksi BILL; bisa menimpa edit | Re-read di dalam transaksi + `UPDATE ... WHERE paid=0`; tombol dinonaktifkan; tagihan lunas tak bisa diedit |
| 6 | Flag pengingat tidak memuat tanggal jatuh tempo | Ubah tanggal → tidak diingatkan lagi | Flag memuat due date + hari pengingat; reminder dijalankan ulang saat simpan |
| 7 | Flag peringatan anggaran tidak memuat batas | Naikkan batas lalu lewati lagi → senyap | Flag memuat nilai batas |
| 8 | Izin notifikasi diminta pada frame pertama; penolakan senyap | Pengguna menolak sebelum paham | Diminta sekali setelah onboarding / saat aktifkan pengingat; Snackbar → pengaturan sistem |
| 9 | Pilihan "Mata Uang" tampak seperti konversi | Menyesatkan | Diganti "Format Mata Uang" + penjelasan tidak ada konversi |
| 10 | `saveBudget` cek-lalu-tulis tidak atomik | Duplikat anggaran pada balapan | `withTransaction` |
| 11 | Navigasi: start = Splash (sudah di-pop) → `popUpTo` NavigationUI tak bekerja | Back stack tab menumpuk/aneh | Start = Home, splash/onboarding ditumpuk di atasnya; `goTab()` untuk shortcut |
| 12 | Edit → Hapus memakai `popBackStack(transactions)` | Tidak melakukan apa-apa bila datang dari Home | Pop Detail (inclusive) |
| 13 | Tanggal/tipe form hilang saat rotasi | Simpan memakai "sekarang" diam-diam | `onSaveInstanceState` |
| 14 | Transaksi bertanggal masa depan ikut saldo/anggaran/grafik | Angka tidak mencerminkan kondisi nyata | Pembatas akhir hari ini di semua use case (diuji) |
| 15 | CSV: formula injection, tanpa BOM; ekspor tanpa data membuat file kosong; file lama menumpuk | Keamanan/UX | Sanitasi, BOM UTF-8, pesan jelas, pembersihan cache, `ClipData` untuk izin baca |
| 16 | Notifikasi memuat nominal di layar kunci | Privasi | `VISIBILITY_PRIVATE` + public version |
| 17 | Home bisa terjebak skeleton jika Flow error | UX | `catch` + error state |
| 18 | Pencarian nominal gagal untuk "250.000" | Filter tidak akurat | Pencocokan digit |
| 19 | Teks merek di UI, splash, PDF, ekspor, notifikasi | Branding | Diseragamkan menjadi "Monetra"; dipindai ulang: tidak ada sisa nama lama |

## B. Belum terverifikasi / keterbatasan (jujur)
- Kompilasi Kotlin/KSP/Hilt/Room, resource linking AAPT2, dan jalannya aplikasi **belum pernah diuji**. Wrapper jar tidak ada.
- Unit test belum dijalankan; instrumented/UI test tidak ada.
- Logo: bentuk vektor sudah dirender dan diperiksa di pratinjau, tetapi tampilan di launcher asli perangkat belum dilihat.
- `allowBackup=false`: data **tidak** ikut pindah perangkat/cloud; gunakan ekspor CSV sebagai cadangan manual. Database Room tidak dienkripsi (mengandalkan enkripsi penyimpanan perangkat).
- Pengingat harian via WorkManager periodik: waktu eksekusi ditentukan sistem (Doze), bukan jam tertentu.
- Teks UI masih ditulis langsung di layout (belum `strings.xml`); layout belum dibatasi lebar untuk tablet; target SDK 34 (sebelum menaikkan ke 35 perlu menangani edge-to-edge).
- Pengguna yang sudah memasang v1.0 mungkin masih punya profil/data demo lama; gunakan Edit Profil dan Hapus Semua Data.
- Minify/R8 dimatikan; release butuh keystore Anda sendiri.
