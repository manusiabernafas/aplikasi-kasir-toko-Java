package id.papicode.kasirtoko.ui.halaman;

import id.papicode.kasirtoko.Konteks;
import id.papicode.kasirtoko.model.Transaksi;
import id.papicode.kasirtoko.service.Struk;
import id.papicode.kasirtoko.ui.*;
import id.papicode.kasirtoko.util.Rupiah;
import id.papicode.kasirtoko.util.Waktu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Daftar transaksi per periode, lihat struk, cetak ulang, dan batalkan (admin). */
public class HalamanRiwayat extends JPanel implements MainFrame.Halaman {

    private final Konteks k;
    private final MainFrame frame;
    private final PilihPeriode periode;
    private final JTextField cari = Ui.cari("Cari nomor nota / kasir");
    private final Model model = new Model();
    private final JTable tabel = new JTable(model);
    private final JLabel ringkas = Ui.teks(" ", 13.5f, Tema.TEKS_2);
    private final JPanel detail = Ui.transparan(new BorderLayout(0, 12));

    public HalamanRiwayat(Konteks k, MainFrame frame) {
        super(new BorderLayout());
        this.k = k;
        this.frame = frame;
        MainFrame.padding(this);
        periode = new PilihPeriode(k.jam, 0);
        periode.onChange(this::muat);

        JPanel atas = Ui.transparan(new BorderLayout());
        atas.add(MainFrame.kepala("Riwayat Transaksi", "Cari nota, cetak ulang struk, atau batalkan transaksi yang salah input."), BorderLayout.NORTH);
        JPanel filter = Ui.transparan(new BorderLayout());
        JPanel kiri = Ui.transparan(new FlowLayout(FlowLayout.LEFT, 10, 0));
        kiri.add(periode);
        cari.setPreferredSize(new Dimension(240, 40));
        cari.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { muat(); }
            public void removeUpdate(DocumentEvent e) { muat(); }
            public void changedUpdate(DocumentEvent e) { muat(); }
        });
        kiri.add(cari);
        filter.add(kiri, BorderLayout.WEST);
        filter.add(ringkas, BorderLayout.EAST);
        filter.setBorder(new EmptyBorder(0, 0, 14, 0));
        atas.add(filter, BorderLayout.SOUTH);
        add(atas, BorderLayout.NORTH);

        Ui.rapikanTabel(tabel);
        Ui.lebarKolom(tabel, 140, 170, 120, 54, 70, 100, 90);
        Ui.kolomAngka(tabel, 3, 5);
        tabel.getColumnModel().getColumn(6).setCellRenderer(new HalamanProduk.RendererStatus());
        tabel.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) tampilDetail(); });

        Ui.Kartu wadah = new Ui.Kartu(new BorderLayout());
        wadah.setBorder(new EmptyBorder(6, 6, 6, 6));
        wadah.add(Ui.gulir(tabel));

        detail.setPreferredSize(new Dimension(400, 0));
        JPanel tengah = Ui.transparan(new BorderLayout(18, 0));
        tengah.add(wadah, BorderLayout.CENTER);
        tengah.add(detail, BorderLayout.EAST);
        add(tengah, BorderLayout.CENTER);
        tampilDetail();
    }

    @Override
    public void muat() {
        List<Transaksi> l = k.transaksi.daftar(periode.dari(), periode.sampai(), cari.getText());
        model.isi(l);
        long total = l.stream().filter(t -> !t.batal()).mapToLong(Transaksi::total).sum();
        long batal = l.stream().filter(Transaksi::batal).count();
        ringkas.setText(l.size() + " transaksi" + (batal > 0 ? " (" + batal + " batal)" : "") + "  ·  " + Rupiah.format(total));
        tampilDetail();
    }

    private void tampilDetail() {
        detail.removeAll();
        int r = tabel.getSelectedRow();
        if (r < 0) {
            Ui.Kartu kosong = new Ui.Kartu(new GridBagLayout());
            JLabel l = Ui.teks("<html><center>Pilih transaksi di tabel<br>untuk melihat struknya.</center></html>", 14f, Tema.TEKS_2);
            l.setIcon(Ikon.of("receipt", 34, new Color(0xC9C2B2), 1.5f));
            l.setHorizontalTextPosition(SwingConstants.CENTER);
            l.setVerticalTextPosition(SwingConstants.BOTTOM);
            l.setIconTextGap(14);
            kosong.add(l);
            detail.add(kosong);
        } else {
            Transaksi t = model.data.get(tabel.convertRowIndexToModel(r));
            List<String> baris = Struk.susun(t, k.transaksi.item(t.id()), k.pengaturan);
            DialogStruk.Kertas kertas = new DialogStruk.Kertas(baris);
            JPanel p = Ui.transparan(new FlowLayout(FlowLayout.CENTER, 0, 0));
            p.add(kertas);
            JScrollPane sp = new JScrollPane(p);
            sp.setBorder(null);
            sp.getViewport().setBackground(Tema.LATAR);
            sp.getVerticalScrollBar().setUnitIncrement(18);
            detail.add(sp, BorderLayout.CENTER);

            JPanel tombol = Ui.transparan(new GridLayout(1, 0, 8, 0));
            Ui.Tombol cetak = Ui.tombol("Cetak ulang", "printer", Ui.Jenis.KAYU);
            cetak.addActionListener(e -> DialogStruk.cetak(this, baris));
            tombol.add(cetak);
            if (frame.pengguna().admin() && !t.batal()) {
                Ui.Tombol batal = Ui.tombol("Batalkan", "undo", Ui.Jenis.GARIS);
                batal.addActionListener(e -> batalkan(t));
                tombol.add(batal);
            }
            if (t.batal()) {
                JLabel alasan = Ui.teks("<html>Dibatalkan: " + HalamanKasir.esc(t.alasanBatal()) + "</html>", 13f, Tema.MERAH);
                detail.add(alasan, BorderLayout.NORTH);
            }
            detail.add(tombol, BorderLayout.SOUTH);
        }
        detail.revalidate();
        detail.repaint();
    }

    private void batalkan(Transaksi t) {
        String alasan = Kotak.input(this, "Batalkan " + t.nomor(), "Alasan pembatalan (stok akan dikembalikan)", "");
        if (alasan == null) return;
        if (Kotak.aman(this, () -> k.transaksi.batal(frame.aktor(), t.id(), alasan))) {
            frame.kabar("Transaksi " + t.nomor() + " dibatalkan, stok dikembalikan");
            int r = tabel.getSelectedRow();
            muat();
            if (r >= 0 && r < tabel.getRowCount()) tabel.setRowSelectionInterval(r, r);
        }
    }

    class Model extends AbstractTableModel {
        final List<Transaksi> data = new ArrayList<>();
        final String[] kol = {"No. nota", "Waktu", "Kasir", "Item", "Metode", "Total", "Status"};

        void isi(List<Transaksi> l) { data.clear(); data.addAll(l); fireTableDataChanged(); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return kol.length; }
        @Override public String getColumnName(int c) { return kol[c]; }

        @Override public Object getValueAt(int r, int c) {
            Transaksi t = data.get(r);
            return switch (c) {
                case 0 -> t.nomor();
                case 1 -> Waktu.tampil(t.waktu());
                case 2 -> t.kasir();
                case 3 -> t.jumlahItem();
                case 4 -> t.metode();
                case 5 -> t.total();
                default -> t.batal() ? "Batal" : "Lunas";
            };
        }
    }
}
