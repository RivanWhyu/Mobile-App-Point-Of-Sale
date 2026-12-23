# Mobile App POS(Point Of Sale)

## Identitas Pembuat

- Nama: Rivan Wahyu Mardoni
- NIM: 2305101014
- Kelas: 7B
- Program Studi: Teknik Informatika
- Mata Kuliah: Pemrograman Mobile
- Tahun Akademik: 2026-2027

## Deskripsi Proyek

Repository ini berisi source code dan dokumentasi hasil pengerjaan aplikasi mobile Point of sale untuk memenuhi tugas akhir mata kuliah Pemrograman Mobile. Proyek ini merupakan aplikasi Android bernama Kejar Cuan yang dikembangkan untuk membantu pengelola toko dalam mengelola produk dan aktivitas pembelian pelanggan. Aplikasi ini berfokus pada pengelolaan data produk dan proses transaksi pembelian pelanggan. Melalui aplikasi ini, pengelola toko dapat mengelola informasi barang yang tersedia, melihat daftar produk, serta membantu proses penghitungan transaksi.

## Fitur Aplikasi

1. **Dashboard / Beranda Pintar:**
   - Ringkasan Total Omzet Harian, Jumlah Jenis Produk, Total Stok Barang, dan Nilai Barang Toko.
   - Kartu Akses Cepat ke menu Kasir, Produk, dan Riwayat.
   - Daftar 5 Produk Terlaris secara real-time.
   - Peringatan Rekomendasi Restok untuk produk dengan stok menipis.

2. **Kasir POS & Transaksi Penjualan:**
   - Pencarian produk kasir dan filter chip kategori dinamis.
   - Floating Cart Summary Bar dengan indikator badge kuantitas item.
   - Modal Keranjang Belanja simetris untuk menambah/mengurangi/menghapus item belanja.
   - Kalkulator pembayaran tunai dengan fitur Pilihan Uang Cepat (Uang Pas, Rp5.000, Rp10.000, Rp20.000, Rp50.000, Rp100.000).
   - Indikator kartu dinamis KEMBALIAN (Hijau) atau UANG KURANG (Merah) secara real-time.

3. **Katalog & Manajemen Produk (CRUD):**
   - Tambah produk baru lengkap dengan pilihan foto dari galeri.
   - Edit nama, harga jual, kategori, dan jumlah stok produk.
   - Hapus produk dengan dialog konfirmasi keamanan.
   - Fitur pencarian cepat katalog produk.

4. **Manajemen Kategori & Detail Kategori:**
   - Ringkasan Total Kategori dan Total Produk terdaftar.
   - Tambah, edit nama, dan hapus kategori toko.
   - Halaman Detail Kategori untuk melihat daftar produk dalam kategori tertentu.
   - Fitur mengeluarkan produk dari kategori (memindahkan produk ke kategori "Lainnya") tanpa menghapus produk dari database.

5. **Riwayat Transaksi & Struk Digital:**
   - Laporan daftar transaksi penjualan toko.
   - Filter periode waktu: Semua Periode, Hari Ini, Bulan Ini, dan Filter Tanggal Kalender.
   - Modal Struk Digital (Digital Receipt) modern yang menampilkan ID Transaksi, tanggal & jam, rincian produk, total harga, uang dibayar, dan nominal kembalian.

