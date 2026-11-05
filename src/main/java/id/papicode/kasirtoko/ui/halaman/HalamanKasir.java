package id.papicode.kasirtoko.ui.halaman;

import id.papicode.kasirtoko.Konteks;
import id.papicode.kasirtoko.model.BarisBeli;
import id.papicode.kasirtoko.model.Kategori;
import id.papicode.kasirtoko.model.Produk;
import id.papicode.kasirtoko.model.Transaksi;
import id.papicode.kasirtoko.service.Gagal;
import id.papicode.kasirtoko.service.LaporanService;
import id.papicode.kasirtoko.ui.*;
import id.papicode.kasirtoko.util.Rupiah;
import id.papicode.kasirtoko.util.Waktu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Layar kasir (POS): cari/scan produk di kiri, keranjang dan pembayaran di kanan. */
public class HalamanKasir extends JPanel implements MainFrame.Halaman {

    private final Konteks k;
    private final MainFrame frame;

    private final JTextField cari = Ui.cari("Scan barcode atau ketik nama produk  (F2)");
    private final JPanel chip = Ui.transparan(new Ui.AlirBungkus(8, 4));
    private final GridAlir grid = new GridAlir(178, 124, 12);
    private final JLabel infoHari = Ui.teks("", 13f, Tema.TEKS_2);
    private Long kategoriAktif;
    private List<Produk> semua = new ArrayList<>();

    // keranjang: urutan sesuai waktu ditambahkan
    private final Map<Long, Item> keranjang = new LinkedHashMap<>();
    private final JPanel daftarItem = new JPanel();
    private final JLabel jumlahItem = Ui.lencana("0 item", Tema.HUTAN_MUDA, Tema.HUTAN);
    private final JLabel lSubtotal = Ui.angka("Rp0", 14f, Tema.TEKS);
    private final JTextField fDiskon = Ui.field("0 atau 5%");
    private final JLabel lDiskon = Ui.angka("-Rp0", 14f, Tema.TEKS_2);
    private final JLabel lTotal = Ui.angka("Rp0", 30f, Tema.HUTAN);
    private final Ui.Tombol bayar = Ui.tombol("Bayar  (F9)", "wallet", Ui.Jenis.UTAMA);

    static class Item {
        Produk p;
        int qty;
        Item(Produk p, int qty) { this.p = p; this.qty = qty; }
    }

    public HalamanKasir(Konteks k, MainFrame frame) {
        super(new BorderLayout(22, 0));
        this.k = k;
        this.frame = frame;
        MainFrame.padding(this);

        add(kolomProduk(), BorderLayout.CENTER);
        add(kolomKeranjang(), BorderLayout.EAST);
        pintasan();
    }

    // ---------------- kiri: produk ----------------

