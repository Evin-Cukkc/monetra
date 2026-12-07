# Changelog

## 1.1.0 – Rebrand Monetra + audit & perbaikan
**Brand:** nama app "Monetra"; logo baru (huruf M geometris dengan koin hijau di lekukan tengah; palet #6750F5 / #22C58B / #171923 / putih);
adaptive icon (background, foreground, monochrome untuk themed icon Android 13+), round icon, logo splash dan badge onboarding (vektor XML);
PDF, nama file ekspor (`monetra_*.csv/pdf`), notifikasi, dialog Tentang, tugas VS Code ikut berubah.

**Keamanan & privasi:** PIN memakai PBKDF2-HMAC-SHA256 + salt acak + 120.000 iterasi, perbandingan constant-time, lockout 30 dtk setelah 5 kali salah
(hash lama v1.0 otomatis dimigrasi saat berhasil unlock); `allowBackup=false` + aturan ekstraksi data; `FLAG_SECURE` saat PIN aktif;
notifikasi menyembunyikan nominal di layar kunci; CSV dinetralkan dari formula injection; berkas ekspor lama dibersihkan otomatis.

**Data:** pengguna baru mulai bersih (kategori + profil kosong). Data demo hanya lewat Pengaturan dan hanya jika aplikasi masih kosong; ada "Hapus Semua Data".
Inisialisasi database memakai Mutex + transaksi + `IGNORE` (tanpa duplikasi). Pembayaran tagihan atomik (conditional UPDATE) – tidak bisa tercatat dua kali.
Penyimpanan anggaran atomik.

**Perhitungan:** transaksi bertanggal setelah hari ini tidak masuk saldo/anggaran/analitik/grafik; pencarian nominal toleran ("250.000", "rp 250000").

**Notifikasi:** izin diminta saat konteksnya tepat (setelah onboarding / saat mengaktifkan pengingat) dengan jalur ke pengaturan sistem; pengingat tagihan
di-arm ulang saat tanggal jatuh tempo/pengingat diubah; peringatan anggaran di-arm ulang saat batas dinaikkan.

**UI/Navigasi:** start destination = Home (back stack bottom-nav benar), shortcut tab memakai perilaku yang sama dengan bar; tanggal/tipe form transaksi
bertahan saat rotasi; hapus dari layar edit tidak lagi "menggantung"; teks mata uang jelas ("format tampilan, tidak dikonversi"); error state di Home;
kontras ikon navigation bar; label tombol aksi cepat tidak terpotong di layar kecil.

**Build:** unit test (saldo, anggaran, analitik, PIN, format Rupiah), signing release opsional, output `dist/Monetra.apk` & `dist/Monetra-release.apk`.

## 2.0.0 – Migrasi total ke Firebase
- Room/SQLite/SharedPreferences/DataStore dihapus; data di Cloud Firestore (`users/{uid}/...`), foto profil di profil Firestore (Base64, tanpa Firebase Storage), akun di Firebase Authentication.
- Baru: registrasi, login, logout, lupa password, foto profil (tambah/ganti/hapus), banner offline, layar "Firebase belum dikonfigurasi".
- Offline persistence dimatikan (cache memori saja); penulisan memakai transaksi Firestore sehingga tidak ada antrean sinkronisasi lokal.
- Pengaturan (tema, mata uang, pengingat, PIN hash, onboarding) kini per akun di Firestore; penanda notifikasi terkirim ada di dokumen tagihan/anggaran.
- Anggaran memakai ID dokumen deterministik (tanpa duplikat); pembayaran tagihan atomik (tanpa transaksi ganda).
- Security Rules Firestore + validasi field; `firebase/` siap di-deploy.
- Penghapusan otomatis `monetra.db` dan `monetra_prefs` sisa v1.x saat pertama dibuka (data lokal lama tidak dimigrasikan).
- ID dokumen menggantikan ID numerik; unit test diperbarui + validator auth, model data, PIN guard.
