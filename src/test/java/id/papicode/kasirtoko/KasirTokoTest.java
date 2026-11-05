package id.papicode.kasirtoko;

import id.papicode.kasirtoko.db.DataContoh;
import id.papicode.kasirtoko.model.*;
import id.papicode.kasirtoko.service.Gagal;
import id.papicode.kasirtoko.service.LaporanService;
import id.papicode.kasirtoko.service.Struk;
import id.papicode.kasirtoko.ui.Ikon;
import id.papicode.kasirtoko.util.Csv;
import id.papicode.kasirtoko.util.Password;
import id.papicode.kasirtoko.util.Rupiah;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class KasirTokoTest {

    /** Jam yang bisa dimajukan untuk menguji penguncian login. */
    static class JamUji extends Clock {
        Instant t = LocalDateTime.of(2026, 3, 14, 10, 0).atZone(ZoneId.of("Asia/Jakarta")).toInstant();
        @Override public ZoneId getZone() { return ZoneId.of("Asia/Jakarta"); }
        @Override public Clock withZone(ZoneId z) { return this; }
        @Override public Instant instant() { return t; }
        void maju(Duration d) { t = t.plus(d); }
    }

    @TempDir Path tmp;
    JamUji jam;
    Konteks k;
    Pengguna admin;

    @BeforeEach
    void siap() {
        jam = new JamUji();
        k = new Konteks(tmp.resolve("uji.db").toFile(), jam);
        k.auth.pastikanAdminAwal();
        admin = k.auth.login("admin", "admin123");
    }

    Pengguna kasirBaru() {
        k.auth.tambah(admin, "dewi", "Dewi Lestari", Pengguna.KASIR, "rahasia1");
        return k.auth.login("dewi", "rahasia1");
    }

    Produk produk(String barcode, String nama, long beli, long jual, int stok) {
        return k.produk.simpan(admin, new Produk(0, barcode, nama, null, null, "pcs", beli, jual, 0, 2, true), stok);
    }

    // ---------------- data contoh ----------------

    @Test
    void dataContohLengkapDanKonsisten() {
        DataContoh.isi(k.db, jam);
        assertEquals(50, k.db.angka("SELECT COUNT(*) FROM produk"));
        assertEquals(3, k.db.angka("SELECT COUNT(*) FROM pengguna"));
        long trx = k.db.angka("SELECT COUNT(*) FROM transaksi");
        assertTrue(trx > 900, "transaksi contoh: " + trx);
        assertEquals(0, k.db.angka("SELECT COUNT(*) FROM produk WHERE stok < 0"));
        assertEquals(trx, k.db.angka("SELECT COUNT(DISTINCT nomor) FROM transaksi"));
        // total = jumlah subtotal item - diskon
        assertEquals(0, k.db.angka("""
                SELECT COUNT(*) FROM transaksi t WHERE t.total <> (SELECT SUM(subtotal) FROM transaksi_item i WHERE i.transaksi_id=t.id) - t.diskon"""));
        // stok akhir sama dengan mutasi terakhir
        assertEquals(0, k.db.angka("""
                SELECT COUNT(*) FROM produk p WHERE p.stok <> (SELECT stok_akhir FROM mutasi_stok m WHERE m.produk_id=p.id ORDER BY m.waktu DESC, m.id DESC LIMIT 1)"""));
        assertFalse(k.produk.menipis().isEmpty());
        LocalDate h = LocalDate.now(jam);
        LaporanService.Ringkasan r = k.laporan.ringkasan(h.minusDays(29), h);
        assertEquals(trx, r.transaksi());
        assertEquals(r.omzet(), k.laporan.omzetHarian(h.minusDays(29), h).values().stream().mapToLong(Long::longValue).sum());
        assertThrows(IllegalStateException.class, () -> DataContoh.isi(k.db, jam), "tidak boleh diisi dua kali");
        // kasir contoh bisa login
        assertEquals("Dewi Lestari", k.auth.login("dewi", "kasir123").nama());
    }

    // ---------------- keamanan akun ----------------

    @Test
    void hashPasswordBersaltDanBisaDiverifikasi() {
        String a = Password.hash("admin123"), b = Password.hash("admin123");
        assertNotEquals(a, b);
        assertTrue(a.startsWith("pbkdf2$"));
        assertTrue(Password.cocok("admin123", a));
        assertFalse(Password.cocok("admin124", a));
        assertFalse(Password.cocok("admin123", "rusak"));
        assertFalse(k.db.satu("SELECT hash FROM pengguna WHERE username='admin'", rs -> rs.getString(1)).contains("admin123"));
    }

    @Test
    void loginSalahPesannyaSamaDanAkunTerkunciSetelahLimaKali() {
        Gagal g1 = assertThrows(Gagal.class, () -> k.auth.login("admin", "salah"));
        Gagal g2 = assertThrows(Gagal.class, () -> k.auth.login("tidakada", "salah"));
        assertEquals(g1.getMessage(), g2.getMessage(), "jangan bocorkan username mana yang ada");
        for (int i = 0; i < 4; i++) assertThrows(Gagal.class, () -> k.auth.login("admin", "salah"));
        Gagal kunci = assertThrows(Gagal.class, () -> k.auth.login("admin", "admin123"));
        assertTrue(kunci.getMessage().contains("Terlalu banyak"), kunci.getMessage());
        jam.maju(Duration.ofMinutes(6));
        assertEquals("admin", k.auth.login("admin", "admin123").username());
    }

    @Test
    void gantiPasswordMembatalkanPasswordLama() {
        assertThrows(Gagal.class, () -> k.auth.gantiPassword(admin, "keliru", "baru12345"));
        assertThrows(Gagal.class, () -> k.auth.gantiPassword(admin, "admin123", "123"));
        k.auth.gantiPassword(admin, "admin123", "baru12345");
        assertThrows(Gagal.class, () -> k.auth.login("admin", "admin123"));
        assertNotNull(k.auth.login("admin", "baru12345"));
    }

    @Test
    void penggunaNonaktifTidakBisaLoginDanSesiDitolak() {
        Pengguna dewi = kasirBaru();
        k.auth.setAktif(admin, dewi.id(), false);
        assertThrows(Gagal.class, () -> k.auth.login("dewi", "rahasia1"));
        assertThrows(Gagal.class, () -> k.auth.segarkan(dewi), "sesi kasir yang sedang terbuka ikut batal");
        assertThrows(Gagal.class, () -> k.auth.setAktif(admin, admin.id(), false), "tidak boleh menonaktifkan diri sendiri");
        assertThrows(Gagal.class, () -> k.auth.tambah(admin, "dewi", "Dewi 2", Pengguna.KASIR, "rahasia1"), "username dobel");
        assertThrows(Gagal.class, () -> k.auth.tambah(admin, "a b", "Spasi", Pengguna.KASIR, "rahasia1"));
    }

    @Test
    void kasirTidakBisaAksiAdmin() {
        Pengguna dewi = kasirBaru();
        Produk p = produk("1234567", "Teh Botol", 4800, 6000, 10);
        assertThrows(Gagal.class, () -> k.produk.simpan(dewi, p, 0));
        assertThrows(Gagal.class, () -> k.produk.hapus(dewi, p.id()));
        assertThrows(Gagal.class, () -> k.produk.koreksiStok(dewi, p.id(), 5, "opname"));
        assertThrows(Gagal.class, () -> k.auth.tambah(dewi, "budi", "Budi", Pengguna.ADMIN, "rahasia1"));
        assertThrows(Gagal.class, () -> k.pengaturan.simpan(dewi, java.util.Map.of("nama_toko", "X")));
        Transaksi t = k.transaksi.bayar(dewi, List.of(new BarisBeli(p.id(), 1)), 0, "TUNAI", 10_000);
        assertThrows(Gagal.class, () -> k.transaksi.batal(dewi, t.id(), "salah input"));
        assertEquals(15, k.produk.tambahStok(dewi, p.id(), 6, "kiriman") );
    }

    // ---------------- produk ----------------

    @Test
    void validasiProdukDanBarcodeUnik() {
        produk("899111", "Indomie Goreng", 2900, 3500, 40);
        assertThrows(Gagal.class, () -> produk("899111", "Lain", 1000, 2000, 1), "barcode dobel");
        assertThrows(Gagal.class, () -> produk(null, " ", 1000, 2000, 1), "nama kosong");
        assertThrows(Gagal.class, () -> produk(null, "Gratis", 0, 0, 1), "harga 0");
        assertThrows(Gagal.class, () -> produk("ab cd!", "Aneh", 1, 2, 1), "barcode berkarakter aneh");
        assertEquals(1, k.produk.daftar("indo", null, false).size());
        assertEquals(1, k.produk.daftar("899111", null, false).size());
        assertEquals(0, k.produk.daftar("%", null, false).size(), "wildcard LIKE di-escape");
    }

    @Test
    void koreksiStokWajibAlasanDanTercatat() {
        Produk p = produk("777001", "Gula 1 kg", 16800, 18500, 20);
        assertThrows(Gagal.class, () -> k.produk.koreksiStok(admin, p.id(), 18, " "));
        k.produk.koreksiStok(admin, p.id(), 18, "2 bocor");
        var m = k.produk.riwayatStok(p.id(), 5);
        assertEquals("KOREKSI", m.get(0).jenis());
        assertEquals(-2, m.get(0).qty());
        assertEquals(18, m.get(0).stokAkhir());
    }

    @Test
    void hapusProdukBerriwayatHanyaDinonaktifkan() {
        Produk a = produk("100", "Sudah Laku", 1000, 1500, 5);
        Produk b = produk("200", "Belum Laku", 1000, 1500, 5);
        k.transaksi.bayar(admin, List.of(new BarisBeli(a.id(), 1)), 0, "QRIS", 0);
        assertFalse(k.produk.hapus(admin, a.id()));
        assertFalse(k.produk.byId(a.id()).aktif());
        assertTrue(k.produk.hapus(admin, b.id()));
        assertNull(k.produk.byId(b.id()));
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(a.id(), 1)), 0, "QRIS", 0), "produk nonaktif tidak bisa dijual");
    }

    // ---------------- transaksi ----------------

    @Test
    void bayarMenghitungUlangDariDatabaseDanMengurangiStok() {
        Produk mie = produk("089686010947", "Indomie Goreng", 2900, 3500, 40);
        Produk aqua = produk("8886008101053", "Aqua 600 ml", 3000, 4000, 24);
        // keranjang di layar masih memakai harga lama; server memakai harga terbaru
        k.produk.simpan(admin, new Produk(mie.id(), mie.barcode(), mie.nama(), null, null, "bks", 2900, 3700, 0, 5, true), 0);
        Transaksi t = k.transaksi.bayar(admin, List.of(new BarisBeli(mie.id(), 2), new BarisBeli(aqua.id(), 1), new BarisBeli(mie.id(), 1)),
                500, "TUNAI", 20_000);
        assertEquals(3 * 3700 + 4000, t.subtotal());
        assertEquals(t.subtotal() - 500, t.total());
        assertEquals(20_000 - t.total(), t.kembali());
        assertEquals(t.total() - (3 * 2900 + 3000), t.laba());
        assertEquals(37, k.produk.byId(mie.id()).stok());
        assertEquals(23, k.produk.byId(aqua.id()).stok());
        List<ItemTransaksi> it = k.transaksi.item(t.id());
        assertEquals(2, it.size(), "baris produk yang sama digabung");
        assertEquals(3, it.get(0).qty());
        assertEquals("TK-260314-0001", t.nomor());
        Transaksi t2 = k.transaksi.bayar(admin, List.of(new BarisBeli(aqua.id(), 1)), 0, "QRIS", 0);
        assertEquals("TK-260314-0002", t2.nomor());
        assertEquals(4000, t2.bayar(), "non tunai selalu pas");
        assertEquals(0, t2.kembali());
        jam.maju(Duration.ofDays(1));
        assertEquals("TK-260315-0001", k.transaksi.bayar(admin, List.of(new BarisBeli(aqua.id(), 1)), 0, "DEBIT", 0).nomor(), "nomor reset tiap hari");
    }

    @Test
    void bayarDitolakDanTidakAdaYangTersimpan() {
        Produk p = produk("555", "Beras 5 kg", 71000, 78000, 3);
        Produk q = produk("556", "Minyak 2 L", 35000, 38500, 10);
        long trxAwal = k.db.angka("SELECT COUNT(*) FROM transaksi");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(), 0, "TUNAI", 0), "keranjang kosong");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(q.id(), 1), new BarisBeli(p.id(), 4)), 0, "TUNAI", 500_000), "stok kurang");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 1)), 0, "TUNAI", 50_000), "uang kurang");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 1)), 80_000, "TUNAI", 100_000), "diskon > subtotal");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 1)), -1, "TUNAI", 100_000), "diskon negatif");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 0)), 0, "TUNAI", 100_000), "qty 0");
        assertThrows(Gagal.class, () -> k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 1)), 0, "BON", 100_000), "metode aneh");
        assertEquals(trxAwal, k.db.angka("SELECT COUNT(*) FROM transaksi"));
        assertEquals(10, k.produk.byId(q.id()).stok(), "stok minyak tidak ikut berkurang (rollback)");
        assertEquals(3, k.produk.byId(p.id()).stok());
    }

    @Test
    void duaKasirRebutanStokTerakhirHanyaSatuYangBerhasil() throws Exception {
        Produk p = produk("999", "Gas Elpiji 3 kg", 18000, 22000, 5);
        int n = 8;
        ExecutorService ex = Executors.newFixedThreadPool(n);
        CountDownLatch mulai = new CountDownLatch(1);
        AtomicInteger sukses = new AtomicInteger();
        List<Future<?>> f = new ArrayList<>();
        File file = tmp.resolve("uji.db").toFile();
        for (int i = 0; i < n; i++) {
            f.add(ex.submit(() -> {
                Konteks lain = new Konteks(file, jam); // seperti komputer kasir kedua
                mulai.await();
                try {
                    lain.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 2)), 0, "TUNAI", 50_000);
                    sukses.incrementAndGet();
                } catch (Gagal g) { /* stok habis: wajar */ }
                return null;
            }));
        }
        mulai.countDown();
        for (Future<?> x : f) x.get(30, TimeUnit.SECONDS);
        ex.shutdown();
        assertEquals(2, sukses.get(), "5 stok / 2 per transaksi = maksimal 2 transaksi");
        assertEquals(1, k.produk.byId(p.id()).stok());
        assertEquals(2, k.db.angka("SELECT COUNT(DISTINCT nomor) FROM transaksi"));
    }

    @Test
    void batalMengembalikanStokDanTidakBisaDuaKali() {
        Produk p = produk("321", "Kopi Sachet", 1400, 1700, 30);
        Transaksi t = k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 10)), 0, "TUNAI", 17_000);
        assertEquals(20, k.produk.byId(p.id()).stok());
        assertThrows(Gagal.class, () -> k.transaksi.batal(admin, t.id(), ""), "alasan wajib");
        k.transaksi.batal(admin, t.id(), "Salah scan");
        assertEquals(30, k.produk.byId(p.id()).stok());
        assertTrue(k.transaksi.byId(t.id()).batal());
        assertThrows(Gagal.class, () -> k.transaksi.batal(admin, t.id(), "lagi"));
        LocalDate h = LocalDate.now(jam);
        assertEquals(0, k.laporan.ringkasan(h, h).omzet(), "transaksi batal tidak masuk omzet");
    }

    // ---------------- struk, CSV, cadangan, utilitas ----------------

    @Test
    void strukPasLebarKertas() {
        Produk p = produk("8991", "Nama Produk Yang Sangat Panjang Sekali Untuk Kertas Thermal", 1000, 125_000, 10);
        Transaksi t = k.transaksi.bayar(admin, List.of(new BarisBeli(p.id(), 3)), 5_000, "TUNAI", 400_000);
        List<String> b = Struk.susun(t, k.transaksi.item(t.id()), k.pengaturan);
        assertTrue(b.stream().allMatch(s -> s.length() <= 32), String.join("\n", b));
        assertTrue(b.stream().anyMatch(s -> s.startsWith("TOTAL") && s.endsWith("Rp370.000")));
        assertTrue(b.stream().anyMatch(s -> s.startsWith("Kembali") && s.endsWith("30.000")));
        k.pengaturan.simpan(admin, java.util.Map.of("lebar_struk", "48"));
        assertTrue(Struk.susun(t, k.transaksi.item(t.id()), k.pengaturan).stream().allMatch(s -> s.length() <= 48));
        assertThrows(Gagal.class, () -> k.pengaturan.simpan(admin, java.util.Map.of("lebar_struk", "40")));
    }

    @Test
    void csvAmanDariFormulaInjection() throws Exception {
        assertEquals("\"'=HYPERLINK(\"\"x\"\")\"", Csv.sel("=HYPERLINK(\"x\")"));
        assertEquals("'+62812", Csv.sel("+62812"));
        assertEquals("'-1+1", Csv.sel("-1+1"));
        assertEquals("'@SUM(A1)", Csv.sel("@SUM(A1)"));
        assertEquals("-5000", Csv.sel(-5000L), "angka asli tetap angka");
        assertEquals("\"a;b\"", Csv.sel("a;b"));
        Path f = tmp.resolve("x.csv");
        Csv.tulis(f, List.of("Nama", "Nilai"), List.of(List.of("=1+1", 10L)));
        String isi = Files.readString(f);
        assertTrue(isi.startsWith("﻿Nama;Nilai"));
        assertTrue(isi.contains("'=1+1;10"));
    }

    @Test
    void cadanganDatabaseBisaDibuka() {
        produk("111", "Barang A", 1, 2, 3);
        File cadangan = tmp.resolve("cadangan.db").toFile();
        k.db.cadangkan(cadangan);
        Konteks pulih = new Konteks(cadangan, jam);
        assertEquals(1, pulih.db.angka("SELECT COUNT(*) FROM produk"));
        assertNotNull(pulih.auth.login("admin", "admin123"));
    }

    @Test
    void formatRupiah() {
        assertEquals("Rp12.500", Rupiah.format(12500));
        assertEquals("Rp1.250.000", Rupiah.format(1_250_000));
        assertEquals("Rp0", Rupiah.format(0));
        assertEquals("-Rp500", Rupiah.format(-500));
        assertEquals(12500, Rupiah.parse("Rp 12.500"));
        assertEquals(0, Rupiah.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Rupiah.parse("12a"));
        assertEquals("1,3jt", Rupiah.ringkas(1_250_000));
    }

    @Test
    void semuaIkonBisaDigambar() throws Exception {
        java.lang.reflect.Field f = Ikon.class.getDeclaredField("SVG");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, String> svg = (java.util.Map<String, String>) f.get(null);
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(24, 24, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (String nama : svg.keySet()) {
            java.awt.Graphics2D g = img.createGraphics();
            Ikon.of(nama, 24, java.awt.Color.BLACK).paintIcon(null, g, 0, 0);
            g.dispose();
        }
        assertThrows(IllegalArgumentException.class, () -> Ikon.of("tidak-ada", 16, java.awt.Color.BLACK));
    }
}
