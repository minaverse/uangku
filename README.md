<div align="center">

<img src="docs/logo.png" width="120" alt="UangKu logo" />

# UangKu

**Aplikasi money tracker Android yang full offline, tanpa login, tanpa iklan.**
Catat pemasukan dan pengeluaran, atur budget, kejar target tabungan, dan scan struk langsung di HP kamu.

[![Release](https://img.shields.io/github/v/release/minaverse/uangku?style=for-the-badge&label=Release&color=6366F1)](https://github.com/minaverse/uangku/releases/latest)
[![License](https://img.shields.io/github/license/minaverse/uangku?style=for-the-badge&label=License&color=F97316)](https://github.com/minaverse/uangku/blob/main/PLUS_JAKARTA_SANS_LICENSE.txt)
[![Downloads](https://img.shields.io/github/downloads/minaverse/uangku/total?style=for-the-badge&label=Downloads&color=22C55E)](https://github.com/minaverse/uangku/releases)

[![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/minaverse/uangku/releases/latest)
[![Offline](https://img.shields.io/badge/100%25-Offline-8B5CF6?style=for-the-badge)](https://github.com/minaverse/uangku)

[Download](#download) · [Features](#fitur) · [Contributing](#contributing) · [Disclaimer](#disclaimer)

[![CI](https://github.com/minaverse/uangku/actions/workflows/android.yml/badge.svg)](https://github.com/minaverse/uangku/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![No Internet Permission](https://img.shields.io/badge/Internet%20Permission-None-success)

</div>

![UangKu](docs/thumbnail-landscape.png)

UangKu adalah money tracker offline tanpa login. Semua data tersimpan lokal di HP kamu, tanpa izin internet. Catat pemasukan dan pengeluaran, kelola banyak dompet, buat budget dan target tabungan, scan struk, import mutasi bank dan e-wallet, lalu lihat laporan total asetmu dalam satu tempat.

## Tampilan

<table align="center"><tr>
<td align="center"><img src="docs/screenshots/p-home.png" width="170" alt="Home" /></td>
<td align="center"><img src="docs/screenshots/p-laporan.png" width="170" alt="Laporan" /></td>
<td align="center"><img src="docs/screenshots/p-transaksi.png" width="170" alt="Transaksi" /></td>
<td align="center"><img src="docs/screenshots/p-tema.png" width="170" alt="Tema Kartu" /></td>
</tr></table>

## Fitur

- **Catat transaksi cepat** — tombol + membuka pilihan Tambah Manual, Scan Struk, atau Pindah Saldo; multi-transaksi dalam sekali simpan, kalkulator bawaan, dan transaksi berulang bulanan
- **Scan struk lokal** — foto atau pilih gambar struk, total dan nama toko dibaca langsung di HP (ML Kit on-device), kamu periksa dulu sebelum disimpan
- **Laporan keuangan** — periode Bulan/Kuartal/Tahun, perbandingan periode sebelumnya, grafik arus kas 6 bulan, pengeluaran terbesar, insight lokal, ekspor CSV
- **Total Aset & Komposisi Aset** — kartu total aset dan donut komposisi per dompet di tab Laporan, di atas laporan pemasukan/pengeluaran bulanan
- **Budget** — batas bulanan total dan per kategori dengan progress bar dan peringatan saat mendekati batas
- **Target Tabungan** — bikin goal, setor dan tarik dari dompet, progress dan estimasi waktu tercapai
- **Tantangan Hemat di Home** — tantangan hemat mingguan/bulanan untuk kategori yang boros, langsung terlihat di Home di bawah Target Tabungan
- **Filter transaksi satu baris** — Tipe, Tanggal, dan Kategori dalam satu baris, ketuk untuk membuka pilihannya
- **Pengingat harian** — notifikasi lembut buat mencatat transaksi, jam bisa diatur
- **Widget layar utama** — kartu Total Saldo seperti di Home: saldo, perubahan bulan ini, pemasukan, dan pengeluaran sekilas pandang
- **Tema Kartu** — pilihan warna, wallpaper foto sendiri dengan crop presisi, efek gradient liquid glass yang bisa dimatikan (tampilan flat seperti semula), dan avatar profil custom dari foto
- **Bahasa Indonesia / English** dan **tampilan Terang / Gelap / mengikuti Sistem**
- **Kunci aplikasi** dengan PIN, sembunyikan saldo (menetap sampai kamu tampilkan lagi), backup dan restore data lokal (JSON)
- **Import mutasi bank & e-wallet** — dari PDF, CSV, atau gambar, diperiksa dulu sebelum disimpan
- **Biometric unlock**, edit dompet, dan multi-currency
- **Kontak support** langsung dari aplikasi via Telegram [Minaverse Dev](https://t.me/minaverse_dev)
- **Full offline tanpa login** — tidak ada izin internet, semua data tersimpan di HP kamu

## Download

Unduh APK terbaru dari halaman Release:

**[Download UangKu v1.2.0](https://github.com/minaverse/uangku/releases/latest)**

Syarat: **Android 14 ke atas**. Ukuran APK sekitar 24 MB. Install langsung menimpa versi sebelumnya, data tetap aman.

## Canary

Versi canary adalah build prerelease untuk mencoba fitur baru sebelum masuk stable. Download stable v1.2.0 di atas tetap pilihan utama untuk pemakaian harian.

**[Download UangKu v1.1.0-canary.1 (pre-release)](https://github.com/minaverse/uangku/releases/tag/v1.1.0-canary.1)**

Fitur khusus canary:

- **Auto-detect transaksi** dari notifikasi bank dan e-wallet, masuk antrean review sebelum disimpan

Peringatan risiko:

- Canary terinstall berdampingan dengan stable sebagai aplikasi terpisah, dengan data terpisah. Data stable tidak terbawa ke canary.
- Fitur auto-detect membaca notifikasi bank dan e-wallet di perangkat. Karena itu Google Play Protect bisa memblokir install dari luar Play Store dan izin notifikasi perlu diizinkan lewat Setelan Terbatas. Ini perilaku normal untuk izin sensitif yang sering disalahgunakan malware.
- Data tetap lokal di HP, tidak ada yang dikirim ke server, dan tidak ada transaksi yang tersimpan otomatis tanpa review kamu.

## Teknologi

- Kotlin + Jetpack Compose (Material 3)
- SQLite lokal, tanpa backend, tanpa akun
- ML Kit Text Recognition (model bundled, jalan offline)
- Font [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans) (SIL Open Font License 1.1)
- Build via GitHub Actions

## Privasi

UangKu tidak meminta izin internet sama sekali. Data keuanganmu tidak pernah meninggalkan HP, kecuali file backup yang kamu ekspor sendiri.

## Contributing

Kontribusi terbuka. Untuk melaporkan bug atau mengusulkan fitur, buka [issue](https://github.com/minaverse/uangku/issues). Untuk perbaikan kode, buat pull request dari fork kamu dan jelaskan perubahan serta cara mengujinya.

## Disclaimer

UangKu adalah alat bantu pencatatan keuangan pribadi, bukan nasihat keuangan. Semua data tersimpan lokal di perangkat kamu, jadi backup data secara berkala adalah tanggung jawab kamu sendiri. Gunakan aplikasi ini atas risiko kamu sendiri.

---

<div align="center">

Dibuat oleh [minaverse](https://github.com/minaverse)

</div>
