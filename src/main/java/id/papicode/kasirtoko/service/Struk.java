package id.papicode.kasirtoko.service;

import id.papicode.kasirtoko.model.ItemTransaksi;
import id.papicode.kasirtoko.model.Transaksi;
import id.papicode.kasirtoko.util.Rupiah;
import id.papicode.kasirtoko.util.Waktu;

import java.util.ArrayList;
import java.util.List;

/** Menyusun struk sebagai baris teks lebar tetap (32 kolom = kertas 58mm, 48 kolom = 80mm). */
public final class Struk {
    private Struk() { }

    public static List<String> susun(Transaksi t, List<ItemTransaksi> item, PengaturanService set) {
        int w = "48".equals(set.get("lebar_struk")) ? 48 : 32;
        List<String> b = new ArrayList<>();
        tengah(b, set.get("nama_toko").toUpperCase(), w);
        for (String s : bungkus(set.get("alamat"), w)) tengah(b, s, w);
        if (!set.get("telepon").isBlank()) tengah(b, "Telp " + set.get("telepon"), w);
        b.add("=".repeat(w));
        b.add(kiriKanan(t.nomor(), Waktu.tampil(t.waktu()), w));
        b.add(kiriKanan("Kasir", t.kasir(), w));
        b.add("-".repeat(w));
        for (ItemTransaksi it : item) {
            for (String s : bungkus(it.nama(), w)) b.add(s);
            b.add(kiriKanan("  " + it.qty() + " x " + Rupiah.ribuan(it.harga()), Rupiah.ribuan(it.subtotal()), w));
        }
        b.add("-".repeat(w));
        b.add(kiriKanan("Subtotal", Rupiah.ribuan(t.subtotal()), w));
        if (t.diskon() > 0) b.add(kiriKanan("Diskon", "-" + Rupiah.ribuan(t.diskon()), w));
        b.add(kiriKanan("TOTAL", Rupiah.format(t.total()), w));
        b.add(kiriKanan(t.metode(), Rupiah.ribuan(t.bayar()), w));
        if ("TUNAI".equals(t.metode())) b.add(kiriKanan("Kembali", Rupiah.ribuan(t.kembali()), w));
        b.add("=".repeat(w));
        if (t.batal()) tengah(b, "*** DIBATALKAN ***", w);
        for (String s : bungkus(set.get("catatan_struk"), w)) tengah(b, s, w);
        return b;
    }

    static void tengah(List<String> b, String s, int w) {
        if (s == null || s.isBlank()) return;
        if (s.length() >= w) { b.add(s.substring(0, w)); return; }
        b.add(" ".repeat((w - s.length()) / 2) + s);
    }

    static String kiriKanan(String kiri, String kanan, int w) {
        int sisa = w - kanan.length() - 1;
        if (kiri.length() > sisa) kiri = kiri.substring(0, Math.max(0, sisa));
        return kiri + " ".repeat(Math.max(1, w - kiri.length() - kanan.length())) + kanan;
    }

    static List<String> bungkus(String s, int w) {
        List<String> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        StringBuilder line = new StringBuilder();
        for (String kata : s.trim().split("\\s+")) {
            while (kata.length() > w) { // kata sangat panjang dipotong
                if (line.length() > 0) { out.add(line.toString()); line.setLength(0); }
                out.add(kata.substring(0, w));
                kata = kata.substring(w);
            }
            if (line.length() + kata.length() + (line.length() > 0 ? 1 : 0) > w) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(kata);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
