package id.papicode.kasirtoko.ui.halaman;

import id.papicode.kasirtoko.Konteks;
import id.papicode.kasirtoko.model.Kategori;
import id.papicode.kasirtoko.model.Produk;
import id.papicode.kasirtoko.service.Gagal;
import id.papicode.kasirtoko.service.ProdukService;
import id.papicode.kasirtoko.ui.*;
import id.papicode.kasirtoko.util.Rupiah;
import id.papicode.kasirtoko.util.Waktu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Daftar produk, tambah/ubah, stok masuk, opname, dan riwayat mutasi stok. */
public class HalamanProduk extends JPanel implements MainFrame.Halaman {

    private final Konteks k;
    private final MainFrame frame;
    private final JTextField cari = Ui.cari("Cari nama atau barcode");
    private final JComboBox<Object> fKategori = new JComboBox<>();
    private final JCheckBox fMenipis = new JCheckBox("Hanya stok menipis");
    private final Model model = new Model();
    private final JTable tabel = new JTable(model);
    private final JLabel sJumlah = Ui.angka("0", 22f, Tema.TEKS);
    private final JLabel sNilai = Ui.angka("Rp0", 22f, Tema.TEKS);
    private final JLabel sMenipis = Ui.angka("0", 22f, Tema.MERAH);
    private boolean memuat;

