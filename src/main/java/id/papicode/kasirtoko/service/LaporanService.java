package id.papicode.kasirtoko.service;

import id.papicode.kasirtoko.db.Database;
import id.papicode.kasirtoko.util.Waktu;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Angka-angka untuk laporan pemilik. Transaksi BATAL tidak dihitung. */
public class LaporanService {

    private final Database db;

    public LaporanService(Database db) { this.db = db; }

    public record Ringkasan(long omzet, long laba, long transaksi, long itemTerjual, long diskon) {
        public long rataRata() { return transaksi == 0 ? 0 : omzet / transaksi; }
    }

    public record Terlaris(String nama, long qty, long omzet, long laba) { }

    public Ringkasan ringkasan(LocalDate dari, LocalDate sampai) {
        String a = Waktu.awal(dari), b = Waktu.akhir(sampai);
        return db.satu("""
                SELECT COALESCE(SUM(total),0), COALESCE(SUM(laba),0), COUNT(*), COALESCE(SUM(diskon),0),
                  (SELECT COALESCE(SUM(i.qty),0) FROM transaksi_item i JOIN transaksi t2 ON t2.id=i.transaksi_id
                   WHERE t2.status='LUNAS' AND t2.waktu >= ? AND t2.waktu < ?)
                FROM transaksi WHERE status='LUNAS' AND waktu >= ? AND waktu < ?""",
                rs -> new Ringkasan(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(5), rs.getLong(4)),
                a, b, a, b);
    }

    /** Omzet per hari, termasuk hari tanpa penjualan (nilai 0) agar grafik tidak bolong. */
    public Map<LocalDate, Long> omzetHarian(LocalDate dari, LocalDate sampai) {
        Map<LocalDate, Long> out = new LinkedHashMap<>();
        for (LocalDate d = dari; !d.isAfter(sampai); d = d.plusDays(1)) out.put(d, 0L);
        db.daftar("""
                SELECT substr(waktu,1,10), SUM(total) FROM transaksi
                WHERE status='LUNAS' AND waktu >= ? AND waktu < ? GROUP BY 1""",
                rs -> { out.put(LocalDate.parse(rs.getString(1)), rs.getLong(2)); return null; },
                Waktu.awal(dari), Waktu.akhir(sampai));
        return out;
    }

    /** Jumlah transaksi per jam (0-23) untuk melihat jam ramai. */
    public long[] perJam(LocalDate dari, LocalDate sampai) {
        long[] jam = new long[24];
        db.daftar("""
                SELECT CAST(substr(waktu,12,2) AS INTEGER), COUNT(*) FROM transaksi
                WHERE status='LUNAS' AND waktu >= ? AND waktu < ? GROUP BY 1""",
                rs -> { jam[rs.getInt(1)] = rs.getLong(2); return null; },
                Waktu.awal(dari), Waktu.akhir(sampai));
        return jam;
    }

    public List<Terlaris> terlaris(LocalDate dari, LocalDate sampai, int batas) {
        return db.daftar("""
                SELECT i.nama, SUM(i.qty), SUM(i.subtotal), SUM(i.subtotal - i.harga_beli * i.qty)
                FROM transaksi_item i JOIN transaksi t ON t.id = i.transaksi_id
                WHERE t.status='LUNAS' AND t.waktu >= ? AND t.waktu < ?
                GROUP BY i.produk_id ORDER BY 2 DESC, 3 DESC LIMIT ?""",
                rs -> new Terlaris(rs.getString(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)),
                Waktu.awal(dari), Waktu.akhir(sampai), batas);
    }

    public Map<String, Long> perMetode(LocalDate dari, LocalDate sampai) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (String m : TransaksiService.METODE) out.put(m, 0L);
        db.daftar("SELECT metode, SUM(total) FROM transaksi WHERE status='LUNAS' AND waktu >= ? AND waktu < ? GROUP BY 1",
                rs -> { out.put(rs.getString(1), rs.getLong(2)); return null; },
                Waktu.awal(dari), Waktu.akhir(sampai));
        return out;
    }

    /** Baris detail penjualan per item untuk ekspor CSV. */
    public List<List<Object>> detailPenjualan(LocalDate dari, LocalDate sampai) {
        List<List<Object>> out = new ArrayList<>();
        db.daftar("""
                SELECT t.nomor, t.waktu, u.nama, t.metode, i.nama, i.qty, i.harga, i.subtotal, i.subtotal - i.harga_beli*i.qty
                FROM transaksi_item i JOIN transaksi t ON t.id=i.transaksi_id JOIN pengguna u ON u.id=t.kasir_id
                WHERE t.status='LUNAS' AND t.waktu >= ? AND t.waktu < ? ORDER BY t.waktu, i.id""",
                rs -> out.add(List.of(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getLong(6), rs.getLong(7), rs.getLong(8), rs.getLong(9))),
                Waktu.awal(dari), Waktu.akhir(sampai));
        return out;
    }
}
