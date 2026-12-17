# UangKu

Aplikasi pencatat keuangan pribadi untuk Android 14 ke atas. **Full offline, tanpa login** — semua data tersimpan lokal di perangkat (SQLite), tanpa akun, tanpa server, dan tanpa izin internet.

## Fitur (v0.3.1)

- Onboarding singkat: nama pengguna + dompet pertama dengan saldo awal
- Home premium: kartu saldo gradasi biru-ungu (bisa disembunyikan) dengan statistik bulan ini, aksi cepat, kartu dompet gradasi yang bisa digeser, donut pengeluaran per kategori, transaksi terakhir
- Catat pemasukan/pengeluaran: multi-transaksi sekali simpan, kategori berikon vektor premium, kalkulator nominal, transaksi berulang bulanan, pindah saldo antar dompet
- Transaksi: filter jenis/bulan/kategori, pencarian, grup per hari, edit/hapus, ekspor CSV
- Bahasa Indonesia/English dan tampilan Terang/Gelap/Sistem (di Profil)
- Laporan: periode Bulan/Kuartal/Tahun, kartu pemasukan/pengeluaran/selisih/saving rate dengan perbandingan periode sebelumnya, grafik arus kas 6 bulan, pengeluaran terbesar per kategori, insight lokal dari data sendiri, ekspor ringkasan CSV (dari Home atau Profil)
- Budget bulanan total (ring progress) dan per kategori dengan progress bar + sisa budget
- Profil: kelola transaksi berulang (edit/hentikan), kelola kategori, kunci PIN, backup/impor JSON lokal (termasuk transaksi berulang, file rusak ditolak tanpa mengubah data), hapus semua data

## Teknologi

Kotlin + Jetpack Compose (Material 3), single-activity, SQLite lokal. Ikon vektor garis premium (set ikon sendiri di `Icons.kt`) dan font Plus Jakarta Sans di seluruh aplikasi. Build APK lewat GitHub Actions (workflow `Android CI`, artifact `uangku-debug`).

## Privasi

Tidak ada data yang dikirim ke mana pun. Backup hanya berupa file yang kamu simpan sendiri lewat menu Profil.

## Kredit font

Plus Jakarta Sans © The Plus Jakarta Sans Project Authors, dilisensikan di bawah SIL Open Font License 1.1 (lihat `PLUS_JAKARTA_SANS_LICENSE.txt`).
