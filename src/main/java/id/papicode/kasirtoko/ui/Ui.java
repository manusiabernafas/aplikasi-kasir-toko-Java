package id.papicode.kasirtoko.ui;

import id.papicode.kasirtoko.util.Rupiah;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** Komponen kecil yang dipakai di semua halaman: kartu, tombol, label, field, tabel. */
public final class Ui {

    private Ui() { }

    // ---------------- kartu (panel sudut membulat, warna solid) ----------------

    public static class Kartu extends JPanel {
        private Color isi;
        private Color garis;
        private final int arc;

        public Kartu(LayoutManager lm, Color isi, Color garis, int arc) {
            super(lm);
            this.isi = isi;
            this.garis = garis;
            this.arc = arc;
            setOpaque(false);
        }

        public Kartu(LayoutManager lm) { this(lm, Tema.KARTU, Tema.GARIS, 14); }

        public void setIsi(Color c) { isi = c; repaint(); }
        public void setGaris(Color c) { garis = c; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isi);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, arc, arc));
            if (garis != null) {
                g2.setColor(garis);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, arc, arc));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static Kartu kartu(LayoutManager lm, int pad) {
        Kartu k = new Kartu(lm);
        k.setBorder(new EmptyBorder(pad, pad, pad, pad));
        return k;
    }

    // ---------------- tombol datar ----------------

    public enum Jenis { UTAMA, KAYU, GARIS, HANTU, BAHAYA }

    public static class Tombol extends JButton {
        private final Jenis jenis;
        private boolean hover;

        public Tombol(String teks, String ikon, Jenis jenis) {
            super(teks);
            this.jenis = jenis;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Tema.semi(13.5f));
            setForeground(teksWarna());
            setBorder(new EmptyBorder(9, 16, 9, 16));
            setIconTextGap(8);
            if (ikon != null) setIcon(Ikon.of(ikon, 17, teksWarna()));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        private Color teksWarna() {
            return switch (jenis) {
                case UTAMA, KAYU, BAHAYA -> Color.WHITE;
                case GARIS, HANTU -> Tema.TEKS;
            };
        }

        @Override
        public void setEnabled(boolean b) {
            super.setEnabled(b);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = switch (jenis) {
                case UTAMA -> hover ? Tema.HUTAN_TUA : Tema.HUTAN;
                case KAYU -> hover ? new Color(0x95633A) : Tema.KAYU;
                case BAHAYA -> hover ? new Color(0x93361F) : Tema.MERAH;
                case GARIS -> hover ? Tema.KARTU_2 : Tema.KARTU;
                case HANTU -> hover ? Tema.HUTAN_MUDA : null;
            };
            if (!isEnabled()) bg = new Color(0xE6E2D9);
            if (bg != null) {
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
            }
            if (jenis == Jenis.GARIS) {
                g2.setColor(Tema.GARIS);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 10, 10));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static Tombol tombol(String teks, String ikon, Jenis jenis) { return new Tombol(teks, ikon, jenis); }

    /** Tombol ikon persegi kecil (aksi di baris). */
    public static Tombol ikonSaja(String ikon, String tip, Jenis jenis) {
        Tombol t = new Tombol(null, ikon, jenis);
        t.setToolTipText(tip);
        t.setBorder(new EmptyBorder(7, 7, 7, 7));
        return t;
    }

    // ---------------- teks ----------------

    public static JLabel judul(String s, float size) {
        JLabel l = new JLabel(s);
        l.setFont(Tema.bold(size));
        l.setForeground(Tema.TEKS);
        return l;
    }

    public static JLabel teks(String s, float size, Color c) {
        JLabel l = new JLabel(s);
        l.setFont(Tema.reg(size));
        l.setForeground(c);
        return l;
    }

    public static JLabel label(String s) {
        JLabel l = new JLabel(s);
        l.setFont(Tema.semi(12.5f));
        l.setForeground(Tema.TEKS_2);
        return l;
    }

    public static JLabel angka(String s, float size, Color c) {
        JLabel l = new JLabel(s);
        l.setFont(Tema.monoSemi(size));
        l.setForeground(c);
        return l;
    }

    /** Label bulat kecil berwarna (status). */
    public static JLabel lencana(String s, Color isi, Color teks) {
        JLabel l = new JLabel(s) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isi);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setFont(Tema.semi(11.5f));
        l.setForeground(teks);
        l.setBorder(new EmptyBorder(3, 9, 3, 9));
        return l;
    }

    // ---------------- field ----------------

    public static JTextField field(String placeholder) {
        JTextField f = new JTextField();
        f.putClientProperty("JTextField.placeholderText", placeholder);
        return f;
    }

    public static JTextField cari(String placeholder) {
        JTextField f = field(placeholder);
        f.putClientProperty("JTextField.leadingIcon", Ikon.of("search", 16, Tema.TEKS_2));
        f.putClientProperty("JTextField.showClearButton", true);
        return f;
    }

    /** Baris form: label di atas, komponen di bawah. */
    public static JPanel baris(String label, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(label(label), BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    // ---------------- tabel ----------------

    public static JScrollPane gulir(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Tema.KARTU);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    public static void rapikanTabel(JTable t) {
        t.setFillsViewportHeight(true);
        t.setRowHeight(38);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFont(Tema.reg(13.5f));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);
        JTableHeader h = t.getTableHeader();
        h.setFont(Tema.semi(12.5f));
    }

    /** Kolom angka: rata kanan, font mono, pemisah ribuan. */
    public static void kolomAngka(JTable t, int... kolom) {
        for (int k : kolom) {
            t.getColumnModel().getColumn(k).setCellRenderer(new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r1, int c1) {
                    Object tampil = v instanceof Long || v instanceof Integer ? Rupiah.ribuan(((Number) v).longValue()) : v;
                    super.getTableCellRendererComponent(tb, tampil, s, false, r1, c1);
                    setHorizontalAlignment(SwingConstants.RIGHT);
                    setFont(Tema.mono(13f));
                    return this;
                }
            });
        }
    }

    public static void lebarKolom(JTable t, int... lebar) {
        for (int i = 0; i < lebar.length && i < t.getColumnCount(); i++) {
            if (lebar[i] > 0) t.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
    }

    public static JPanel transparan(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    /** FlowLayout yang membungkus ke baris baru bila lebar tidak cukup (untuk deretan chip). */
    public static class AlirBungkus extends FlowLayout {
        public AlirBungkus(int hgap, int vgap) { super(LEFT, hgap, vgap); }

        @Override public Dimension preferredLayoutSize(Container target) { return ukur(target); }
        @Override public Dimension minimumLayoutSize(Container target) {
            Dimension d = ukur(target);
            d.width -= getHgap() + 1;
            return d;
        }

        private Dimension ukur(Container target) {
            synchronized (target.getTreeLock()) {
                int lebarMaks = target.getWidth();
                Container c = target;
                while (lebarMaks == 0 && c.getParent() != null) { c = c.getParent(); lebarMaks = c.getWidth(); }
                if (lebarMaks == 0) lebarMaks = Integer.MAX_VALUE;
                Insets in = target.getInsets();
                lebarMaks -= in.left + in.right + getHgap() * 2;
                int w = 0, h = 0, barisW = 0, barisH = 0;
                for (Component m : target.getComponents()) {
                    if (!m.isVisible()) continue;
                    Dimension d = m.getPreferredSize();
                    if (barisW + d.width > lebarMaks && barisW > 0) {
                        w = Math.max(w, barisW);
                        h += barisH + getVgap();
                        barisW = 0;
                        barisH = 0;
                    }
                    barisW += d.width + getHgap();
                    barisH = Math.max(barisH, d.height);
                }
                w = Math.max(w, barisW);
                h += barisH;
                return new Dimension(w + in.left + in.right, h + in.top + in.bottom + getVgap() * 2);
            }
        }
    }

    public static Component jarak(int w, int h) { return Box.createRigidArea(new Dimension(w, h)); }
}
