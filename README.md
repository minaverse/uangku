<div align="center">

<img src="docs/logo.png" width="120" alt="UangKu logo" />

# UangKu

**Aplikasi money tracker Android tanpa login, tanpa iklan, data tersimpan lokal di HP kamu.**
Catat pemasukan dan pengeluaran, atur budget, kejar target tabungan, dan scan struk langsung di HP kamu.

[![Release](https://img.shields.io/github/v/release/minaverse/uangku?style=for-the-badge&label=Release&color=6366F1)](https://github.com/minaverse/uangku/releases/latest)
[![License](https://img.shields.io/github/license/minaverse/uangku?style=for-the-badge&label=License&color=F97316)](https://github.com/minaverse/uangku/blob/main/PLUS_JAKARTA_SANS_LICENSE.txt)
[![Downloads](https://img.shields.io/github/downloads/minaverse/uangku/total?style=for-the-badge&label=Downloads&color=22C55E)](https://github.com/minaverse/uangku/releases)

[Download](#download) · [Features](#fitur) · [Technology](#teknologi) · [Contributing](#contributing) · [Disclaimer](#disclaimer)

</div>

![UangKu](docs/thumbnail-landscape.png)

<p align="center">
UangKu adalah money tracker tanpa login. Semua data tersimpan lokal di HP kamu; internet hanya dipakai untuk cek update dan kurs mata uang. Catat pemasukan dan pengeluaran, kelola banyak dompet, buat budget dan target tabungan, scan struk, import mutasi bank dan e-wallet, lalu lihat laporan total asetmu dalam satu tempat.
</p>

## Tampilan

<table align="center"><tr>
<td align="center"><img src="docs/screenshots/p-home.png" width="170" alt="Home" /></td>
<td align="center"><img src="docs/screenshots/p-laporan.png" width="170" alt="Laporan" /></td>
<td align="center"><img src="docs/screenshots/p-transaksi.png" width="170" alt="Transaksi" /></td>
<td align="center"><img src="docs/screenshots/p-tema.png" width="170" alt="Tema Kartu" /></td>
</tr></table>

## Fitur

- **Catat transaksi cepat** — tombol + membuka pilihan Tambah Manual, Scan Struk, Split Bill, atau Import Mutasi; multi-transaksi dalam sekali simpan, kalkulator bawaan, transaksi berulang bulanan, dan kategori otomatis dari riwayatmu
- **Split Bill** — scan struk atau input manual, pajak/biaya (PB1, PPN, service, custom) bisa diedit persen atau nominal, bagi proporsional, tip dan pembulatan, share hasil ke WhatsApp, riwayat split tersimpan
- **Hutang Piutang** — catat hutang/piutang per orang, cicilan dibatasi sisa, pengingat jatuh tempo H-1 dan hari H, terhubung dengan Split Bill (yang belum bayar otomatis jadi piutang), ada section tersendiri di Laporan dan ekspor PDF
- **Your Recap** — rangkuman keuangan tahunan gaya story di akhir tahun (Desember–Januari), bisa dibagikan atau diunduh per halaman maupun laporan penuh
- **Scan struk lokal** — foto atau pilih gambar struk, total dan nama toko dibaca langsung di HP (ML Kit on-device), kamu periksa dulu sebelum disimpan
- **Laporan keuangan** — periode Bulan/Kuartal/Tahun, perbandingan periode sebelumnya, grafik arus kas 6 bulan, pengeluaran terbesar, insight lokal, ekspor PDF dan CSV
- **Total Aset & Komposisi Aset** — kartu total aset dan donut komposisi per dompet di tab Laporan, di atas laporan pemasukan/pengeluaran bulanan
- **Budget** — batas bulanan total dan per kategori dengan progress bar dan peringatan saat mendekati batas
- **Target Tabungan** — bikin goal, setor dan tarik dari dompet, progress dan estimasi waktu tercapai
- **Tantangan Hemat di Home** — tantangan hemat mingguan/bulanan untuk kategori yang boros, langsung terlihat di Home di bawah Target Tabungan
- **Filter transaksi satu baris** — Tipe, Tanggal, dan Kategori dalam satu baris, ketuk untuk membuka pilihannya
- **Pengingat harian** — notifikasi lembut buat mencatat transaksi, jam bisa diatur
- **Pengingat Tagihan** — catat tagihan bulanan sekali, diingatkan H-1 dan hari jatuh tempo, bayar langsung tercatat sebagai pengeluaran
- **Widget layar utama** — kartu Total Saldo seperti di Home: saldo, perubahan bulan ini, pemasukan, dan pengeluaran sekilas pandang
- **Tema Kartu** — pilihan warna, enam tema grafis (Hutan, Pantai, Sakura, Ninja, Mobil, Future Robot), wallpaper foto sendiri dengan crop presisi, efek gradient liquid glass yang bisa dimatikan (tampilan flat seperti semula), dan avatar profil custom dari foto
- **8 bahasa** — Indonesia, English, 日本語, 中文， العربية (RTL), Português, Español, Basa Jawa dan **tampilan Terang / Gelap / mengikuti Sistem**
- **Kunci aplikasi** dengan PIN, sembunyikan saldo (menetap sampai kamu tampilkan lagi), backup dan restore data lokal (JSON)
- **Import mutasi bank & e-wallet** — dari PDF, CSV, atau gambar, diperiksa dulu sebelum disimpan
- **Biometric unlock**, edit dompet, dan multi-currency
- **Kontak support** langsung dari aplikasi via Telegram [Minaverse Dev](https://t.me/minaverse_dev)
- **Cek update di aplikasi** — dari halaman Tentang UangKu, termasuk opsi ikut versi Canary
- **Kurs mata uang online** — untuk dompet mata uang asing, diperbarui manual dari Kelola Dompet
- **Data lokal tanpa login** — internet hanya untuk cek update dan kurs; data keuangan tidak pernah meninggalkan HP

## Download

Unduh APK terbaru dari halaman Release:

[![Download UangKu Stable v1.5.0](docs/button-stable.png?v=150)](https://github.com/minaverse/uangku/releases/tag/v1.5.0)

Baru di stable v1.5.0: Split Bill, Hutang Piutang, Your Recap, onboarding baru yang bisa dilewati, kategori otomatis, pop-up konfirmasi hapus, dan dukungan **Android 10 ke atas**.

Syarat: **Android 10 ke atas**. Ukuran APK sekitar 24 MB. Install langsung menimpa versi sebelumnya, data tetap aman.

## Canary

Versi canary adalah build prerelease untuk mencoba fitur baru sebelum masuk stable. Download stable v1.5.0 di atas tetap pilihan utama untuk pemakaian harian.

[![Download UangKu Canary v1.5.0-canary.1](docs/button-canary.png?v=150)](https://github.com/minaverse/uangku/releases/tag/v1.5.0-canary.1)

Canary v1.5.0-canary.1 berisi fitur yang sama dengan stable v1.5.0 (Split Bill, Hutang Piutang, Your Recap, onboarding baru, kategori otomatis, Android 10 ke atas), ditambah satu fitur khusus canary:

- **Auto-detect transaksi** dari notifikasi bank dan e-wallet, masuk antrean review sebelum disimpan (tidak ada di stable)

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

Data keuanganmu tidak pernah meninggalkan HP, kecuali file backup yang kamu ekspor sendiri. Internet hanya dipakai saat kamu cek update (versi aplikasi) dan memperbarui kurs (kode mata uang saja, tanpa nominal atau saldo).

## Contributing

Kontribusi terbuka. Untuk melaporkan bug atau mengusulkan fitur, buka [issue](https://github.com/minaverse/uangku/issues). Untuk perbaikan kode, buat pull request dari fork kamu dan jelaskan perubahan serta cara mengujinya.

## Disclaimer

UangKu adalah alat bantu pencatatan keuangan pribadi, bukan nasihat keuangan. Semua data tersimpan lokal di perangkat kamu, jadi backup data secara berkala adalah tanggung jawab kamu sendiri. Gunakan aplikasi ini atas risiko kamu sendiri.

---

<div align="center">

Dibuat oleh [minaverse](https://github.com/minaverse)

</div>