    public HalamanProduk(Konteks k, MainFrame frame) {
        super(new BorderLayout());
        this.k = k;
        this.frame = frame;
        MainFrame.padding(this);
        boolean admin = frame.pengguna().admin();

        Ui.Tombol tambah = Ui.tombol("Tambah produk", "plus", Ui.Jenis.UTAMA);
        tambah.addActionListener(e -> form(null));
        Ui.Tombol masuk = Ui.tombol("Stok masuk", "download", Ui.Jenis.KAYU);
        masuk.addActionListener(e -> stokMasuk());
        Ui.Tombol kat = Ui.tombol("Kategori", "tag", Ui.Jenis.GARIS);
        kat.addActionListener(e -> kelolaKategori());
        JPanel kepala = admin
                ? MainFrame.kepala("Produk & Stok", "Kelola harga, stok, dan barcode barang dagangan.", kat, masuk, tambah)
                : MainFrame.kepala("Produk & Stok", "Lihat stok dan catat barang masuk dari supplier.", masuk);

        JPanel atas = Ui.transparan(new BorderLayout(0, 16));
        atas.add(kepala, BorderLayout.NORTH);
        JPanel stat = Ui.transparan(new GridLayout(1, 3, 14, 0));
        stat.add(kartuStat("Produk aktif", sJumlah, "package", Tema.HUTAN, Tema.HUTAN_MUDA));
        stat.add(kartuStat(admin ? "Nilai stok (harga beli)" : "Nilai stok (harga jual)", sNilai, "wallet", Tema.KAYU, Tema.KAYU_MUDA));
        stat.add(kartuStat("Stok menipis", sMenipis, "alert", Tema.MERAH, Tema.MERAH_MUDA));
        atas.add(stat, BorderLayout.CENTER);

        JPanel filter = Ui.transparan(new BorderLayout(10, 0));
        cari.setPreferredSize(new Dimension(320, 40));
        cari.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { muatTabel(); }
            public void removeUpdate(DocumentEvent e) { muatTabel(); }
            public void changedUpdate(DocumentEvent e) { muatTabel(); }
        });
        fKategori.addActionListener(e -> { if (!memuat) muatTabel(); });
        fKategori.setPreferredSize(new Dimension(200, 40));
        fMenipis.setOpaque(false);
        fMenipis.addActionListener(e -> muatTabel());
        JPanel kiriFilter = Ui.transparan(new FlowLayout(FlowLayout.LEFT, 10, 0));
        kiriFilter.add(cari);
        kiriFilter.add(fKategori);
        kiriFilter.add(fMenipis);
        filter.add(kiriFilter, BorderLayout.WEST);

        JPanel aksi = Ui.transparan(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        Ui.Tombol riwayat = Ui.ikonSaja("clock", "Riwayat stok", Ui.Jenis.GARIS);
        riwayat.addActionListener(e -> riwayat());
        aksi.add(riwayat);
        if (admin) {
            Ui.Tombol ubah = Ui.ikonSaja("pencil", "Ubah produk", Ui.Jenis.GARIS);
            ubah.addActionListener(e -> { Produk p = terpilih(); if (p != null) form(p); });
            Ui.Tombol opname = Ui.ikonSaja("refresh", "Koreksi stok (opname)", Ui.Jenis.GARIS);
            opname.addActionListener(e -> opname());
            Ui.Tombol hapus = Ui.ikonSaja("trash", "Hapus produk", Ui.Jenis.GARIS);
            hapus.addActionListener(e -> hapus());
            aksi.add(opname);
            aksi.add(ubah);
            aksi.add(hapus);
        }
        filter.add(aksi, BorderLayout.EAST);
        filter.setBorder(new EmptyBorder(18, 0, 12, 0));
        atas.add(filter, BorderLayout.SOUTH);
        add(atas, BorderLayout.NORTH);

        Ui.rapikanTabel(tabel);
        tabel.setAutoCreateRowSorter(true);
        Ui.lebarKolom(tabel, 140, 300, 140, 110, 110, 80, 110);
        Ui.kolomAngka(tabel, 3, 4, 5);
        tabel.getColumnModel().getColumn(6).setCellRenderer(new RendererStatus());
        tabel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Produk p = terpilih();
                    if (p != null && admin) form(p); else if (p != null) riwayat();
                }
            }
        });
        Ui.Kartu wadah = new Ui.Kartu(new BorderLayout());
        wadah.setBorder(new EmptyBorder(6, 6, 6, 6));
        wadah.add(Ui.gulir(tabel));
        add(wadah, BorderLayout.CENTER);
    }

    static JPanel kartuStat(String label, JLabel nilai, String ikon, Color warna, Color latar) {
        Ui.Kartu c = new Ui.Kartu(new BorderLayout(14, 0));
        c.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel ik = new JLabel(Ikon.of(ikon, 22, warna)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(latar);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        ik.setPreferredSize(new Dimension(46, 46));
        c.add(ik, BorderLayout.WEST);
        JPanel t = Ui.transparan(new GridLayout(2, 1, 0, 2));
        t.add(Ui.label(label));
        t.add(nilai);
        c.add(t, BorderLayout.CENTER);
        return c;
    }

    @Override
    public void muat() {
        memuat = true;
        Object pilih = fKategori.getSelectedItem();
        fKategori.removeAllItems();
        fKategori.addItem("Semua kategori");
        for (Kategori c : k.produk.kategori()) fKategori.addItem(c);
        if (pilih != null) fKategori.setSelectedItem(pilih);
        memuat = false;
        muatTabel();
    }

    private void muatTabel() {
        Long kat = fKategori.getSelectedItem() instanceof Kategori c ? c.id() : null;
        List<Produk> l = k.produk.daftar(cari.getText(), kat, true);
        if (fMenipis.isSelected()) l.removeIf(p -> !p.aktif() || !p.menipis());
        model.isi(l);
        List<Produk> aktif = k.produk.daftar(null, null, false);
        boolean admin = frame.pengguna().admin();
        long nilai = aktif.stream().mapToLong(p -> (admin ? p.hargaBeli() : p.hargaJual()) * Math.max(0, p.stok())).sum();
        sJumlah.setText(String.valueOf(aktif.size()));
        sNilai.setText(Rupiah.format(nilai));
        sMenipis.setText(String.valueOf(aktif.stream().filter(Produk::menipis).count()));
    }

    private Produk terpilih() {
        int r = tabel.getSelectedRow();
        if (r < 0) { frame.kabar("Pilih produk di tabel dulu"); return null; }
        return model.data.get(tabel.convertRowIndexToModel(r));
    }

    private void form(Produk p) {
        boolean baru = p == null;
        JTextField barcode = Ui.field("Scan atau ketik, boleh kosong");
        JTextField nama = Ui.field("Misal: Indomie Goreng");
        JComboBox<Object> kat = new JComboBox<>();
        kat.addItem("Tanpa kategori");
        for (Kategori c : k.produk.kategori()) kat.addItem(c);
        JTextField satuan = Ui.field("pcs, bks, btl, kg");
        JTextField beli = Ui.field("0");
        JTextField jual = Ui.field("0");
        JTextField stokAwal = Ui.field("0");
        JTextField stokMin = Ui.field("5");
        JCheckBox aktif = new JCheckBox("Dijual (tampil di kasir)", true);
        aktif.setOpaque(false);
        JLabel margin = Ui.teks(" ", 12.5f, Tema.TEKS_2);
        for (JTextField f : new JTextField[]{beli, jual, stokAwal, stokMin}) f.setFont(Tema.mono(14f));

        if (!baru) {
            barcode.setText(p.barcode() == null ? "" : p.barcode());
            nama.setText(p.nama());
            for (int i = 0; i < kat.getItemCount(); i++) {
                if (kat.getItemAt(i) instanceof Kategori c && c.id() == (p.kategoriId() == null ? -1 : p.kategoriId())) kat.setSelectedIndex(i);
            }
            satuan.setText(p.satuan());
            beli.setText(Rupiah.ribuan(p.hargaBeli()));
            jual.setText(Rupiah.ribuan(p.hargaJual()));
            stokMin.setText(String.valueOf(p.stokMin()));
            aktif.setSelected(p.aktif());
        } else {
            satuan.setText("pcs");
        }
        Runnable hitungMargin = () -> {
            try {
                long b = Rupiah.parse(beli.getText()), j = Rupiah.parse(jual.getText());
                if (j > 0 && b > 0) {
                    long untung = j - b;
                    margin.setText("Untung " + Rupiah.format(untung) + " per " + (satuan.getText().isBlank() ? "pcs" : satuan.getText())
                            + " (" + Math.round(untung * 100.0 / j) + "% dari harga jual)");
                    margin.setForeground(untung < 0 ? Tema.MERAH : Tema.HUTAN);
                } else margin.setText(" ");
            } catch (RuntimeException e) { margin.setText("Harga harus angka"); margin.setForeground(Tema.MERAH); }
        };
        DocumentListener dl = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { hitungMargin.run(); }
            public void removeUpdate(DocumentEvent e) { hitungMargin.run(); }
            public void changedUpdate(DocumentEvent e) { hitungMargin.run(); }
        };
        beli.getDocument().addDocumentListener(dl);
        jual.getDocument().addDocumentListener(dl);
        hitungMargin.run();

        JPanel f = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(0, 0, 14, 12); c.weightx = 1;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; f.add(Ui.baris("Nama produk", nama), c);
        c.gridy = 1; c.gridwidth = 1; f.add(Ui.baris("Barcode", barcode), c);
        c.gridx = 1; f.add(Ui.baris("Kategori", kat), c);
        c.gridx = 0; c.gridy = 2; f.add(Ui.baris("Harga beli (modal)", beli), c);
        c.gridx = 1; f.add(Ui.baris("Harga jual", jual), c);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; c.insets = new Insets(-6, 0, 12, 12); f.add(margin, c);
        c.insets = new Insets(0, 0, 14, 12); c.gridwidth = 1;
        c.gridy = 4; c.gridx = 0; f.add(Ui.baris("Satuan", satuan), c);
        c.gridx = 1; f.add(Ui.baris("Stok minimum (peringatan)", stokMin), c);
        if (baru) { c.gridy = 5; c.gridx = 0; f.add(Ui.baris("Stok awal", stokAwal), c); }
        c.gridy = 6; c.gridx = 0; c.gridwidth = 2; f.add(aktif, c);
        f.setPreferredSize(new Dimension(520, f.getPreferredSize().height));

        Kotak.form(this, baru ? "Tambah produk" : "Ubah produk", f, "Simpan", () -> {
            Long kid = kat.getSelectedItem() instanceof Kategori kk ? kk.id() : null;
            int smin = angka(stokMin.getText(), "Stok minimum");
            int sawal = baru ? angka(stokAwal.getText(), "Stok awal") : 0;
            Produk data = new Produk(baru ? 0 : p.id(), barcode.getText(), nama.getText(), kid, null, satuan.getText(),
                    harga(beli.getText()), harga(jual.getText()), 0, smin, aktif.isSelected());
            Produk hasil = k.produk.simpan(frame.aktor(), data, sawal);
            muatTabel();
            frame.kabar((baru ? "Produk ditambahkan: " : "Produk disimpan: ") + hasil.nama());
            return true;
        });
    }

    private void stokMasuk() {
        Produk p = tabel.getSelectedRow() >= 0 ? terpilih() : null;
        JComboBox<Produk> pilih = new JComboBox<>();
        for (Produk x : k.produk.daftar(null, null, false)) pilih.addItem(x);
        pilih.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof Produk x) setText(x.nama() + "  (stok " + x.stok() + " " + x.satuan() + ")");
                return this;
            }
        });
        if (p != null) for (int i = 0; i < pilih.getItemCount(); i++) if (pilih.getItemAt(i).id() == p.id()) pilih.setSelectedIndex(i);
        JTextField qty = Ui.field("Jumlah");
        qty.setFont(Tema.mono(14f));
        JTextField ket = Ui.field("Misal: Faktur CV Maju Jaya #1182");
        JPanel f = Ui.transparan(new GridLayout(3, 1, 0, 14));
        f.add(Ui.baris("Produk", pilih));
        f.add(Ui.baris("Jumlah masuk", qty));
        f.add(Ui.baris("Keterangan / supplier", ket));
        f.setPreferredSize(new Dimension(460, f.getPreferredSize().height));
        Kotak.form(this, "Catat stok masuk", f, "Tambah stok", () -> {
            Produk x = (Produk) pilih.getSelectedItem();
            if (x == null) throw new Gagal("Pilih produk.");
            int akhir = k.produk.tambahStok(frame.aktor(), x.id(), angka(qty.getText(), "Jumlah"),
                    ket.getText().isBlank() ? "Stok masuk" : ket.getText().trim());
            muatTabel();
            frame.kabar("Stok " + x.nama() + " sekarang " + akhir);
            return true;
        });
    }

    private void opname() {
        Produk p = terpilih();
        if (p == null) return;
        JTextField fisik = Ui.field("Jumlah di rak/gudang");
        fisik.setText(String.valueOf(p.stok()));
        fisik.setFont(Tema.mono(14f));
        JTextField ket = Ui.field("Misal: opname akhir bulan, 2 rusak");
        JPanel f = Ui.transparan(new GridLayout(3, 1, 0, 14));
        f.add(Ui.teks("<html>" + HalamanKasir.esc(p.nama()) + "<br>Stok di sistem: <b>" + p.stok() + " " + p.satuan() + "</b></html>", 14f, Tema.TEKS));
        f.add(Ui.baris("Stok fisik hasil hitung", fisik));
        f.add(Ui.baris("Alasan koreksi", ket));
        f.setPreferredSize(new Dimension(440, f.getPreferredSize().height));
        Kotak.form(this, "Koreksi stok (opname)", f, "Simpan koreksi", () -> {
            k.produk.koreksiStok(frame.aktor(), p.id(), angka(fisik.getText(), "Stok fisik"), ket.getText());
            muatTabel();
            frame.kabar("Stok " + p.nama() + " dikoreksi");
            return true;
        });
    }

    private void hapus() {
        Produk p = terpilih();
        if (p == null) return;
        if (!Kotak.konfirmasi(this, "Hapus " + p.nama() + "?",
                "Produk yang sudah pernah terjual tidak dihapus permanen, hanya dinonaktifkan agar riwayat transaksi tetap utuh.",
                "Hapus", true)) return;
        Kotak.aman(this, () -> {
            boolean permanen = k.produk.hapus(frame.aktor(), p.id());
            muatTabel();
            frame.kabar(permanen ? "Produk dihapus" : "Produk dinonaktifkan (punya riwayat penjualan)");
        });
    }

    private void riwayat() {
        Produk p = terpilih();
        if (p == null) return;
        List<ProdukService.Mutasi> m = k.produk.riwayatStok(p.id(), 200);
        String[] kol = {"Waktu", "Jenis", "Jumlah", "Stok akhir", "Keterangan", "Oleh"};
        Object[][] isi = new Object[m.size()][];
        for (int i = 0; i < m.size(); i++) {
            ProdukService.Mutasi x = m.get(i);
            isi[i] = new Object[]{Waktu.tampil(x.waktu()), x.jenis(), (x.qty() > 0 ? "+" : "") + x.qty(), x.stokAkhir(), x.keterangan(), x.oleh()};
        }
        JTable t = new JTable(isi, kol) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        Ui.rapikanTabel(t);
        Ui.lebarKolom(t, 150, 80, 70, 80, 220, 120);
        Ui.kolomAngka(t, 2, 3);
        JScrollPane sp = Ui.gulir(t);
        sp.setPreferredSize(new Dimension(760, 420));
        JPanel f = Ui.transparan(new BorderLayout(0, 10));
        f.add(Ui.teks(p.nama() + "  ·  stok sekarang " + p.stok() + " " + p.satuan() + "  ·  200 catatan terakhir", 13.5f, Tema.TEKS_2), BorderLayout.NORTH);
        f.add(sp, BorderLayout.CENTER);
        Kotak.form(this, "Riwayat stok", f, "Tutup", () -> true);
    }

    private void kelolaKategori() {
        DefaultListModel<Kategori> lm = new DefaultListModel<>();
        k.produk.kategori().forEach(lm::addElement);
        JList<Kategori> list = new JList<>(lm);
        list.setFont(Tema.reg(14f));
        list.setFixedCellHeight(34);
        JScrollPane sp = Ui.gulir(list);
        sp.setPreferredSize(new Dimension(380, 280));
        sp.setBorder(BorderFactory.createLineBorder(Tema.GARIS));
        Ui.Tombol tambah = Ui.tombol("Tambah", "plus", Ui.Jenis.GARIS);
        Ui.Tombol hapus = Ui.tombol("Hapus", "trash", Ui.Jenis.GARIS);
        tambah.addActionListener(e -> {
            String n = Kotak.input(this, "Kategori baru", "Nama kategori", "");
            if (n != null) Kotak.aman(this, () -> lm.addElement(k.produk.tambahKategori(frame.aktor(), n)));
        });
        hapus.addActionListener(e -> {
            Kategori c = list.getSelectedValue();
            if (c != null && Kotak.konfirmasi(this, "Hapus kategori " + c.nama() + "?", "Produk di kategori ini menjadi tanpa kategori.", "Hapus", true)) {
                Kotak.aman(this, () -> { k.produk.hapusKategori(frame.aktor(), c.id()); lm.removeElement(c); });
            }
        });
        JPanel f = Ui.transparan(new BorderLayout(0, 10));
        f.add(sp, BorderLayout.CENTER);
        JPanel t = Ui.transparan(new FlowLayout(FlowLayout.LEFT, 0, 0));
        t.add(tambah);
        t.add(Box.createHorizontalStrut(8));
        t.add(hapus);
        f.add(t, BorderLayout.SOUTH);
        Kotak.form(this, "Kategori produk", f, "Selesai", () -> true);
        muat();
    }

    static long harga(String s) {
        try { return Rupiah.parse(s); } catch (IllegalArgumentException e) { throw new Gagal("Harga harus berupa angka."); }
    }

    static int angka(String s, String nama) {
        try {
            long v = Rupiah.parse(s);
            if (v > Integer.MAX_VALUE) throw new Gagal(nama + " terlalu besar.");
            return (int) v;
        } catch (IllegalArgumentException e) {
            throw new Gagal(nama + " harus berupa angka.");
        }
    }

    // ---------------- model tabel ----------------

    class Model extends AbstractTableModel {
        final List<Produk> data = new ArrayList<>();
        final String[] kol = {"Barcode", "Nama produk", "Kategori", "Harga beli", "Harga jual", "Stok", "Status"};

        void isi(List<Produk> l) { data.clear(); data.addAll(l); fireTableDataChanged(); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return kol.length; }
        @Override public String getColumnName(int c) { return kol[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 5 ? Integer.class : c == 3 || c == 4 ? Long.class : Object.class; }

        @Override public Object getValueAt(int r, int c) {
            Produk p = data.get(r);
            boolean admin = frame.pengguna().admin();
            return switch (c) {
                case 0 -> p.barcode() == null ? "-" : p.barcode();
                case 1 -> p.nama();
                case 2 -> p.kategori() == null ? "-" : p.kategori();
                case 3 -> admin ? p.hargaBeli() : null;
                case 4 -> p.hargaJual();
                case 5 -> p.stok();
                default -> !p.aktif() ? "Nonaktif" : p.stok() <= 0 ? "Habis" : p.menipis() ? "Menipis" : "Aman";
            };
        }
    }

    /** Status stok sebagai pil berwarna. */
    static class RendererStatus extends DefaultTableCellRenderer {
        private Color isi = Tema.HUTAN_MUDA;

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, false, r, c);
            String st = String.valueOf(v);
            switch (st) {
                case "Habis", "Batal" -> { isi = Tema.MERAH_MUDA; setForeground(Tema.MERAH); }
                case "Menipis" -> { isi = Tema.KUNING_MUDA; setForeground(new Color(0x8A5F0B)); }
                case "Nonaktif" -> { isi = new Color(0xECE8DF); setForeground(Tema.TEKS_2); }
                default -> { isi = Tema.HUTAN_MUDA; setForeground(Tema.HUTAN); }
            }
            setFont(Tema.semi(12f));
            setHorizontalAlignment(CENTER);
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = Math.min(getWidth() - 16, 86), h = 24;
            g2.setColor(isi);
            g2.fillRoundRect((getWidth() - w) / 2, (getHeight() - h) / 2, w, h, h, h);
            g2.dispose();
            setOpaque(false);
            super.paintComponent(g);
            setOpaque(true);
        }
    }
}
