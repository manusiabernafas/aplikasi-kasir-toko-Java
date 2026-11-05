package id.papicode.kasirtoko.db;

import id.papicode.kasirtoko.util.Password;
import id.papicode.kasirtoko.util.Waktu;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Data contoh toko kelontong/minimarket: 50 produk, 3 pengguna, dan penjualan 30 hari terakhir
 * mengikuti tanggal saat ini, supaya laporan dan grafik langsung terisi.
 */
public final class DataContoh {
    private DataContoh() { }

    // kategori | barcode | nama | satuan | harga beli | harga jual | bobot laku | stok min
    private static final String[] PRODUK = {
        "Sembako|8992696404441|Beras Rojolele 5 kg|karung|71000|78000|3|5",
        "Sembako|8992628020152|Minyak Goreng Bimoli 2 L|pouch|35000|38500|5|6",
        "Sembako|8993093665124|Gula Pasir Gulaku 1 kg|bks|16800|18500|5|8",
        "Sembako|2000000000015|Telur Ayam Negeri 1 kg|kg|26500|29000|6|5",
        "Sembako|8992736201016|Tepung Segitiga Biru 1 kg|bks|12300|14000|2|5",
        "Sembako|8992770011010|Garam Refina 250 g|bks|3200|4000|2|5",
        "Makanan|089686010947|Indomie Goreng|bks|2900|3500|14|40",
        "Makanan|089686010015|Indomie Soto Mie|bks|2750|3300|8|30",
        "Makanan|8998866200301|Mie Sedaap Goreng|bks|2800|3400|8|30",
        "Makanan|8992775311010|Sarden ABC Saus Tomat 155 g|kaleng|9800|11500|2|6",
        "Makanan|8996001600153|Sari Roti Tawar Kupas|bks|14000|16000|3|4",
        "Minuman|8886008101053|Aqua Botol 600 ml|btl|3000|4000|12|24",
        "Minuman|8886008101091|Aqua Botol 1500 ml|btl|5600|7000|5|12",
        "Minuman|8996006855046|Teh Botol Sosro 450 ml|btl|4800|6000|7|12",
        "Minuman|8992761002015|Coca-Cola 390 ml|btl|5200|6500|4|12",
        "Minuman|8997035563414|Pocari Sweat 500 ml|btl|7000|8500|3|8",
        "Minuman|8886001038011|Kopi Kapal Api Mix|sachet|1400|1700|9|30",
        "Minuman|8998666001184|Good Day Cappuccino|sachet|1600|2000|7|30",
        "Minuman|8998009010231|Susu Ultra Coklat 250 ml|kotak|5800|7000|5|12",
        "Minuman|8996001410202|Teh Pucuk Harum 350 ml|btl|3100|4000|9|24",
        "Minuman|8996001600269|Le Minerale 600 ml|btl|3000|4000|8|24",
        "Snack|089686590036|Chitato Sapi Panggang 68 g|bks|9500|11500|4|8",
        "Snack|8998866602204|Qtela Keripik Tempe 55 g|bks|7900|9500|3|8",
        "Snack|7622300489434|Oreo Vanilla 133 g|bks|8800|10500|4|8",
        "Snack|8991102380120|Beng-Beng|pcs|2000|2500|8|24",
        "Snack|8991001101028|Tango Wafer Coklat 130 g|bks|6200|7500|3|8",
        "Snack|8991001780124|SilverQueen Almond 58 g|bks|13000|15500|2|6",
        "Snack|8886013310115|Taro Net Seaweed 65 g|bks|7400|9000|3|8",
        "Bumbu Dapur|8999999047368|Kecap Manis Bango 220 ml|pouch|10800|12500|4|8",
        "Bumbu Dapur|8992753102049|Saus Sambal ABC 335 ml|btl|12500|14500|2|6",
        "Bumbu Dapur|8999999008338|Masako Ayam 9 g|sachet|400|500|6|40",
        "Bumbu Dapur|8999999034146|Royco Kaldu Sapi 9 g|sachet|400|500|5|40",
        "Kebersihan|8999999045036|Rinso Anti Noda 770 g|bks|23500|26500|3|6",
        "Kebersihan|8999999036454|Sunlight Jeruk Nipis 755 ml|pouch|15200|17500|4|6",
        "Kebersihan|8998866606127|Super Pell Lemon 770 ml|pouch|12500|14500|2|6",
        "Kebersihan|8998866203124|So Klin Pewangi 900 ml|pouch|12800|15000|2|6",
        "Kebersihan|8998899013039|Baygon Aerosol 600 ml|kaleng|37500|42000|1|3",
        "Perawatan Diri|8999999002640|Lifebuoy Sabun Batang 85 g|pcs|3700|4500|5|12",
        "Perawatan Diri|8999999706180|Pepsodent 190 g|tube|13200|15500|3|6",
        "Perawatan Diri|8999999046897|Sunsilk Hitam Berkilau 170 ml|btl|21000|24000|2|4",
        "Perawatan Diri|8999999524180|Clear Shampoo Sachet|sachet|750|1000|6|36",
        "Perawatan Diri|8999999043421|Rexona Roll On 45 ml|btl|17800|20500|1|4",
        "Perawatan Diri|8993053121019|Tisu Paseo 250 lembar|bks|14500|17000|2|6",
        "Perawatan Diri|8993189270421|MamyPoko Pants M 20|bks|59000|66000|1|3",
        "ATK & Lainnya|8991389220016|Buku Tulis Sidu 38 Lembar|pcs|3600|4500|3|10",
        "ATK & Lainnya|8991906101011|Pulpen Standard AE7 Hitam|pcs|1800|2500|3|12",
        "ATK & Lainnya|8993033000037|Baterai ABC AA isi 2|pak|5700|7000|1|6",
        "ATK & Lainnya|8991038775416|Korek Api Tokai|pcs|2200|3000|3|10",
        "ATK & Lainnya|8995201800172|Lakban Bening 2 inch|roll|9000|11000|1|4",
        "ATK & Lainnya|8998838680025|Kantong Plastik Kresek 1 pak|pak|8000|10000|2|4",
    };

