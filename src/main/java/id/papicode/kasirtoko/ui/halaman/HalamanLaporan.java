package id.papicode.kasirtoko.ui.halaman;

import id.papicode.kasirtoko.Konteks;
import id.papicode.kasirtoko.model.Produk;
import id.papicode.kasirtoko.service.LaporanService;
import id.papicode.kasirtoko.ui.*;
import id.papicode.kasirtoko.util.Csv;
import id.papicode.kasirtoko.util.Rupiah;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Laporan pemilik: omzet, laba, grafik harian, jam ramai, terlaris, metode bayar, stok menipis. */
public class HalamanLaporan extends JPanel implements MainFrame.Halaman {

    private final Konteks k;
    private final MainFrame frame;
    private final PilihPeriode periode;
    private final JLabel vOmzet = Ui.angka("Rp0", 22f, Tema.TEKS);
    private final JLabel vLaba = Ui.angka("Rp0", 22f, Tema.TEKS);
    private final JLabel vTrx = Ui.angka("0", 22f, Tema.TEKS);
    private final JLabel vRata = Ui.angka("Rp0", 22f, Tema.TEKS);
    private final JLabel kOmzet = Ui.teks(" ", 12f, Tema.TEKS_2);
    private final JLabel kRata = Ui.teks(" ", 12f, Tema.TEKS_2);
    private final JLabel kLaba = Ui.teks(" ", 12f, Tema.TEKS_2);
    private final JLabel kTrx = Ui.teks(" ", 12f, Tema.TEKS_2);
    private final GrafikBatang harian = GrafikBatang.rupiah(Tema.HUTAN, Tema.KAYU);
    private final GrafikBatang perJam = new GrafikBatang(Tema.KAYU, Tema.HUTAN, String::valueOf, v -> v + " transaksi");
    private final DefaultTableModel mTerlaris = new DefaultTableModel(new String[]{"Produk", "Qty", "Omzet"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JPanel metode = Ui.transparan(null);
    private final JPanel menipis = Ui.transparan(null);

    public HalamanLaporan(Konteks k, MainFrame frame) {
        super(new BorderLayout());
        this.k = k;
        this.frame = frame;
        MainFrame.padding(this);
        periode = new PilihPeriode(k.jam, 3);
        periode.onChange(this::muat);

        Ui.Tombol ekspor = Ui.tombol("Ekspor CSV", "download", Ui.Jenis.GARIS);
        ekspor.addActionListener(e -> ekspor());
        JPanel atas = Ui.transparan(new BorderLayout());
        atas.add(MainFrame.kepala("Laporan", "Pantau omzet, laba kotor, dan barang paling laku.", ekspor), BorderLayout.NORTH);
        JPanel p = Ui.transparan(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.add(periode);
        p.setBorder(new EmptyBorder(0, 0, 16, 0));
        atas.add(p, BorderLayout.SOUTH);
        add(atas, BorderLayout.NORTH);

        JPanel isi = Ui.transparan(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, 16, 16);

        JPanel stat = Ui.transparan(new GridLayout(1, 4, 16, 0));
        stat.add(stat("Omzet", vOmzet, kOmzet));
        stat.add(stat("Laba kotor", vLaba, kLaba));
        stat.add(stat("Transaksi", vTrx, kTrx));
        stat.add(stat("Rata-rata belanja", vRata, kRata));
        c.gridx = 0; c.gridy = 0; c.gridwidth = 3; c.weightx = 1; c.insets = new Insets(0, 0, 16, 0);
        isi.add(stat, c);

        c.gridy = 1; c.gridwidth = 2; c.weightx = 0.68; c.weighty = 0.5; c.insets = new Insets(0, 0, 16, 16);
        isi.add(panel("Omzet harian", harian), c);
        c.gridx = 2; c.gridwidth = 1; c.weightx = 0.32; c.insets = new Insets(0, 0, 16, 0);
        metode.setLayout(new BoxLayout(metode, BoxLayout.Y_AXIS));
        isi.add(panel("Metode pembayaran", metode), c);

        c.gridx = 0; c.gridy = 2; c.gridwidth = 1; c.weightx = 0.3; c.weighty = 0.5; c.insets = new Insets(0, 0, 0, 16);
        isi.add(panel("Jam ramai (jumlah transaksi)", perJam), c);
        JTable t = new JTable(mTerlaris);
        Ui.rapikanTabel(t);
        t.setRowHeight(32);
        Ui.lebarKolom(t, 200, 50, 90);
        Ui.kolomAngka(t, 1, 2);
        c.gridx = 1; c.weightx = 0.4;
        isi.add(panel("10 produk terlaris", Ui.gulir(t)), c);
        c.gridx = 2; c.weightx = 0.3; c.insets = new Insets(0, 0, 0, 0);
        menipis.setLayout(new BoxLayout(menipis, BoxLayout.Y_AXIS));
        JScrollPane spm = Ui.gulir(menipis);
        isi.add(panel("Perlu belanja (stok menipis)", spm), c);
        add(isi, BorderLayout.CENTER);
    }

    private JPanel stat(String label, JLabel nilai, JLabel ket) {
        Ui.Kartu c = new Ui.Kartu(new BorderLayout(0, 6));
        c.setBorder(new EmptyBorder(16, 18, 16, 18));
        c.add(Ui.label(label.toUpperCase()), BorderLayout.NORTH);
        c.add(nilai, BorderLayout.CENTER);
        c.add(ket, BorderLayout.SOUTH);
        return c;
    }

    private JPanel panel(String judul, JComponent isi) {
        Ui.Kartu c = new Ui.Kartu(new BorderLayout(0, 12));
        c.setBorder(new EmptyBorder(16, 18, 14, 18));
        JLabel j = new JLabel(judul);
        j.setFont(Tema.semi(14.5f));
        j.setForeground(Tema.TEKS);
        c.add(j, BorderLayout.NORTH);
        c.add(isi, BorderLayout.CENTER);
        c.setPreferredSize(new Dimension(100, 240));
        return c;
    }

    @Override
    public void muat() {
        LocalDate a = periode.dari(), b = periode.sampai();
        LaporanService.Ringkasan r = k.laporan.ringkasan(a, b);
        vOmzet.setText(Rupiah.format(r.omzet()));
        vLaba.setText(Rupiah.format(r.laba()));
        kLaba.setText(r.omzet() > 0 ? "Margin " + Math.round(r.laba() * 100.0 / r.omzet()) + "% · diskon " + Rupiah.format(r.diskon()) : " ");
        vTrx.setText(Rupiah.ribuan(r.transaksi()));
        kTrx.setText(Rupiah.ribuan(r.itemTerjual()) + " barang terjual");
        vRata.setText(Rupiah.format(r.rataRata()));
        long hari = java.time.temporal.ChronoUnit.DAYS.between(a, b) + 1;
        kOmzet.setText(hari + " hari · rata-rata " + Rupiah.format(r.omzet() / hari) + "/hari");
        kRata.setText("per transaksi lunas");

        Map<LocalDate, Long> h = k.laporan.omzetHarian(a, b);
        List<String> lab = new ArrayList<>();
        DateTimeFormatter f = DateTimeFormatter.ofPattern(h.size() > 31 ? "d/M" : "d", Locale.forLanguageTag("id-ID"));
        for (LocalDate d : h.keySet()) lab.add(d.format(f));
        harian.isi(lab, new ArrayList<>(h.values()), h.size() > 16 ? (h.size() + 15) / 16 : 1);

        long[] jam = k.laporan.perJam(a, b);
        List<String> lj = new ArrayList<>();
        List<Long> vj = new ArrayList<>();
        for (int i = 6; i <= 22; i++) { lj.add(String.valueOf(i)); vj.add(jam[i]); }
        perJam.isi(lj, vj, 2);

        mTerlaris.setRowCount(0);
        int no = 1;
        for (LaporanService.Terlaris t : k.laporan.terlaris(a, b, 10)) {
            mTerlaris.addRow(new Object[]{(no++) + ".  " + t.nama(), t.qty(), t.omzet()});
        }

        metode.removeAll();
        Map<String, Long> m = k.laporan.perMetode(a, b);
        long totalM = Math.max(1, m.values().stream().mapToLong(Long::longValue).sum());
        Color[] w = {Tema.HUTAN, Tema.KAYU, new Color(0x7FA58C)};
        int i = 0;
        for (Map.Entry<String, Long> e : m.entrySet()) {
            metode.add(barisPersen(e.getKey(), e.getValue(), e.getValue() / (double) totalM, w[i++ % w.length]));
            metode.add(Box.createVerticalStrut(14));
        }
        metode.revalidate();

        menipis.removeAll();
        List<Produk> l = k.produk.menipis();
        if (l.isEmpty()) menipis.add(Ui.teks("Semua stok aman.", 13.5f, Tema.TEKS_2));
        for (Produk p : l) {
            JPanel row = Ui.transparan(new BorderLayout(8, 0));
            row.setBorder(new EmptyBorder(6, 2, 6, 6));
            row.add(Ui.teks(p.nama(), 13.5f, Tema.TEKS), BorderLayout.CENTER);
            row.add(p.stok() <= 0 ? Ui.lencana("Habis", Tema.MERAH_MUDA, Tema.MERAH)
                    : Ui.lencana("Sisa " + p.stok(), Tema.KUNING_MUDA, new Color(0x8A5F0B)), BorderLayout.EAST);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            row.setAlignmentX(0f);
            menipis.add(row);
        }
        menipis.revalidate();
        repaint();
    }

    private JComponent barisPersen(String nama, long nilai, double persen, Color warna) {
        JPanel p = Ui.transparan(new BorderLayout(0, 6));
        JPanel t = Ui.transparan(new BorderLayout());
        t.add(Ui.teks(nama.equals("TUNAI") ? "Tunai" : nama.equals("DEBIT") ? "Debit" : nama, 13.5f, Tema.TEKS), BorderLayout.WEST);
        t.add(Ui.angka(Rupiah.format(nilai) + "  " + Math.round(persen * 100) + "%", 12.5f, Tema.TEKS_2), BorderLayout.EAST);
        p.add(t, BorderLayout.NORTH);
        JComponent bar = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xEFEBE2));
                g2.fillRoundRect(0, 0, getWidth(), 10, 10, 10);
                g2.setColor(warna);
                g2.fillRoundRect(0, 0, (int) Math.max(persen > 0 ? 10 : 0, getWidth() * persen), 10, 10, 10);
                g2.dispose();
            }
        };
        bar.setPreferredSize(new Dimension(100, 10));
        p.add(bar, BorderLayout.CENTER);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        return p;
    }

    private void ekspor() {
        LocalDate a = periode.dari(), b = periode.sampai();
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("penjualan_" + a + "_" + b + ".csv"));
        fc.setFileFilter(new FileNameExtensionFilter("CSV (Excel)", "csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = fc.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new File(file.getParentFile(), file.getName() + ".csv");
        File akhir = file;
        Kotak.aman(this, () -> {
            try {
                List<List<Object>> rows = k.laporan.detailPenjualan(a, b);
                Csv.tulis(akhir.toPath(), List.of("No. nota", "Waktu", "Kasir", "Metode", "Produk", "Qty", "Harga", "Subtotal", "Laba"), rows);
                frame.kabar(rows.size() + " baris diekspor ke " + akhir.getName());
            } catch (java.io.IOException e) {
                throw new id.papicode.kasirtoko.service.Gagal("File tidak bisa disimpan: " + e.getMessage());
            }
        });
    }
}