    private JPanel kolomProduk() {
        JPanel p = Ui.transparan(new BorderLayout(0, 14));
        JPanel atas = Ui.transparan(new BorderLayout(0, 14));
        JPanel judul = Ui.transparan(new BorderLayout());
        JPanel kiri = Ui.transparan(new BorderLayout(0, 4));
        kiri.add(Ui.judul("Kasir", 26f), BorderLayout.NORTH);
        kiri.add(Ui.teks(Waktu.HARI.format(LocalDate.now(k.jam)), 14f, Tema.TEKS_2), BorderLayout.CENTER);
        judul.add(kiri, BorderLayout.WEST);
        infoHari.setIcon(Ikon.of("trending", 16, Tema.HUTAN));
        infoHari.setIconTextGap(8);
        judul.add(infoHari, BorderLayout.EAST);
        atas.add(judul, BorderLayout.NORTH);

        cari.setFont(Tema.reg(15.5f));
        cari.setPreferredSize(new Dimension(100, 48));
        cari.putClientProperty("JTextField.leadingIcon", Ikon.of("barcode", 20, Tema.HUTAN));
        cari.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { saring(); }
            public void removeUpdate(DocumentEvent e) { saring(); }
            public void changedUpdate(DocumentEvent e) { saring(); }
        });
        cari.addActionListener(e -> enterCari());
        atas.add(cari, BorderLayout.CENTER);
        atas.add(chip, BorderLayout.SOUTH);
        p.add(atas, BorderLayout.NORTH);

        grid.setBorder(new EmptyBorder(2, 0, 12, 4));
        JScrollPane sp = new JScrollPane(grid);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(24);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private void isiChip(List<Kategori> kat) {
        chip.removeAll();
        chip.add(buatChip("Semua", null));
        for (Kategori c : kat) chip.add(buatChip(c.nama(), c.id()));
        chip.revalidate();
        chip.repaint();
    }

    private JComponent buatChip(String nama, Long id) {
        boolean aktif = (id == null && kategoriAktif == null) || (id != null && id.equals(kategoriAktif));
        JLabel l = Ui.lencana(nama, aktif ? Tema.HUTAN : Tema.KARTU, aktif ? Color.WHITE : Tema.TEKS);
        l.setFont(Tema.semi(13f));
        l.setBorder(new EmptyBorder(7, 14, 7, 14));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                kategoriAktif = id;
                isiChip(k.produk.kategori());
                saring();
            }
        });
        return l;
    }

    private void saring() {
        String q = cari.getText().trim().toLowerCase();
        int bintang = q.indexOf('*');
        if (bintang > 0 && q.substring(0, bintang).matches("\\d+")) q = q.substring(bintang + 1);
        grid.removeAll();
        int n = 0;
        for (Produk p : semua) {
            if (kategoriAktif != null && !kategoriAktif.equals(p.kategoriId())) continue;
            if (!q.isEmpty() && !p.nama().toLowerCase().contains(q) && !(p.barcode() != null && p.barcode().equals(q))) continue;
            grid.add(new KartuProduk(p));
            if (++n >= 300) break;
        }
        if (n == 0) {
            JLabel kosong = Ui.teks("Produk tidak ditemukan.", 14f, Tema.TEKS_2);
            grid.add(kosong);
        }
        grid.revalidate();
        grid.repaint();
    }

    /** Enter di kolom cari: barcode persis langsung masuk keranjang; "3*kode" = jumlah 3. */
    private void enterCari() {
        String t = cari.getText().trim();
        if (t.isEmpty()) {
            if (!keranjang.isEmpty()) bukaBayar();
            return;
        }
        int qty = 1;
        int bintang = t.indexOf('*');
        if (bintang > 0 && t.substring(0, bintang).matches("\\d{1,4}")) {
            qty = Integer.parseInt(t.substring(0, bintang));
            t = t.substring(bintang + 1).trim();
        }
        Produk p = k.produk.byBarcode(t);
        if (p == null) {
            List<Produk> hasil = new ArrayList<>();
            for (Component c : grid.getComponents()) if (c instanceof KartuProduk kp) hasil.add(kp.p);
            if (hasil.size() == 1) p = hasil.get(0);
        }
        if (p == null) {
            Toolkit.getDefaultToolkit().beep();
            frame.kabar("Barcode/nama \"" + t + "\" tidak ditemukan");
            cari.selectAll();
            return;
        }
        tambahKeKeranjang(p, qty);
        cari.setText("");
    }

    class KartuProduk extends Ui.Kartu {
        final Produk p;
        private boolean hover;

        KartuProduk(Produk p) {
            super(new BorderLayout(0, 4));
            this.p = p;
            setBorder(new EmptyBorder(12, 14, 12, 14));
            boolean habis = p.stok() <= 0;
            JLabel kat = new JLabel(p.kategori() == null ? "Tanpa kategori" : p.kategori().toUpperCase());
            kat.setFont(Tema.semi(10.5f));
            kat.setForeground(Tema.KAYU);
            JLabel nama = new JLabel("<html><div style='line-height:1.1'>" + esc(p.nama()) + "</div></html>");
            nama.setFont(Tema.semi(14f));
            nama.setForeground(habis ? Tema.TEKS_2 : Tema.TEKS);
            nama.setVerticalAlignment(SwingConstants.TOP);
            JPanel atas = Ui.transparan(new BorderLayout(0, 4));
            atas.add(kat, BorderLayout.NORTH);
            atas.add(nama, BorderLayout.CENTER);
            add(atas, BorderLayout.CENTER);

            JPanel bawah = Ui.transparan(new BorderLayout());
            bawah.add(Ui.angka(Rupiah.format(p.hargaJual()), 15f, habis ? Tema.TEKS_2 : Tema.HUTAN), BorderLayout.WEST);
            String st = habis ? "Habis" : p.menipis() ? "Sisa " + p.stok() : p.stok() + " " + p.satuan();
            JLabel stok = habis ? Ui.lencana(st, Tema.MERAH_MUDA, Tema.MERAH)
                    : p.menipis() ? Ui.lencana(st, Tema.KUNING_MUDA, new Color(0x8A5F0B))
                    : Ui.teks(st, 12f, Tema.TEKS_2);
            bawah.add(stok, BorderLayout.EAST);
            add(bawah, BorderLayout.SOUTH);
            setCursor(Cursor.getPredefinedCursor(habis ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
            setToolTipText(p.barcode() == null ? null : "Barcode " + p.barcode());
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { if (!habis) tambahKeKeranjang(p, 1); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; setGaris(Tema.HUTAN); }
                @Override public void mouseExited(MouseEvent e) { hover = false; setGaris(Tema.GARIS); }
            });
        }
    }

    // ---------------- kanan: keranjang ----------------

    private JPanel kolomKeranjang() {
        Ui.Kartu k1 = new Ui.Kartu(new BorderLayout());
        k1.setPreferredSize(new Dimension(410, 0));

        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.setBorder(new EmptyBorder(18, 20, 14, 16));
        JPanel kj = Ui.transparan(new FlowLayout(FlowLayout.LEFT, 10, 0));
        JLabel ikon = new JLabel(Ikon.of("cart", 20, Tema.HUTAN));
        kj.add(ikon);
        kj.add(Ui.judul("Keranjang", 18f));
        kj.add(jumlahItem);
        kepala.add(kj, BorderLayout.WEST);
        Ui.Tombol kosongkan = Ui.ikonSaja("trash", "Kosongkan keranjang", Ui.Jenis.HANTU);
        kosongkan.addActionListener(e -> {
            if (!keranjang.isEmpty() && Kotak.konfirmasi(this, "Kosongkan keranjang?", "Semua barang di keranjang akan dihapus.", "Kosongkan", true)) {
                keranjang.clear();
                gambarKeranjang();
            }
        });
        kepala.add(kosongkan, BorderLayout.EAST);
        k1.add(kepala, BorderLayout.NORTH);

        daftarItem.setLayout(new BoxLayout(daftarItem, BoxLayout.Y_AXIS));
        daftarItem.setOpaque(false);
        JPanel bungkus = Ui.transparan(new BorderLayout());
        bungkus.add(daftarItem, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(bungkus);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(20);
        k1.add(sp, BorderLayout.CENTER);

        // ringkasan
        JPanel bawah = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Tema.GARIS);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(14, 20, 18, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.WEST; c.weightx = 1; c.insets = new Insets(3, 0, 3, 0);
        bawah.add(Ui.teks("Subtotal", 14f, Tema.TEKS_2), c);
        c.gridx = 1; c.anchor = GridBagConstraints.EAST;
        bawah.add(lSubtotal, c);

        c.gridy++; c.gridx = 0; c.anchor = GridBagConstraints.WEST;
        JPanel dsk = Ui.transparan(new BorderLayout(10, 0));
        dsk.add(Ui.teks("Diskon", 14f, Tema.TEKS_2), BorderLayout.WEST);
        fDiskon.setColumns(7);
        fDiskon.setFont(Tema.mono(13f));
        fDiskon.setToolTipText("Nominal (5000) atau persen (5%). Pintasan F4");
        fDiskon.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { hitung(); }
            public void removeUpdate(DocumentEvent e) { hitung(); }
            public void changedUpdate(DocumentEvent e) { hitung(); }
        });
        dsk.add(fDiskon, BorderLayout.CENTER);
        bawah.add(dsk, c);
        c.gridx = 1; c.anchor = GridBagConstraints.EAST;
        bawah.add(lDiskon, c);

        c.gridy++; c.gridx = 0; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(12, 0, 2, 0);
        JLabel tl = Ui.judul("Total", 16f);
        bawah.add(tl, c);
        c.gridx = 1; c.anchor = GridBagConstraints.EAST;
        bawah.add(lTotal, c);

        c.gridy++; c.gridx = 0; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(14, 0, 0, 0);
        bayar.setFont(Tema.bold(16f));
        bayar.setBorder(new EmptyBorder(14, 16, 14, 16));
        bayar.addActionListener(e -> bukaBayar());
        bawah.add(bayar, c);
        k1.add(bawah, BorderLayout.SOUTH);
        return k1;
    }

    private void tambahKeKeranjang(Produk p, int qty) {
        Item it = keranjang.get(p.id());
        int baru = (it == null ? 0 : it.qty) + qty;
        if (baru > p.stok()) {
            Toolkit.getDefaultToolkit().beep();
            frame.kabar("Stok " + p.nama() + " tinggal " + p.stok());
            return;
        }
        if (it == null) keranjang.put(p.id(), new Item(p, qty));
        else it.qty = baru;
        gambarKeranjang();
    }

    private void gambarKeranjang() {
        daftarItem.removeAll();
        if (keranjang.isEmpty()) {
            JPanel kosong = Ui.transparan(new BorderLayout(0, 10));
            kosong.setBorder(new EmptyBorder(60, 20, 20, 20));
            JLabel ik = new JLabel(Ikon.of("barcode", 40, new Color(0xC9C2B2), 1.5f));
            ik.setHorizontalAlignment(SwingConstants.CENTER);
            kosong.add(ik, BorderLayout.NORTH);
            JLabel t = Ui.teks("<html><center>Keranjang kosong.<br>Scan barcode atau klik produk.</center></html>", 13.5f, Tema.TEKS_2);
            t.setHorizontalAlignment(SwingConstants.CENTER);
            kosong.add(t, BorderLayout.CENTER);
            daftarItem.add(kosong);
        }
        for (Item it : keranjang.values()) daftarItem.add(new BarisItem(it));
        daftarItem.revalidate();
        daftarItem.repaint();
        hitung();
    }

    class BarisItem extends JPanel {
        BarisItem(Item it) {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xEFEBE2)),
                    new EmptyBorder(10, 20, 10, 14)));
            JPanel teks = Ui.transparan(new GridLayout(2, 1, 0, 2));
            JLabel nama = new JLabel(it.p.nama());
            nama.setFont(Tema.semi(13.5f));
            nama.setForeground(Tema.TEKS);
            teks.add(nama);
            JLabel harga = Ui.teks(Rupiah.format(it.p.hargaJual()) + " / " + it.p.satuan(), 12f, Tema.TEKS_2);
            teks.add(harga);
            add(teks, BorderLayout.CENTER);

            JPanel kanan = Ui.transparan(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            Ui.Tombol min = Ui.ikonSaja("minus", "Kurangi", Ui.Jenis.GARIS);
            JLabel q = Ui.angka(String.valueOf(it.qty), 14f, Tema.TEKS);
            q.setHorizontalAlignment(SwingConstants.CENTER);
            q.setPreferredSize(new Dimension(34, 30));
            Ui.Tombol plus = Ui.ikonSaja("plus", "Tambah", Ui.Jenis.GARIS);
            min.setBorder(new EmptyBorder(5, 5, 5, 5));
            plus.setBorder(new EmptyBorder(5, 5, 5, 5));
            min.addActionListener(e -> {
                if (it.qty <= 1) keranjang.remove(it.p.id()); else it.qty--;
                gambarKeranjang();
            });
            plus.addActionListener(e -> tambahKeKeranjang(it.p, 1));
            q.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            q.setToolTipText("Klik untuk ubah jumlah");
            q.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { ubahJumlah(it); }
            });
            JLabel sub = Ui.angka(Rupiah.ribuan(it.p.hargaJual() * it.qty), 13.5f, Tema.TEKS);
            sub.setHorizontalAlignment(SwingConstants.RIGHT);
            sub.setPreferredSize(new Dimension(74, 30));
            kanan.add(min);
            kanan.add(q);
            kanan.add(plus);
            kanan.add(sub);
            add(kanan, BorderLayout.EAST);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        }
    }

    private void ubahJumlah(Item it) {
        String s = Kotak.input(this, "Ubah jumlah", it.p.nama() + " (stok " + it.p.stok() + ")", String.valueOf(it.qty));
        if (s == null) return;
        try {
            int n = Integer.parseInt(s.trim());
            if (n <= 0) keranjang.remove(it.p.id());
            else if (n > it.p.stok()) { frame.kabar("Stok tinggal " + it.p.stok()); return; }
            else it.qty = n;
            gambarKeranjang();
        } catch (NumberFormatException e) {
            frame.kabar("Jumlah harus angka");
        }
    }

    private long subtotal() {
        long s = 0;
        for (Item it : keranjang.values()) s += it.p.hargaJual() * it.qty;
        return s;
    }

    /** "5%" -> persen dari subtotal (dibulatkan ke 100), angka biasa -> nominal. Nilai salah dianggap 0. */
    long diskon() {
        String t = fDiskon.getText().trim();
        long sub = subtotal();
        try {
            if (t.endsWith("%")) {
                double pct = Double.parseDouble(t.substring(0, t.length() - 1).replace(',', '.'));
                if (pct < 0 || pct > 100) return 0;
                return Math.min(sub, Math.round(sub * pct / 100 / 100.0) * 100);
            }
            return Math.min(sub, Rupiah.parse(t));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private void hitung() {
        long sub = subtotal(), d = diskon();
        int n = keranjang.values().stream().mapToInt(i -> i.qty).sum();
        jumlahItem.setText(n + " item");
        lSubtotal.setText(Rupiah.format(sub));
        lDiskon.setText(d > 0 ? "-" + Rupiah.format(d) : "Rp0");
        lTotal.setText(Rupiah.format(sub - d));
        bayar.setEnabled(!keranjang.isEmpty());
    }

    private void bukaBayar() {
        if (keranjang.isEmpty()) { frame.kabar("Keranjang masih kosong"); return; }
        long total = subtotal() - diskon();
        DialogBayar.Hasil h = DialogBayar.tampil(this, total);
        if (h == null) return;
        List<BarisBeli> baris = new ArrayList<>();
        for (Item it : keranjang.values()) baris.add(new BarisBeli(it.p.id(), it.qty));
        try {
            Transaksi t = k.transaksi.bayar(frame.aktor(), baris, diskon(), h.metode(), h.uang());
            keranjang.clear();
            fDiskon.setText("");
            muat();
            DialogStruk.tampil(this, k, t);
            cari.requestFocusInWindow();
        } catch (Gagal g) {
            Kotak.pesan(this, "Pembayaran gagal", g.getMessage(), true);
            muat(); // stok mungkin berubah
        }
    }

    private void pintasan() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "cari");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0), "diskon");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "bayar");
        am.put("cari", aksi(() -> { cari.requestFocusInWindow(); cari.selectAll(); }));
        am.put("diskon", aksi(() -> { fDiskon.requestFocusInWindow(); fDiskon.selectAll(); }));
        am.put("bayar", aksi(this::bukaBayar));
    }

    private static Action aksi(Runnable r) {
        return new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { r.run(); }
        };
    }

    @Override
    public void muat() {
        semua = k.produk.daftar(null, null, false);
        // segarkan data produk di keranjang (harga/stok bisa berubah), buang yang tidak dijual lagi
        Map<Long, Produk> peta = new LinkedHashMap<>();
        for (Produk p : semua) peta.put(p.id(), p);
        keranjang.values().removeIf(it -> !peta.containsKey(it.p.id()));
        for (Item it : keranjang.values()) {
            it.p = peta.get(it.p.id());
            it.qty = Math.min(it.qty, Math.max(it.p.stok(), 0));
        }
        keranjang.values().removeIf(it -> it.qty <= 0);
        isiChip(k.produk.kategori());
        saring();
        gambarKeranjang();
        LocalDate hariIni = LocalDate.now(k.jam);
        LaporanService.Ringkasan r = k.laporan.ringkasan(hariIni, hariIni);
        infoHari.setText("Hari ini: " + r.transaksi() + " transaksi  ·  " + Rupiah.format(r.omzet()));
    }

    @Override
    public JComponent fokusAwal() { return cari; }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