    public static boolean kosong(Database db) {
        return db.angka("SELECT COUNT(*) FROM produk") == 0 && db.angka("SELECT COUNT(*) FROM transaksi") == 0;
    }

    /** Isi data contoh. Hanya berjalan bila belum ada produk & transaksi. */
    public static void isi(Database db, Clock jam) {
        if (!kosong(db)) throw new IllegalStateException("Data contoh hanya bisa diisi pada database kosong.");
        Random r = new Random(20250817L);
        LocalDateTime sekarang = LocalDateTime.now(jam);
        db.tx(c -> {
            String dibuat = Waktu.db(sekarang.minusDays(40));
            if (Database.angka(c, "SELECT COUNT(*) FROM pengguna WHERE username='admin'") == 0) {
                Database.ubah(c, "INSERT INTO pengguna(username,nama,peran,hash,dibuat) VALUES(?,?,?,?,?)",
                        "admin", "Sri Wahyuni", "ADMIN", Password.hash("admin123"), dibuat);
            } else {
                Database.ubah(c, "UPDATE pengguna SET nama='Sri Wahyuni' WHERE username='admin' AND nama='Pemilik Toko'");
            }
            long adminId = Database.angka(c, "SELECT id FROM pengguna WHERE username='admin'");
            long[] kasir = {
                pengguna(c, "dewi", "Dewi Lestari", dibuat),
                pengguna(c, "rizky", "Rizky Pratama", dibuat)
            };

            Map<String, Long> kat = new LinkedHashMap<>();
            List<long[]> produk = new ArrayList<>(); // id, beli, jual, bobot
            List<String> namaProduk = new ArrayList<>();
            Map<Long, Integer> stok = new HashMap<>();
            for (String baris : PRODUK) {
                String[] f = baris.split("\\|");
                long kid = kat.computeIfAbsent(f[0], n -> {
                    try { return Database.sisip(c, "INSERT INTO kategori(nama) VALUES(?)", n); }
                    catch (SQLException e) { throw new Database.DbException(e); }
                });
                int bobot = Integer.parseInt(f[6]);
                int awal = 60 + bobot * 45;
                long id = Database.sisip(c, """
                        INSERT INTO produk(barcode,nama,kategori_id,satuan,harga_beli,harga_jual,stok,stok_min)
                        VALUES(?,?,?,?,?,?,?,?)""", f[1], f[2], kid, f[3], Long.parseLong(f[4]), Long.parseLong(f[5]), awal, Integer.parseInt(f[7]));
                Database.ubah(c, "INSERT INTO mutasi_stok(produk_id,waktu,jenis,qty,stok_akhir,keterangan,pengguna_id) VALUES(?,?,?,?,?,?,?)",
                        id, Waktu.db(sekarang.minusDays(31).withHour(8).withMinute(0).withSecond(0)), "AWAL", awal, awal, "Stok awal", adminId);
                produk.add(new long[]{id, Long.parseLong(f[4]), Long.parseLong(f[5]), bobot});
                namaProduk.add(f[2]);
                stok.put(id, awal);
            }
            int totalBobot = produk.stream().mapToInt(p -> (int) p[3]).sum();

            // jam buka 07-21, ramai pagi dan sore
            int[] bobotJam = {0, 0, 0, 0, 0, 0, 0, 6, 8, 5, 4, 4, 5, 4, 3, 4, 6, 8, 9, 8, 6, 3, 0, 0};
            int totalJam = Arrays.stream(bobotJam).sum();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyMMdd");

            for (int hari = 29; hari >= 0; hari--) {
                LocalDate tgl = sekarang.toLocalDate().minusDays(hari);
                boolean akhirPekan = tgl.getDayOfWeek().getValue() >= 6;
                // restok mingguan setiap Senin pagi untuk barang yang mulai menipis
                if (tgl.getDayOfWeek().getValue() == 1 && hari > 2) {
                    for (long[] p : produk) {
                        int s = stok.get(p[0]);
                        if (s < 40 + p[3] * 15) {
                            int tambah = (int) (p[3] * 40);
                            stok.put(p[0], s + tambah);
                            Database.ubah(c, "INSERT INTO mutasi_stok(produk_id,waktu,jenis,qty,stok_akhir,keterangan,pengguna_id) VALUES(?,?,?,?,?,?,?)",
                                    p[0], Waktu.db(tgl.atTime(6, 45)), "MASUK", tambah, s + tambah, "Kiriman sales mingguan", adminId);
                        }
                    }
                }
                int n = 32 + r.nextInt(18) + (akhirPekan ? 14 : 0);
                List<LocalDateTime> waktu = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    int jam1 = pilih(r, bobotJam, totalJam);
                    LocalDateTime w = tgl.atTime(jam1, r.nextInt(60), r.nextInt(60));
                    if (hari == 0 && w.isAfter(sekarang)) continue;
                    waktu.add(w);
                }
                Collections.sort(waktu);
                int urut = 0;
                for (LocalDateTime w : waktu) {
                    int baris = 1 + (r.nextDouble() < 0.45 ? 0 : r.nextInt(5));
                    Map<Integer, Integer> isi = new LinkedHashMap<>();
                    for (int b = 0; b < baris; b++) {
                        int idx = pilihProduk(r, produk, totalBobot);
                        int q = r.nextDouble() < 0.7 ? 1 : 1 + r.nextInt(r.nextDouble() < 0.2 ? 6 : 3);
                        isi.merge(idx, q, Integer::sum);
                    }
                    long subtotal = 0, modal = 0;
                    List<int[]> sah = new ArrayList<>();
                    for (Map.Entry<Integer, Integer> e : isi.entrySet()) {
                        long[] p = produk.get(e.getKey());
                        int sisa = stok.get(p[0]);
                        int q = Math.min(e.getValue(), sisa);
                        if (q <= 0) continue;
                        stok.put(p[0], sisa - q);
                        subtotal += p[2] * q;
                        modal += p[1] * q;
                        sah.add(new int[]{e.getKey(), q});
                    }
                    if (sah.isEmpty()) continue;
                    long diskon = subtotal >= 150_000 && r.nextDouble() < 0.35 ? (subtotal / 100 * 2 / 500) * 500 : 0;
                    long total = subtotal - diskon;
                    double m = r.nextDouble();
                    String metode = m < 0.68 ? "TUNAI" : m < 0.92 ? "QRIS" : "DEBIT";
                    long bayar = metode.equals("TUNAI") ? uangPas(r, total) : total;
                    String nomor = "TK-" + tgl.format(fmt) + "-" + String.format("%04d", ++urut);
                    long tid = Database.sisip(c, """
                            INSERT INTO transaksi(nomor,waktu,kasir_id,subtotal,diskon,total,laba,metode,bayar,kembali,status)
                            VALUES(?,?,?,?,?,?,?,?,?,?,'LUNAS')""",
                            nomor, Waktu.db(w), kasir[w.getHour() < 14 ? 0 : 1], subtotal, diskon, total, total - modal,
                            metode, bayar, bayar - total);
                    for (int[] s : sah) {
                        long[] p = produk.get(s[0]);
                        Database.ubah(c, "INSERT INTO transaksi_item(transaksi_id,produk_id,nama,harga,harga_beli,qty,subtotal) VALUES(?,?,?,?,?,?,?)",
                                tid, p[0], namaProduk.get(s[0]), p[2], p[1], s[1], p[2] * s[1]);
                        Database.ubah(c, "INSERT INTO mutasi_stok(produk_id,waktu,jenis,qty,stok_akhir,keterangan,pengguna_id) VALUES(?,?,?,?,?,?,?)",
                                p[0], Waktu.db(w), "JUAL", -s[1], stok.get(p[0]), nomor, kasir[w.getHour() < 14 ? 0 : 1]);
                    }
                }
            }
            // beberapa barang dibuat menipis supaya peringatan stok terlihat
            int[] menipis = {3, 10, 26, 36};
            int[] sisaMenipis = {4, 2, 3, 1};
            for (int i = 0; i < menipis.length; i++) {
                long pid = produk.get(menipis[i])[0];
                int selisih = sisaMenipis[i] - stok.get(pid);
                stok.put(pid, sisaMenipis[i]);
                Database.ubah(c, "INSERT INTO mutasi_stok(produk_id,waktu,jenis,qty,stok_akhir,keterangan,pengguna_id) VALUES(?,?,?,?,?,?,?)",
                        pid, Waktu.db(sekarang.minusMinutes(30)), "KOREKSI", selisih, sisaMenipis[i], "Opname: sisa di rak", adminId);
            }
            for (Map.Entry<Long, Integer> e : stok.entrySet()) {
                Database.ubah(c, "UPDATE produk SET stok=? WHERE id=?", e.getValue(), e.getKey());
            }
            return null;
        });
    }

    private static long pengguna(Connection c, String u, String nama, String dibuat) throws SQLException {
        Long ada = Database.satu(c, "SELECT id FROM pengguna WHERE username=?", rs -> rs.getLong(1), u);
        if (ada != null) return ada;
        return Database.sisip(c, "INSERT INTO pengguna(username,nama,peran,hash,dibuat) VALUES(?,?,?,?,?)",
                u, nama, "KASIR", Password.hash("kasir123"), dibuat);
    }

    private static int pilih(Random r, int[] bobot, int total) {
        int x = r.nextInt(total);
        for (int i = 0; i < bobot.length; i++) { x -= bobot[i]; if (x < 0) return i; }
        return bobot.length - 1;
    }

    private static int pilihProduk(Random r, List<long[]> produk, int total) {
        int x = r.nextInt(total);
        for (int i = 0; i < produk.size(); i++) { x -= (int) produk.get(i)[3]; if (x < 0) return i; }
        return produk.size() - 1;
    }

    /** Pembeli tunai biasanya membayar dengan pecahan bulat. */
    private static long uangPas(Random r, long total) {
        long[] pecahan = {2000, 5000, 10000, 20000, 50000, 100000};
        if (r.nextDouble() < 0.25) return total;
        for (long p : pecahan) {
            if (p >= total) return p;
        }
        return ((total + 49_999) / 50_000) * 50_000;
    }
}
