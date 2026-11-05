package id.papicode.kasirtoko.service;

import id.papicode.kasirtoko.db.Database;
import id.papicode.kasirtoko.model.BarisBeli;
import id.papicode.kasirtoko.model.ItemTransaksi;
import id.papicode.kasirtoko.model.Pengguna;
import id.papicode.kasirtoko.model.Transaksi;
import id.papicode.kasirtoko.util.Rupiah;
import id.papicode.kasirtoko.util.Waktu;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pembayaran, nomor nota, pembatalan, dan riwayat transaksi. */
public class TransaksiService {

    public static final List<String> METODE = List.of("TUNAI", "QRIS", "DEBIT");
    public static final int MAKS_QTY = 9_999;

    private static final String SELECT = """
            SELECT t.*, u.nama AS kasir, (SELECT COALESCE(SUM(qty),0) FROM transaksi_item i WHERE i.transaksi_id=t.id) AS jml
            FROM transaksi t JOIN pengguna u ON u.id = t.kasir_id""";

    private final Database db;
    private final ProdukService produk;
    private final Clock jam;

    public TransaksiService(Database db, ProdukService produk, Clock jam) {
        this.db = db;
        this.produk = produk;
        this.jam = jam;
    }

    /**
     * Simpan penjualan. Harga & harga beli diambil ulang dari database, stok dikurangi secara atomik
     * (UPDATE ... WHERE stok >= qty) di dalam satu transaksi, sehingga stok tidak pernah minus
     * walau aplikasi dibuka di dua komputer yang memakai file database yang sama.
     */
    public Transaksi bayar(Pengguna kasir, List<BarisBeli> keranjang, long diskon, String metode, long uangBayar) {
        if (kasir == null) throw new Gagal("Silakan login dulu.");
        if (keranjang == null || keranjang.isEmpty()) throw new Gagal("Keranjang masih kosong.");
        if (!METODE.contains(metode)) throw new Gagal("Metode pembayaran tidak dikenal.");
        if (diskon < 0) throw new Gagal("Diskon tidak boleh negatif.");

        // gabungkan baris produk yang sama
        Map<Long, Integer> gabung = new LinkedHashMap<>();
        for (BarisBeli b : keranjang) {
            if (b.qty() <= 0) throw new Gagal("Jumlah barang harus lebih dari 0.");
            gabung.merge(b.produkId(), b.qty(), Integer::sum);
        }
        for (int q : gabung.values()) if (q > MAKS_QTY) throw new Gagal("Jumlah per barang maksimal " + MAKS_QTY + ".");

        return db.tx(c -> {
            LocalDateTime now = LocalDateTime.now(jam);
            List<Object[]> item = new ArrayList<>();
            long subtotal = 0, modal = 0;
            for (Map.Entry<Long, Integer> e : gabung.entrySet()) {
                Object[] p = Database.satu(c, "SELECT nama, harga_jual, harga_beli, stok, aktif FROM produk WHERE id=?",
                        rs -> new Object[]{rs.getString(1), rs.getLong(2), rs.getLong(3), rs.getInt(4), rs.getInt(5)}, e.getKey());
                if (p == null || (int) p[4] != 1) throw new Gagal("Ada produk yang sudah tidak dijual. Muat ulang keranjang.");
                int qty = e.getValue();
                if ((int) p[3] < qty) throw new Gagal("Stok " + p[0] + " tinggal " + p[3] + ".");
                long harga = (long) p[1];
                subtotal += harga * qty;
                modal += (long) p[2] * qty;
                item.add(new Object[]{e.getKey(), p[0], harga, p[2], qty});
            }
            if (diskon > subtotal) throw new Gagal("Diskon melebihi subtotal.");
            long total = subtotal - diskon;
            long bayar, kembali;
            if ("TUNAI".equals(metode)) {
                if (uangBayar < total) throw new Gagal("Uang bayar kurang " + Rupiah.format(total - uangBayar) + ".");
                bayar = uangBayar;
                kembali = uangBayar - total;
            } else {
                bayar = total; // QRIS & debit selalu pas
                kembali = 0;
            }
            String nomor = nomorBaru(c, now.toLocalDate());
            long id = Database.sisip(c, """
                    INSERT INTO transaksi(nomor,waktu,kasir_id,subtotal,diskon,total,laba,metode,bayar,kembali,status)
                    VALUES(?,?,?,?,?,?,?,?,?,?,'LUNAS')""",
                    nomor, Waktu.db(now), kasir.id(), subtotal, diskon, total, total - modal, metode, bayar, kembali);
            for (Object[] it : item) {
                long pid = (long) it[0];
                int qty = (int) it[4];
                int n = Database.ubah(c, "UPDATE produk SET stok = stok - ? WHERE id=? AND stok >= ?", qty, pid, qty);
                if (n == 0) throw new Gagal("Stok " + it[1] + " baru saja habis.");
                Database.ubah(c, "INSERT INTO transaksi_item(transaksi_id,produk_id,nama,harga,harga_beli,qty,subtotal) VALUES(?,?,?,?,?,?,?)",
                        id, pid, it[1], it[2], it[3], qty, (long) it[2] * qty);
                int akhir = (int) Database.angka(c, "SELECT stok FROM produk WHERE id=?", pid);
                produk.catat(c, pid, "JUAL", -qty, akhir, nomor, kasir.id());
            }
            return Database.satu(c, SELECT + " WHERE t.id=?", TransaksiService::map, id);
        });
    }

