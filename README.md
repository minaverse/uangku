# UangKu

Aplikasi pencatat keuangan pribadi untuk Android 14 ke atas. **Full offline, tanpa login** — semua data tersimpan lokal di perangkat (SQLite), tanpa akun, tanpa server, dan tanpa izin internet.

## Fitur MVP (v0.1.0)

- Onboarding singkat: nama pengguna + dompet pertama dengan saldo awal
- Home: total saldo (bisa disembunyikan), daftar dompet, donut pengeluaran bulan ini per kategori, transaksi terakhir
- Catat pemasukan/pengeluaran: multi-transaksi sekali simpan, kategori berikon emoji, kalkulator nominal, transaksi berulang bulanan, pindah saldo antar dompet
- Transaksi: filter jenis/bulan/kategori, pencarian, grup per hari, edit/hapus, ekspor CSV
- Budget bulanan total dan per kategori dengan progress bar
- Profil: kelola kategori, kunci PIN, backup/impor JSON lokal, hapus semua data

## Teknologi

Kotlin + Jetpack Compose (Material 3), single-activity, SQLite lokal. Build APK lewat GitHub Actions (workflow `Android CI`, artifact `uangku-debug`).

## Privasi

Tidak ada data yang dikirim ke mana pun. Backup hanya berupa file yang kamu simpan sendiri lewat menu Profil.
