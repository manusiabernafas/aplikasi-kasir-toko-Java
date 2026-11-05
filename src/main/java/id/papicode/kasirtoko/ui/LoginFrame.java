package id.papicode.kasirtoko.ui;

import id.papicode.kasirtoko.Konteks;
import id.papicode.kasirtoko.db.DataContoh;
import id.papicode.kasirtoko.model.Pengguna;
import id.papicode.kasirtoko.service.Gagal;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Layar masuk: panel ilustrasi rak toko di kiri, form login di kanan. */
public class LoginFrame extends JFrame {

    private final Konteks k;
    private final JTextField user = Ui.field("Username");
    private final JPasswordField pass = new JPasswordField();
    private final JLabel galat = Ui.teks(" ", 13f, Tema.MERAH);

    public LoginFrame(Konteks k) {
        super("Kasir Toko - Masuk");
        this.k = k;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1040, 640);
        setMinimumSize(new Dimension(760, 560));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(new PanelRak(k.pengaturan.get("nama_toko")));
        root.add(formLogin());
        setContentPane(root);
    }

    private JPanel formLogin() {
        JPanel luar = new JPanel(new GridBagLayout());
        luar.setBackground(Tema.LATAR);

        JPanel f = Ui.transparan(null);
        f.setLayout(new BoxLayout(f, BoxLayout.Y_AXIS));
        f.setBorder(new EmptyBorder(0, 8, 0, 8));

        JLabel kecil = Ui.label("SELAMAT DATANG");
        kecil.setForeground(Tema.KAYU);
        JLabel judul = Ui.judul("Masuk ke kasir", 30f);
        JLabel sub = Ui.teks("Gunakan akun yang dibuat pemilik toko.", 14f, Tema.TEKS_2);

        user.putClientProperty("JTextField.leadingIcon", Ikon.of("user", 16, Tema.TEKS_2));
        pass.putClientProperty("JTextField.placeholderText", "Password");
        pass.putClientProperty("JTextField.leadingIcon", Ikon.of("lock", 16, Tema.TEKS_2));
        pass.putClientProperty("JPasswordField.showRevealButton", true);
        for (JComponent c : new JComponent[]{user, pass}) {
            c.setMaximumSize(new Dimension(340, 44));
            c.setPreferredSize(new Dimension(340, 44));
            c.setFont(Tema.reg(15f));
        }

        Ui.Tombol masuk = Ui.tombol("Masuk", "logout", Ui.Jenis.UTAMA);
        masuk.setIcon(null);
        masuk.setMaximumSize(new Dimension(340, 46));
        masuk.setPreferredSize(new Dimension(340, 46));
        masuk.setFont(Tema.semi(15f));
        masuk.addActionListener(e -> masuk());
        getRootPane().setDefaultButton(masuk);

        JLabel info = Ui.teks("<html>Akun bawaan: <b>admin</b> / <b>admin123</b>. Segera ganti di menu Pengaturan.</html>", 12.5f, Tema.TEKS_2);

        for (JComponent c : new JComponent[]{kecil, judul, sub, user, pass, galat, masuk, info}) c.setAlignmentX(0f);
        f.add(kecil);
        f.add(Ui.jarak(0, 6));
        f.add(judul);
        f.add(Ui.jarak(0, 6));
        f.add(sub);
        f.add(Ui.jarak(0, 28));
        f.add(user);
        f.add(Ui.jarak(0, 12));
        f.add(pass);
        f.add(Ui.jarak(0, 8));
        f.add(galat);
        f.add(Ui.jarak(0, 10));
        f.add(masuk);
        f.add(Ui.jarak(0, 22));
        f.add(info);
        f.setPreferredSize(new Dimension(340, 400));
        luar.add(f);
        return luar;
    }

    private void masuk() {
        try {
            Pengguna p = k.auth.login(user.getText(), new String(pass.getPassword()));
            pass.setText("");
            if (p.admin() && DataContoh.kosong(k.db)) {
                boolean isi = Kotak.konfirmasi(this, "Database masih kosong",
                        "Isi dengan data contoh (50 produk dan penjualan 30 hari) supaya bisa langsung mencoba semua fitur? "
                                + "Data contoh bisa dihapus nanti dengan mengganti file database.", "Isi data contoh", false);
                if (isi) DataContoh.isi(k.db, k.jam);
            }
            MainFrame m = new MainFrame(k, p);
            m.setVisible(true);
            dispose();
        } catch (Gagal g) {
            galat.setText(g.getMessage());
            pass.requestFocusInWindow();
        } catch (RuntimeException e) {
            Kotak.pesan(this, "Terjadi kesalahan", String.valueOf(e.getMessage()), true);
        }
    }

    /** Ilustrasi datar: rak kayu dengan barang warna-warni, tanpa gradasi. */
    static class PanelRak extends JPanel {
        private final String nama;

        PanelRak(String nama) {
            this.nama = nama;
            setBackground(Tema.HUTAN_TUA);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int pad = 48;

            // logo
            g2.setColor(Tema.KAYU);
            g2.fillRoundRect(pad, pad, 46, 46, 12, 12);
            Ikon.of("store", 26, Tema.KRIM_SIDEBAR).paintIcon(this, g2, pad + 10, pad + 10);
            g2.setColor(Tema.KRIM_SIDEBAR);
            g2.setFont(Tema.bold(19f));
            g2.drawString(nama, pad + 60, pad + 22);
            g2.setFont(Tema.reg(13f));
            g2.setColor(new Color(0xA9BFB1));
            g2.drawString("Aplikasi kasir & stok", pad + 60, pad + 41);

            // rak: 3 papan kayu
            int rakX = pad, rakW = w - pad * 2;
            int dasar = h - 150;
            Color[] warna = {new Color(0xE9E1CF), new Color(0xC9A27A), new Color(0x7FA58C), new Color(0xD9826A),
                    new Color(0xE3B85C), new Color(0x9DB7C9), new Color(0xF4F1EA), new Color(0xB07A4A)};
            java.util.Random r = new java.util.Random(7);
            for (int rak = 0; rak < 3; rak++) {
                int y = dasar - rak * 92;
                int x = rakX + 10;
                while (x < rakX + rakW - 40) {
                    int bw = 22 + r.nextInt(30), bh = 34 + r.nextInt(42);
                    Color c = warna[r.nextInt(warna.length)];
                    g2.setColor(c);
                    if (r.nextInt(4) == 0) {
                        g2.fillRoundRect(x, y - bh, bw, bh, bw, 14); // botol
                        g2.fillRect(x + bw / 2 - 4, y - bh - 8, 8, 10);
                    } else {
                        g2.fillRect(x, y - bh, bw, bh); // kotak
                        g2.setColor(Tema.HUTAN_TUA);
                        g2.fillRect(x + 4, y - bh + 8, bw - 8, 4);
                    }
                    x += bw + 6 + r.nextInt(8);
                }
                g2.setColor(Tema.KAYU);
                g2.fillRect(rakX, y, rakW, 12);
                g2.setColor(new Color(0x8A5D36));
                g2.fillRect(rakX, y + 12, rakW, 4);
            }

            g2.setColor(Tema.KRIM_SIDEBAR);
            g2.setFont(Tema.bold(26f));
            g2.drawString("Rak rapi, kas pas,", pad, h - 90);
            g2.drawString("pembeli senang.", pad, h - 58);
            g2.dispose();
        }
    }
}
