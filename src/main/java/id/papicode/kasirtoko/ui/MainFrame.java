package id.papicode.kasirtoko.ui;

import id.papicode.kasirtoko.Konteks;
import id.papicode.kasirtoko.model.Pengguna;
import id.papicode.kasirtoko.ui.halaman.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/** Jendela utama: sidebar hijau hutan + area halaman (CardLayout). */
public class MainFrame extends JFrame {

    /** Halaman yang bisa dimuat ulang saat dibuka. */
    public interface Halaman {
        void muat();
        default JComponent fokusAwal() { return null; }
    }

    private final Konteks k;
    private Pengguna pengguna;
    private final CardLayout kartu = new CardLayout();
    private final JPanel isi = new JPanel(kartu);
    private final Map<String, Halaman> halaman = new LinkedHashMap<>();
    private final Map<String, ItemNav> nav = new LinkedHashMap<>();
    private final JPanel menu = Ui.transparan(null);
    private String aktif;
    private final Toast toast = new Toast();

    public MainFrame(Konteks k, Pengguna p) {
        super("Kasir Toko - " + k.pengaturan.get("nama_toko"));
        this.k = k;
        this.pengguna = p;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1366, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);

        isi.setBackground(Tema.LATAR);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));

        tambah("kasir", "Kasir", "cart", new HalamanKasir(k, this), false);
        tambah("produk", "Produk & Stok", "package", new HalamanProduk(k, this), false);
        tambah("riwayat", "Riwayat Transaksi", "receipt", new HalamanRiwayat(k, this), false);
        tambah("laporan", "Laporan", "chart", new HalamanLaporan(k, this), true);
        tambah("pengguna", "Pengguna", "users", new HalamanPengguna(k, this), true);
        tambah("pengaturan", "Pengaturan", "sliders", new HalamanPengaturan(k, this), false);

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar(), BorderLayout.WEST);
        root.add(isi, BorderLayout.CENTER);
        setContentPane(root);
        getLayeredPane().add(toast, JLayeredPane.POPUP_LAYER);

        buka("kasir");
    }

    public Pengguna pengguna() { return pengguna; }

    /** Ambil ulang data akun (misal setelah ganti nama) dan pastikan masih aktif. */
    public Pengguna aktor() {
        pengguna = k.auth.segarkan(pengguna);
        return pengguna;
    }

    private void tambah(String id, String label, String ikon, JComponent h, boolean adminSaja) {
        if (adminSaja && !pengguna.admin()) return;
        halaman.put(id, (Halaman) h);
        isi.add(h, id);
        ItemNav n = new ItemNav(label, ikon, () -> buka(id));
        nav.put(id, n);
        menu.add(n);
        menu.add(Box.createVerticalStrut(4));
    }

    public void buka(String id) {
        Halaman h = halaman.get(id);
        if (h == null) return;
        aktif = id;
        nav.forEach((kunci, n) -> n.setAktif(kunci.equals(id)));
        kartu.show(isi, id);
        Kotak.aman(this, h::muat);
        JComponent f = h.fokusAwal();
        if (f != null) SwingUtilities.invokeLater(f::requestFocusInWindow);
    }

    public String halamanAktif() { return aktif; }

    public void kabar(String pesan) { toast.tampil(pesan); }

    private JPanel sidebar() {
        JPanel s = new JPanel(new BorderLayout());
        s.setBackground(Tema.HUTAN_TUA);
        s.setPreferredSize(new Dimension(236, 0));
        s.setBorder(new EmptyBorder(22, 14, 18, 14));

        JPanel merek = Ui.transparan(new BorderLayout(12, 0));
        JLabel logo = new JLabel(Ikon.of("store", 22, Tema.KRIM_SIDEBAR)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.KAYU);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setPreferredSize(new Dimension(42, 42));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        merek.add(logo, BorderLayout.WEST);
        JPanel nama = Ui.transparan(new GridLayout(2, 1));
        JLabel n1 = new JLabel(k.pengaturan.get("nama_toko"));
        n1.setFont(Tema.bold(15f));
        n1.setForeground(Tema.KRIM_SIDEBAR);
        JLabel n2 = new JLabel("Kasir & stok");
        n2.setFont(Tema.reg(12.5f));
        n2.setForeground(new Color(0x9DB5A6));
        nama.add(n1);
        nama.add(n2);
        merek.add(nama, BorderLayout.CENTER);
        merek.setBorder(new EmptyBorder(0, 6, 26, 0));

        JPanel atas = Ui.transparan(new BorderLayout());
        atas.add(merek, BorderLayout.NORTH);
        JLabel judulMenu = new JLabel("MENU");
        judulMenu.setFont(Tema.semi(11f));
        judulMenu.setForeground(new Color(0x7F9C8A));
        judulMenu.setBorder(new EmptyBorder(0, 12, 8, 0));
        JPanel tengah = Ui.transparan(new BorderLayout());
        tengah.add(judulMenu, BorderLayout.NORTH);
        tengah.add(menu, BorderLayout.CENTER);
        atas.add(tengah, BorderLayout.CENTER);
        s.add(atas, BorderLayout.NORTH);

        // kartu pengguna + keluar
        Ui.Kartu akun = new Ui.Kartu(new BorderLayout(10, 0), new Color(0x2A4B3B), null, 12);
        akun.setBorder(new EmptyBorder(10, 12, 10, 8));
        JLabel inisial = new JLabel(inisial(pengguna.nama()), SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.KRIM_SIDEBAR);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        inisial.setFont(Tema.bold(13f));
        inisial.setForeground(Tema.HUTAN_TUA);
        inisial.setPreferredSize(new Dimension(34, 34));
        akun.add(inisial, BorderLayout.WEST);
        JPanel teks = Ui.transparan(new GridLayout(2, 1));
        JLabel nm = new JLabel(pengguna.nama());
        nm.setFont(Tema.semi(13f));
        nm.setForeground(Tema.KRIM_SIDEBAR);
        JLabel peran = new JLabel(pengguna.admin() ? "Admin / pemilik" : "Kasir");
        peran.setFont(Tema.reg(11.5f));
        peran.setForeground(new Color(0x9DB5A6));
        teks.add(nm);
        teks.add(peran);
        akun.add(teks, BorderLayout.CENTER);
        JButton keluar = new JButton(Ikon.of("logout", 18, new Color(0xC9D8CE)));
        keluar.setToolTipText("Keluar");
        keluar.setContentAreaFilled(false);
        keluar.setBorderPainted(false);
        keluar.setFocusable(false);
        keluar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        keluar.addActionListener(e -> keluar());
        akun.add(keluar, BorderLayout.EAST);
        s.add(akun, BorderLayout.SOUTH);
        return s;
    }

    private void keluar() {
        if (!Kotak.konfirmasi(this, "Keluar dari kasir?", "Keranjang yang belum dibayar akan dikosongkan.", "Keluar", false)) return;
        dispose();
        new LoginFrame(k).setVisible(true);
    }

    static String inisial(String nama) {
        String[] p = nama.trim().split("\\s+");
        String s = p[0].substring(0, 1) + (p.length > 1 ? p[1].substring(0, 1) : "");
        return s.toUpperCase();
    }

    /** Item menu sidebar. */
    static class ItemNav extends JPanel {
        private boolean aktif, hover;
        private final JLabel label;
        private final String ikon;

        ItemNav(String teks, String ikon, Runnable klik) {
            super(new BorderLayout());
            this.ikon = ikon;
            setOpaque(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(200, 42));
            setAlignmentX(0f);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label = new JLabel(teks);
            label.setIconTextGap(12);
            label.setBorder(new EmptyBorder(0, 12, 0, 0));
            add(label);
            perbarui();
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { klik.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setAktif(boolean a) { aktif = a; perbarui(); repaint(); }

        private void perbarui() {
            Color c = aktif ? Tema.HUTAN_TUA : new Color(0xC9D8CE);
            label.setForeground(c);
            label.setFont(aktif ? Tema.semi(14f) : Tema.reg(14f));
            label.setIcon(Ikon.of(ikon, 18, c));
        }

        @Override protected void paintComponent(Graphics g) {
            if (aktif || hover) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(aktif ? Tema.KRIM_SIDEBAR : new Color(0x2A4B3B));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Notifikasi singkat di pojok kanan bawah. */
    class Toast extends JLabel {
        private final Timer timer = new Timer(2600, e -> setVisible(false));

        Toast() {
            setVisible(false);
            setFont(Tema.semi(13.5f));
            setForeground(Color.WHITE);
            setIcon(Ikon.of("check", 16, Tema.KRIM_SIDEBAR));
            setIconTextGap(10);
            setBorder(new EmptyBorder(12, 16, 12, 18));
            timer.setRepeats(false);
        }

        void tampil(String pesan) {
            setText(pesan);
            Dimension d = getPreferredSize();
            JLayeredPane lp = getLayeredPane();
            setBounds(lp.getWidth() - d.width - 28, lp.getHeight() - d.height - 28, d.width, d.height);
            setVisible(true);
            timer.restart();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Tema.HUTAN_TUA);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Kepala halaman: judul, subjudul, dan tombol aksi di kanan. */
    public static JPanel kepala(String judul, String sub, JComponent... aksi) {
        JPanel p = Ui.transparan(new BorderLayout(16, 0));
        JPanel kiri = Ui.transparan(new BorderLayout(0, 4));
        kiri.add(Ui.judul(judul, 26f), BorderLayout.NORTH);
        if (sub != null) kiri.add(Ui.teks(sub, 14f, Tema.TEKS_2), BorderLayout.CENTER);
        p.add(kiri, BorderLayout.CENTER);
        JPanel kanan = Ui.transparan(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        for (JComponent a : aksi) kanan.add(a);
        p.add(kanan, BorderLayout.EAST);
        p.setBorder(new EmptyBorder(0, 0, 18, 0));
        return p;
    }

    /** Bungkus halaman dengan padding standar. */
    public static void padding(JPanel h) {
        h.setBackground(Tema.LATAR);
        h.setBorder(new EmptyBorder(26, 30, 26, 30));
    }
}