6. **Pengaturan Toko & Tampilan (Light & Dark Mode):**
   - Pengaturan Nama Toko dan Logo Toko kustom dari galeri.
   - Pengalihan mode tema Terang (Light Mode) dan Gelap (Dark Navy Mode #080F1D) secara instant dan terintegrasi menyeluruh.
   - Pengaturan preferensi Ukuran Teks dan Bahasa Aplikasi.

## Teknologi yang Digunakan

### Mobile
- Bahasa Pemrograman: Kotlin (JDK 17)
- Framework: AndroidX AppCompat dan Material Design 3 Components
- Tools: Android Studio, Gradle Build System, Android SDK

### Database (Jika ada)
- DBMS: SQLite (via Android Room Persistence Library)
- Nama Database: storeapp_database

## Arsitektur Aplikasi

Aplikasi ini menggunakan pendekatan Local-First Architecture:

1. **UI Layer (Fragment & ViewBinding):** Menampilkan komponen antarmuka, mengelola respons gestur, serta menyinkronkan tema Light/Dark Mode dan Window Insets.
2. **Business Logic Layer (Coroutines & Flow):** Mengolah logika kalkulasi harga, transaksi atomik @Transaction Room, validasi stok barang, dan filter periode tanggal.
3. **Data Layer (Room DAO & SharedPreferences):** Mengelola penyimpanan data lokal secara permanen tanpa memerlukan koneksi internet eksternal.


## Struktur Repository

- [database](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/tree/main/app/src/main/java/com/example/storeapp/database): Entity, DAO, dan Migration Room Database (AppDatabase.kt, ProdukEntity.kt, TransaksiEntity.kt, DetailTransaksiEntity.kt, KategoriEntity.kt)
- [MainActivity.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/MainActivity.kt): Activity Utama, Navigation Bar, Insets, & BackStack
- [DashboardFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/DashboardFragment.kt): Fragment Beranda & Ringkasan Metrik
- [ProdukFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/ProdukFragment.kt): Fragment Katalog Produk (CRUD)
- [KasirFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/KasirFragment.kt): Fragment Kasir POS, Keranjang, & Pembayaran
- [RiwayatFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/RiwayatFragment.kt): Fragment Riwayat Transaksi & Struk Digital
- [ProfileFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/ProdukFragment.kt): Fragment Pengaturan Toko & Mode Tema
- [KategoriManagementFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/KategoriManagementFragment.kt): Manajemen Kategori Toko
- [DetailKategoriFragment.kt](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/blob/main/app/src/main/java/com/example/storeapp/DetailKategoriFragment.kt): Halaman Detail Produk per Kategori
- [drawable](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/tree/main/app/src/main/res/drawable): Shape Background, Pill, & Vector Icons
- [layout](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/tree/main/app/src/main/res/layout): Layout XML Halaman, Item, & Modal Popup Struk Digital
- [values](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/tree/main/app/src/main/res/values): Colors, Themes, & Strings (Light Mode)
- [values-night](https://github.com/RivanWhyu/Mobile-App-Point-Of-Sale/tree/main/app/src/main/res/values-night): Colors & Themes (Dark Navy Mode)

## Persyaratan Menjalankan Aplikasi

1. **Android Studio:** Android Studio Electric Eel (2022.1.1) atau versi lebih baru (Direkomendasikan Android Studio 2026.2.1+).
2. **Android SDK:**
   - Minimum SDK: API 24 (Android 7.0 Nougat)
   - Target / Compile SDK: API 34 (Android 14) atau lebih baru
3. **Java Development Kit:** JDK 17
4. **Perangkat Pengujian:** Perangkat Android Fisik atau Android Virtual Device (Emulator) dengan RAM minimal 4 GB.

## Cara Menjalankan Aplikasi

1. **Clone Repository:**
   git clone https://github.com/username/storeapp.git
2. **Buka Proyek di Android Studio:**
   - Buka Android Studio -> Pilih File > Open -> Arahkan ke folder proyek StoreApp.
3. **Sinkronisasi Gradle:**
   - Biarkan Android Studio mengunduh dependensi dan melakukan Gradle Sync otomatis.
4. **Jalankan Aplikasi:**
   - Hubungkan perangkat Android (atau jalankan Emulator).
   - Klik tombol Run 'app' (Shift + F10) di toolbar Android Studio.

## Konfigurasi Database

1. Aplikasi ini berbasis Local-First Database (Android Room Persistence Library).
2. Tidak memerlukan instalasi atau konfigurasi server database eksternal (seperti MySQL/PostgreSQL).
3. Database storeapp_database secara otomatis dibuat serta di-migrasikan oleh Room Library saat aplikasi pertama kali dijalankan di perangkat.

## Referensi

1. Dokumentasi resmi Android Developers: https://developer.android.com/
2. Dokumentasi Kotlin: https://kotlinlang.org/docs/home.html
3. Dokumentasi Android Studio: https://developer.android.com/studio