    /** Nomor nota harian: TK-yyMMdd-0001. Dibuat di dalam transaksi BEGIN IMMEDIATE sehingga tidak bisa dobel. */
    static String nomorBaru(Connection c, LocalDate tgl) throws SQLException {
        String prefix = "TK-" + tgl.format(DateTimeFormatter.ofPattern("yyMMdd")) + "-";
        String last = Database.satu(c, "SELECT nomor FROM transaksi WHERE nomor LIKE ? ORDER BY nomor DESC LIMIT 1",
                rs -> rs.getString(1), prefix + "%");
        int urut = last == null ? 1 : Integer.parseInt(last.substring(prefix.length())) + 1;
        return prefix + String.format("%04d", urut);
    }

    /** Batalkan transaksi (admin). Stok dikembalikan dan tercatat di mutasi. */
    public void batal(Pengguna aktor, long id, String alasan) {
        AuthService.wajibAdmin(aktor);
        if (alasan == null || alasan.trim().length() < 3) throw new Gagal("Tulis alasan pembatalan.");
        db.tx(c -> {
            String[] t = Database.satu(c, "SELECT status, nomor FROM transaksi WHERE id=?",
                    rs -> new String[]{rs.getString(1), rs.getString(2)}, id);
            if (t == null) throw new Gagal("Transaksi tidak ditemukan.");
            if ("BATAL".equals(t[0])) throw new Gagal("Transaksi ini sudah dibatalkan.");
            Database.ubah(c, "UPDATE transaksi SET status='BATAL', alasan_batal=? WHERE id=?", alasan.trim(), id);
            for (ItemTransaksi it : Database.daftar(c, "SELECT * FROM transaksi_item WHERE transaksi_id=?", TransaksiService::mapItem, id)) {
                Database.ubah(c, "UPDATE produk SET stok = stok + ? WHERE id=?", it.qty(), it.produkId());
                int akhir = (int) Database.angka(c, "SELECT stok FROM produk WHERE id=?", it.produkId());
                produk.catat(c, it.produkId(), "BATAL", it.qty(), akhir, "Batal " + t[1], aktor.id());
            }
            return null;
        });
    }

    public List<Transaksi> daftar(LocalDate dari, LocalDate sampai, String cari) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE t.waktu >= ? AND t.waktu < ?");
        List<Object> p = new ArrayList<>(List.of(Waktu.awal(dari), Waktu.akhir(sampai)));
        if (cari != null && !cari.isBlank()) {
            sql.append(" AND (t.nomor LIKE ? ESCAPE '\\' OR u.nama LIKE ? ESCAPE '\\')");
            String k = "%" + ProdukService.like(cari.trim()) + "%";
            p.add(k);
            p.add(k);
        }
        sql.append(" ORDER BY t.waktu DESC, t.id DESC LIMIT 2000");
        return db.daftar(sql.toString(), TransaksiService::map, p.toArray());
    }

    public Transaksi byId(long id) {
        return db.satu(SELECT + " WHERE t.id=?", TransaksiService::map, id);
    }

    public List<ItemTransaksi> item(long transaksiId) {
        return db.daftar("SELECT * FROM transaksi_item WHERE transaksi_id=? ORDER BY id", TransaksiService::mapItem, transaksiId);
    }

    static Transaksi map(ResultSet rs) throws SQLException {
        return new Transaksi(rs.getLong("id"), rs.getString("nomor"), rs.getString("waktu"), rs.getString("kasir"),
                rs.getLong("subtotal"), rs.getLong("diskon"), rs.getLong("total"), rs.getLong("laba"),
                rs.getString("metode"), rs.getLong("bayar"), rs.getLong("kembali"), rs.getString("status"),
                rs.getString("alasan_batal"), rs.getInt("jml"));
    }

    static ItemTransaksi mapItem(ResultSet rs) throws SQLException {
        return new ItemTransaksi(rs.getLong("produk_id"), rs.getString("nama"), rs.getLong("harga"),
                rs.getInt("qty"), rs.getLong("subtotal"));
    }
}
