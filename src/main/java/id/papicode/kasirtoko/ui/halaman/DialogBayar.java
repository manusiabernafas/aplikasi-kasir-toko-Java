package id.papicode.kasirtoko.ui.halaman;

import id.papicode.kasirtoko.ui.Ikon;
import id.papicode.kasirtoko.ui.Tema;
import id.papicode.kasirtoko.ui.Ui;
import id.papicode.kasirtoko.util.Rupiah;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.LinkedHashSet;
import java.util.Set;

/** Dialog pembayaran: pilih metode, masukkan uang diterima, lihat kembalian. */
final class DialogBayar {
    private DialogBayar() { }

    record Hasil(String metode, long uang) { }

    static Hasil tampil(Component induk, long total) {
        Window w = SwingUtilities.getWindowAncestor(induk);
        JDialog d = new JDialog(w, "Pembayaran", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        Hasil[] hasil = {null};
        String[] metode = {"TUNAI"};

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(Tema.KARTU);
        root.setBorder(new EmptyBorder(24, 26, 22, 26));

        // total besar
        Ui.Kartu kTotal = new Ui.Kartu(new BorderLayout(0, 2), Tema.HUTAN, null, 14);
        kTotal.setBorder(new EmptyBorder(16, 20, 16, 20));
        JLabel lt = new JLabel("TOTAL BAYAR");
        lt.setFont(Tema.semi(12f));
        lt.setForeground(new Color(0xBFD6C6));
        kTotal.add(lt, BorderLayout.NORTH);
        kTotal.add(Ui.angka(Rupiah.format(total), 34f, Color.WHITE), BorderLayout.CENTER);
        root.add(kTotal, BorderLayout.NORTH);

        JPanel tengah = Ui.transparan(null);
        tengah.setLayout(new BoxLayout(tengah, BoxLayout.Y_AXIS));

        // pilihan metode
        JPanel pilih = Ui.transparan(new GridLayout(1, 3, 8, 0));
        String[][] m = {{"TUNAI", "Tunai", "coins"}, {"QRIS", "QRIS", "qr"}, {"DEBIT", "Debit", "card"}};
        JToggleButton[] tb = new JToggleButton[3];
        ButtonGroup g = new ButtonGroup();

        JTextField uang = Ui.field("Uang diterima");
        uang.setFont(Tema.monoSemi(22f));
        uang.setPreferredSize(new Dimension(100, 52));
        JLabel kembali = Ui.angka("Rp0", 22f, Tema.HUTAN);
        JLabel lKembali = Ui.teks("Kembalian", 14f, Tema.TEKS_2);
        JPanel panelTunai = Ui.transparan(null);
        panelTunai.setLayout(new BoxLayout(panelTunai, BoxLayout.Y_AXIS));

        JLabel catatanNonTunai = Ui.teks("<html>Pastikan pembayaran sudah masuk (cek notifikasi QRIS / struk EDC) sebelum menekan Selesai.</html>", 13f, Tema.TEKS_2);
        catatanNonTunai.setVisible(false);

        for (int i = 0; i < 3; i++) {
            String kode = m[i][0];
            JToggleButton b = new JToggleButton(m[i][1]) {
                @Override protected void paintComponent(Graphics gr) {
                    Graphics2D g2 = (Graphics2D) gr.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(isSelected() ? Tema.HUTAN_MUDA : Tema.KARTU);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                    g2.setColor(isSelected() ? Tema.HUTAN : Tema.GARIS);
                    g2.setStroke(new BasicStroke(isSelected() ? 2f : 1f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                    g2.dispose();
                    super.paintComponent(gr);
                }
            };
            b.setIcon(Ikon.of(m[i][2], 20, Tema.HUTAN));
            b.setFont(Tema.semi(14f));
            b.setForeground(Tema.TEKS);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setBorder(new EmptyBorder(12, 8, 12, 8));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> {
                metode[0] = kode;
                boolean tunai = kode.equals("TUNAI");
                panelTunai.setVisible(tunai);
                catatanNonTunai.setVisible(!tunai);
                d.pack();
                if (tunai) uang.requestFocusInWindow();
            });
            g.add(b);
            tb[i] = b;
            pilih.add(b);
        }
        tb[0].setSelected(true);
        pilih.setAlignmentX(0f);
        tengah.add(Ui.label("Metode pembayaran"));
        tengah.add(Ui.jarak(0, 8));
        tengah.add(pilih);
        tengah.add(Ui.jarak(0, 18));

        // uang cepat
        JPanel cepat = Ui.transparan(new GridLayout(1, 0, 6, 0));
        for (long nominal : uangCepat(total)) {
            Ui.Tombol t = Ui.tombol(nominal == total ? "Uang pas" : Rupiah.ribuan(nominal), null, Ui.Jenis.GARIS);
            t.setFont(Tema.monoSemi(13f));
            t.setBorder(new EmptyBorder(9, 6, 9, 6));
            t.addActionListener(e -> uang.setText(Rupiah.ribuan(nominal)));
            cepat.add(t);
        }
        JPanel barisKembali = Ui.transparan(new BorderLayout());
        barisKembali.add(lKembali, BorderLayout.WEST);
        barisKembali.add(kembali, BorderLayout.EAST);
        for (JComponent c : new JComponent[]{uang, cepat, barisKembali}) c.setAlignmentX(0f);
        JLabel lu = Ui.label("Uang diterima");
        lu.setAlignmentX(0f);
        panelTunai.add(lu);
        panelTunai.add(Ui.jarak(0, 8));
        panelTunai.add(uang);
        panelTunai.add(Ui.jarak(0, 8));
        panelTunai.add(cepat);
        panelTunai.add(Ui.jarak(0, 16));
        panelTunai.add(barisKembali);
        panelTunai.setAlignmentX(0f);
        catatanNonTunai.setAlignmentX(0f);
        tengah.add(panelTunai);
        tengah.add(catatanNonTunai);
        root.add(tengah, BorderLayout.CENTER);

        Ui.Tombol selesai = Ui.tombol("Selesai & cetak struk", "check", Ui.Jenis.UTAMA);
        selesai.setFont(Tema.bold(15f));
        Ui.Tombol batal = Ui.tombol("Batal", null, Ui.Jenis.GARIS);

        Runnable cek = () -> {
            long u;
            try { u = Rupiah.parse(uang.getText()); } catch (RuntimeException ex) { u = -1; }
            if (u < 0) { kembali.setText("angka salah"); kembali.setForeground(Tema.MERAH); }
            else if (u < total) {
                lKembali.setText("Kurang");
                kembali.setText(Rupiah.format(total - u));
                kembali.setForeground(Tema.MERAH);
            } else {
                lKembali.setText("Kembalian");
                kembali.setText(Rupiah.format(u - total));
                kembali.setForeground(Tema.HUTAN);
            }
        };
        uang.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { cek.run(); }
            public void removeUpdate(DocumentEvent e) { cek.run(); }
            public void changedUpdate(DocumentEvent e) { cek.run(); }
        });
        cek.run();

        selesai.addActionListener(e -> {
            if (metode[0].equals("TUNAI")) {
                long u;
                try { u = Rupiah.parse(uang.getText()); } catch (RuntimeException ex) { u = -1; }
                if (u < total) {
                    Toolkit.getDefaultToolkit().beep();
                    uang.requestFocusInWindow();
                    uang.selectAll();
                    return;
                }
                hasil[0] = new Hasil("TUNAI", u);
            } else {
                hasil[0] = new Hasil(metode[0], total);
            }
            d.dispose();
        });
        batal.addActionListener(e -> d.dispose());
        JPanel tombol = Ui.transparan(new GridLayout(1, 2, 8, 0));
        tombol.add(batal);
        tombol.add(selesai);
        root.add(tombol, BorderLayout.SOUTH);

        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.getRootPane().setDefaultButton(selesai);
        d.setContentPane(root);
        d.pack();
        d.setSize(Math.max(470, d.getWidth()), d.getHeight());
        d.setResizable(false);
        d.setLocationRelativeTo(w);
        SwingUtilities.invokeLater(uang::requestFocusInWindow);
        d.setVisible(true);
        return hasil[0];
    }

    /** Saran nominal: uang pas lalu pecahan terdekat di atas total. */
    static Set<Long> uangCepat(long total) {
        Set<Long> s = new LinkedHashSet<>();
        s.add(total);
        long[] pecahan = {5_000, 10_000, 20_000, 50_000, 100_000};
        for (long p : pecahan) {
            long bulat = ((total + p - 1) / p) * p;
            if (bulat > total) s.add(bulat);
            if (s.size() >= 4) break;
        }
        return s;
    }
}
