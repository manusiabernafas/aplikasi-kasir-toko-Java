# Kasir Toko — Aplikasi Kasir & Stok Desktop (Java Swing + SQLite)

Aplikasi kasir (POS) desktop untuk toko kelontong, minimarket, toko sembako, toko ATK, atau warung. Jalan offline di Windows, Linux, dan macOS. Semua data tersimpan di satu file SQLite, tanpa perlu instal MySQL atau XAMPP.

## Fitur utama
- Layar kasir: scan barcode (scanner USB langsung ketik + Enter), cari nama, filter kategori, klik kartu produk.
- Pengali jumlah saat scan: ketik `3*8992696404441` lalu Enter untuk 3 barang sekaligus.
- Keranjang dengan tombol plus/minus, ubah jumlah, diskon nominal atau persen (`5%`).
- Pembayaran tunai (tombol uang pas & pecahan, kembalian otomatis), QRIS, dan debit.
- Struk thermal 58 mm / 80 mm: pratinjau di layar dan cetak ke printer (Ctrl+P).
- Produk & stok: harga beli/jual, margin otomatis, stok minimum, kategori, stok masuk, opname (koreksi stok), riwayat mutasi stok per barang.
- Riwayat transaksi per periode, cetak ulang struk, pembatalan oleh admin (stok kembali otomatis).
- Laporan: omzet, laba kotor, jumlah transaksi, rata-rata belanja, grafik omzet harian, jam ramai, 10 produk terlaris, metode bayar, daftar barang yang perlu dibelanjakan, ekspor CSV untuk Excel.
- Dua peran: Admin (semua menu) dan Kasir (jualan, lihat stok, catat stok masuk).
- Cadangkan database sekali klik.
- Pintasan keyboard: F2 cari/scan, F4 diskon, F9 bayar, Enter di kolom kosong = bayar, Esc menutup dialog.

## Daftar file
```
kasir-toko-java/
├── pom.xml                      konfigurasi Maven (dependensi & build jar)
├── jalankan.bat / jalankan.sh   build otomatis lalu jalankan
├── src/main/java/id/papicode/kasirtoko/
│   ├── App.java                 titik masuk aplikasi
│   ├── Konteks.java             wadah semua service
│   ├── db/                      Database (koneksi, transaksi), Skema, DataContoh
│   ├── model/                   record: Produk, Transaksi, Pengguna, dll
│   ├── service/                 AuthService, ProdukService, TransaksiService, LaporanService, PengaturanService, Struk
│   ├── util/                    Rupiah, Waktu, Csv (aman Excel), Password (PBKDF2)
│   └── ui/                      Tema, Ikon (SVG garis), komponen, LoginFrame, MainFrame
│       └── halaman/             Kasir, Produk, Riwayat, Laporan, Pengguna, Pengaturan, dialog bayar & struk
├── src/main/resources/fonts/    Hanken Grotesk + IBM Plex Mono (SIL Open Font License)
└── src/test/java/               tes JUnit (18 skenario)
```

## Kebutuhan
- **JDK 17 atau lebih baru** (misal Eclipse Temurin / Adoptium).
- **Apache Maven 3.8+** — atau cukup buka proyek di NetBeans / IntelliJ IDEA / VS Code (Extension Pack for Java), Maven sudah ikut.
- Internet hanya saat build pertama (mengunduh library dari Maven Central).

## Cara menjalankan
1. Ekstrak ZIP.
2. Windows: klik dua kali `jalankan.bat`. Linux/macOS: `./jalankan.sh`.
   Atau manual: `mvn package` lalu `java -jar target/kasir-toko.jar`.
3. Login pertama: **admin / admin123**.
4. Saat database masih kosong, aplikasi menawarkan **data contoh** (50 produk dan penjualan 30 hari). Pilih *Isi data contoh* untuk mencoba, atau abaikan untuk mulai dari nol.
5. Buka **Pengaturan**: isi nama toko, alamat, telepon, catatan struk, dan lebar kertas. **Segera ganti password admin.**
6. Buka **Pengguna** untuk membuat akun kasir.

Di NetBeans/IntelliJ: *Open Project* → pilih folder ini → jalankan kelas `id.papicode.kasirtoko.App`.

### Lokasi database
Default `data/kasir-toko.db` di folder aplikasi. Bisa dipindah, misal ke folder bersama di jaringan:
```
java -Dkasir.db=D:/DataToko/kasir.db -jar target/kasir-toko.jar
```
Untuk mulai bersih, tutup aplikasi lalu hapus/ganti nama file `.db` tersebut.

### Membuat installer .exe (opsional)
JDK 17+ sudah berisi `jpackage`:
```
jpackage --input target --main-jar kasir-toko.jar --name "Kasir Toko" --type exe --win-shortcut --win-menu
```
(Butuh WiX Toolset di Windows. Di Linux pakai `--type deb`, di macOS `--type dmg`.)

## Printer struk
Pasang driver printer thermal (58 mm atau 80 mm) di sistem operasi, lalu pilih printer di dialog cetak. Atur lebar kertas di menu Pengaturan agar baris struk pas. Ukuran huruf disesuaikan otomatis dengan lebar kertas.

## Scanner barcode
Scanner USB model keyboard (HID) langsung bekerja: kursor otomatis berada di kolom cari, scanner mengetik kode lalu Enter, barang masuk keranjang.

## Tes
```
mvn test
```
Menguji data contoh, login & penguncian akun, hak akses kasir vs admin, validasi produk, perhitungan ulang harga di sisi service, stok tidak bisa minus (termasuk 8 kasir rebutan stok terakhir secara bersamaan), nomor nota unik per hari, pembatalan, struk, CSV aman, dan cadangan database.

## Catatan keamanan
- Password disimpan sebagai hash **PBKDF2-HMAC-SHA256** dengan salt acak (120.000 iterasi), dibandingkan dengan waktu konstan.
- Salah password 5 kali → akun terkunci 5 menit. Pesan galat sama untuk username salah maupun password salah.
- Setiap aksi penting memeriksa ulang akun di database: akun yang dinonaktifkan admin langsung tidak bisa bertransaksi walau aplikasinya masih terbuka.
- Harga, harga beli, stok, diskon, dan kembalian **dihitung ulang di service** dari database saat bayar, bukan dari angka di layar.
- Pengurangan stok memakai `UPDATE ... WHERE stok >= qty` di dalam transaksi `BEGIN IMMEDIATE`, sehingga stok tidak pernah minus dan nomor nota tidak pernah dobel walau dua komputer memakai file database yang sama.
- Semua query memakai `PreparedStatement`; kata kunci pencarian di-escape untuk `LIKE`.
- Ekspor CSV memberi tanda `'` pada sel yang diawali `= + - @` agar tidak dijalankan sebagai rumus oleh Excel.
- Produk yang sudah pernah terjual tidak bisa dihapus permanen (hanya dinonaktifkan) supaya riwayat dan laporan tetap benar.

## Lisensi pihak ketiga
- FlatLaf (Apache 2.0), sqlite-jdbc (Apache 2.0), SLF4J (MIT).
- Font Hanken Grotesk dan IBM Plex Mono: SIL Open Font License 1.1 (`src/main/resources/fonts/OFL.txt`).
- Bentuk ikon mengikuti Lucide (ISC License).
