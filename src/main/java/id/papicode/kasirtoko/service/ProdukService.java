package id.papicode.kasirtoko.service;

import id.papicode.kasirtoko.db.Database;
import id.papicode.kasirtoko.model.Kategori;
import id.papicode.kasirtoko.model.Pengguna;
import id.papicode.kasirtoko.model.Produk;
import id.papicode.kasirtoko.util.Waktu;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Data produk, kategori, dan mutasi stok. */
public class ProdukService {

    private static final String SELECT = """
            SELECT p.*, k.nama AS kategori FROM produk p
            LEFT JOIN kategori k ON k.id = p.kategori_id""";

    private final Database db;
    private final Clock jam;

    public ProdukService(Database db, Clock jam) {
        this.db = db;
        this.jam = jam;
    }

    /** Cari produk berdasarkan nama atau barcode. kategoriId null = semua. */
    public List<Produk> daftar(String cari, Long kategoriId, boolean termasukNonaktif) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> p = new ArrayList<>();
        if (!termasukNonaktif) sql.append(" AND p.aktif=1");
        if (kategoriId != null) { sql.append(" AND p.kategori_id=?"); p.add(kategoriId); }
        if (cari != null && !cari.isBlank()) {
            sql.append(" AND (p.nama LIKE ? ESCAPE '\\' OR p.barcode = ?)");
            p.add("%" + like(cari.trim()) + "%");
            p.add(cari.trim());
        }
        sql.append(" ORDER BY p.nama");
        return db.daftar(sql.toString(), ProdukService::map, p.toArray());
    }

    public Produk byBarcode(String barcode) {
        if (barcode == null || barcode.isBlank()) return null;
        return db.satu(SELECT + " WHERE p.barcode=? AND p.aktif=1", ProdukService::map, barcode.trim());
    }

    public Produk byId(long id) {
        return db.satu(SELECT + " WHERE p.id=?", ProdukService::map, id);
    }

    public List<Produk> menipis() {
        return db.daftar(SELECT + " WHERE p.aktif=1 AND p.stok <= p.stok_min ORDER BY p.stok, p.nama", ProdukService::map);
    }

    /** Tambah (id 0) atau ubah produk. Stok tidak diubah di sini; pakai tambahStok/koreksiStok agar tercatat. */
    public Produk simpan(Pengguna aktor, Produk p, int stokAwal) {
        AuthService.wajibAdmin(aktor);
        String nama = p.nama() == null ? "" : p.nama().trim();
        if (nama.isEmpty()) throw new Gagal("Nama produk wajib diisi.");
        if (nama.length() > 120) throw new Gagal("Nama produk terlalu panjang.");
        if (p.hargaJual() <= 0) throw new Gagal("Harga jual harus lebih dari 0.");
        if (p.hargaBeli() < 0) throw new Gagal("Harga beli tidak boleh negatif.");
        if (p.stokMin() < 0) throw new Gagal("Stok minimum tidak boleh negatif.");
        if (stokAwal < 0) throw new Gagal("Stok awal tidak boleh negatif.");
        String barcode = p.barcode() == null || p.barcode().isBlank() ? null : p.barcode().trim();
        if (barcode != null && !barcode.matches("[A-Za-z0-9\\-]{3,40}")) throw new Gagal("Barcode hanya huruf/angka, 3-40 karakter.");
        String satuan = p.satuan() == null || p.satuan().isBlank() ? "pcs" : p.satuan().trim();
        return db.tx(c -> {
            if (barcode != null && Database.angka(c, "SELECT COUNT(*) FROM produk WHERE barcode=? AND id<>?", barcode, p.id()) > 0) {
                throw new Gagal("Barcode " + barcode + " sudah dipakai produk lain.");
            }
            long id = p.id();
            if (id == 0) {
                id = Database.sisip(c, """
                        INSERT INTO produk(barcode,nama,kategori_id,satuan,harga_beli,harga_jual,stok,stok_min,aktif)
                        VALUES(?,?,?,?,?,?,?,?,?)""",
                        barcode, nama, p.kategoriId(), satuan, p.hargaBeli(), p.hargaJual(), stokAwal, p.stokMin(), p.aktif() ? 1 : 0);
                if (stokAwal > 0) catat(c, id, "AWAL", stokAwal, stokAwal, "Stok awal", aktor.id());
            } else {
                int n = Database.ubah(c, """
                        UPDATE produk SET barcode=?, nama=?, kategori_id=?, satuan=?, harga_beli=?, harga_jual=?, stok_min=?, aktif=?
                        WHERE id=?""",
                        barcode, nama, p.kategoriId(), satuan, p.hargaBeli(), p.hargaJual(), p.stokMin(), p.aktif() ? 1 : 0, id);
                if (n == 0) throw new Gagal("Produk tidak ditemukan.");
            }
            return Database.satu(c, SELECT + " WHERE p.id=?", ProdukService::map, id);
        });
    }

    /** Hapus produk. Jika sudah pernah terjual, produk hanya dinonaktifkan agar riwayat tetap utuh. */
    public boolean hapus(Pengguna aktor, long id) {
        AuthService.wajibAdmin(aktor);
        return db.tx(c -> {
            long dipakai = Database.angka(c, "SELECT COUNT(*) FROM transaksi_item WHERE produk_id=?", id);
            if (dipakai > 0) {
                Database.ubah(c, "UPDATE produk SET aktif=0 WHERE id=?", id);
                return false;
            }
            Database.ubah(c, "DELETE FROM mutasi_stok WHERE produk_id=?", id);
            Database.ubah(c, "DELETE FROM produk WHERE id=?", id);
            return true;
        });
    }

    /** Barang datang dari supplier (kasir dan admin boleh). */
    public int tambahStok(Pengguna aktor, long produkId, int qty, String ket) {
        if (qty <= 0) throw new Gagal("Jumlah stok masuk harus lebih dari 0.");
        if (qty > 100_000) throw new Gagal("Jumlah terlalu besar.");
        return db.tx(c -> {
            if (Database.ubah(c, "UPDATE produk SET stok = stok + ? WHERE id=?", qty, produkId) == 0) throw new Gagal("Produk tidak ditemukan.");
            int akhir = (int) Database.angka(c, "SELECT stok FROM produk WHERE id=?", produkId);
            catat(c, produkId, "MASUK", qty, akhir, ket, aktor.id());
            return akhir;
        });
    }

    /** Stok opname: samakan stok sistem dengan hitungan fisik (admin). */
    public int koreksiStok(Pengguna aktor, long produkId, int stokFisik, String ket) {
        AuthService.wajibAdmin(aktor);
        if (stokFisik < 0) throw new Gagal("Stok tidak boleh negatif.");
        if (ket == null || ket.isBlank()) throw new Gagal("Tulis alasan koreksi (misal: hasil opname, barang rusak).");
        return db.tx(c -> {
            Long lama = Database.satu(c, "SELECT stok FROM produk WHERE id=?", rs -> rs.getLong(1), produkId);
            if (lama == null) throw new Gagal("Produk tidak ditemukan.");
            int selisih = stokFisik - lama.intValue();
            if (selisih == 0) return stokFisik;
            Database.ubah(c, "UPDATE produk SET stok=? WHERE id=?", stokFisik, produkId);
            catat(c, produkId, "KOREKSI", selisih, stokFisik, ket.trim(), aktor.id());
            return stokFisik;
        });
    }

    public record Mutasi(String waktu, String jenis, int qty, int stokAkhir, String keterangan, String oleh) { }

    public List<Mutasi> riwayatStok(long produkId, int batas) {
        return db.daftar("""
                SELECT m.waktu, m.jenis, m.qty, m.stok_akhir, m.keterangan, u.nama FROM mutasi_stok m
                LEFT JOIN pengguna u ON u.id = m.pengguna_id WHERE m.produk_id=? ORDER BY m.id DESC LIMIT ?""",
                rs -> new Mutasi(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getString(5), rs.getString(6)),
                produkId, batas);
    }

    void catat(Connection c, long produkId, String jenis, int qty, int stokAkhir, String ket, long penggunaId) throws SQLException {
        Database.ubah(c, "INSERT INTO mutasi_stok(produk_id,waktu,jenis,qty,stok_akhir,keterangan,pengguna_id) VALUES(?,?,?,?,?,?,?)",
                produkId, Waktu.db(LocalDateTime.now(jam)), jenis, qty, stokAkhir, ket, penggunaId);
    }

    // ---------------- kategori ----------------

    public List<Kategori> kategori() {
        return db.daftar("SELECT id, nama FROM kategori ORDER BY nama", rs -> new Kategori(rs.getLong(1), rs.getString(2)));
    }

    public Kategori tambahKategori(Pengguna aktor, String nama) {
        AuthService.wajibAdmin(aktor);
        String n = nama == null ? "" : nama.trim();
        if (n.isEmpty() || n.length() > 40) throw new Gagal("Nama kategori 1-40 karakter.");
        if (db.angka("SELECT COUNT(*) FROM kategori WHERE nama=?", n) > 0) throw new Gagal("Kategori sudah ada.");
        return db.tx(c -> new Kategori(Database.sisip(c, "INSERT INTO kategori(nama) VALUES(?)", n), n));
    }

    public void hapusKategori(Pengguna aktor, long id) {
        AuthService.wajibAdmin(aktor);
        db.tx(c -> {
            Database.ubah(c, "UPDATE produk SET kategori_id=NULL WHERE kategori_id=?", id);
            Database.ubah(c, "DELETE FROM kategori WHERE id=?", id);
            return null;
        });
    }

    static String like(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    static Produk map(ResultSet rs) throws SQLException {
        long kat = rs.getLong("kategori_id");
        Long kategoriId = rs.wasNull() ? null : kat;
        return new Produk(rs.getLong("id"), rs.getString("barcode"), rs.getString("nama"),
                kategoriId, rs.getString("kategori"), rs.getString("satuan"),
                rs.getLong("harga_beli"), rs.getLong("harga_jual"), rs.getInt("stok"), rs.getInt("stok_min"),
                rs.getInt("aktif") == 1);
    }
}
