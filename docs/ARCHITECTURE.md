# Arsitektur Monetra (v2.0, Firebase)

> Bagian data di bawah ini sudah diperbarui untuk Firebase; lihat `README_DATABASE.md` untuk skema.


```
presentation/  Fragment + MainActivity (ViewBinding, Navigation Component, single-activity)
viewmodel/     @HiltViewModel, StateFlow (UiState Loading/Success/Error)
domain/        model + usecase (analitik, anggaran, validasi, pengingat) - tanpa dependensi Android UI
data/          entity (kelas Kotlin biasa), remote (RemoteExecutor, mapper Firestore, koneksi, error, kategori default, data demo), repository (Session, Auth, User, Finance)
adapter/       ListAdapter + DiffUtil: Transaction (multi-viewtype), RecentTransaction, Budget, Bill, Category, Analytics, Notification, Onboarding
components/   SkeletonView, StateView, ChartStyle
navigation/    Args + NavController.go() (animasi slide)
di/            AppModule (Room, DAO), WorkerEntryPoint
utils/         format uang/tanggal, export CSV/PDF, notifikasi, scheduler
```

## Relasi database
- `transactions.categoryId → categories.id` (SET NULL)
- `budgets.categoryId → categories.id` (CASCADE, null = anggaran total)
- `bills` menyimpan nama kategori; `payBill()` membuat transaksi `BILL` secara atomik (`withTransaction`).
- `TransactionView` adalah read-model hasil JOIN.

## Alur data
Room Flow → Repository → ViewModel (`combine` + use case) → `StateFlow` → Fragment (`repeatOnLifecycle(STARTED)`) → Adapter (`submitList`).

## Notifikasi
`BudgetAlertChecker` (80% / terlampaui) dipanggil setelah menyimpan pengeluaran; `ReminderChecker` dijalankan harian oleh
`BillReminderWorker` dan saat pull-to-refresh. Setiap notifikasi dikirim sekali (flag di `AppPrefs`) dan disimpan di Notification Center.
