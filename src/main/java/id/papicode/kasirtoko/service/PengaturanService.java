package id.papicode.kasirtoko.service;

import id.papicode.kasirtoko.db.Database;
import id.papicode.kasirtoko.model.Pengguna;

import java.util.LinkedHashMap;
import java.util.Map;

/** Identitas toko untuk header struk dan tampilan. Disimpan di tabel pengaturan (kunci-nilai). */
public class PengaturanService {

    public static final Map<String, String> BAWAAN = new LinkedHashMap<>();

    static {
        BAWAAN.put("nama_toko", "Toko Sumber Rejeki");
        BAWAAN.put("alamat", "Jl. Kaliurang Km 5 No. 12, Sleman");
        BAWAAN.put("telepon", "0274-555-123");
        BAWAAN.put("catatan_struk", "Terima kasih, selamat belanja kembali");
        BAWAAN.put("lebar_struk", "32");
    }

    private final Database db;

    public PengaturanService(Database db) { this.db = db; }

    public String get(String kunci) {
        String v = db.satu("SELECT nilai FROM pengaturan WHERE kunci=?", rs -> rs.getString(1), kunci);
        return v != null ? v : BAWAAN.getOrDefault(kunci, "");
    }

    public void simpan(Pengguna aktor, Map<String, String> nilai) {
        AuthService.wajibAdmin(aktor);
        for (Map.Entry<String, String> e : nilai.entrySet()) {
            if (!BAWAAN.containsKey(e.getKey())) throw new Gagal("Pengaturan tidak dikenal: " + e.getKey());
            String v = e.getValue() == null ? "" : e.getValue().trim();
            if (v.length() > 120) throw new Gagal("Isian terlalu panjang (maks 120 karakter).");
            if (e.getKey().equals("nama_toko") && v.isEmpty()) throw new Gagal("Nama toko wajib diisi.");
            if (e.getKey().equals("lebar_struk") && !v.equals("32") && !v.equals("48")) throw new Gagal("Lebar struk 32 (58mm) atau 48 (80mm).");
        }
        db.tx(c -> {
            for (Map.Entry<String, String> e : nilai.entrySet()) {
                Database.ubah(c, "INSERT INTO pengaturan(kunci,nilai) VALUES(?,?) ON CONFLICT(kunci) DO UPDATE SET nilai=excluded.nilai",
                        e.getKey(), e.getValue() == null ? "" : e.getValue().trim());
            }
            return null;
        });
    }
}
