package id.papicode.kasirtoko.ui;

import id.papicode.kasirtoko.util.Rupiah;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;

/** Grafik batang datar sederhana dengan garis bantu dan tooltip saat kursor di atas batang. */
public class GrafikBatang extends JComponent {

    private final List<String> label = new ArrayList<>();
    private final List<Long> nilai = new ArrayList<>();
    private final Color warna;
    private final Color warnaSorot;
    private final LongFunction<String> formatSumbu;
    private final LongFunction<String> formatTip;
    private int sorot = -1;
    private int jedaLabel = 1;

    public GrafikBatang(Color warna, Color warnaSorot, LongFunction<String> formatSumbu, LongFunction<String> formatTip) {
        this.warna = warna;
        this.warnaSorot = warnaSorot;
        this.formatSumbu = formatSumbu;
        this.formatTip = formatTip;
        setPreferredSize(new Dimension(400, 220));
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int i = indeksDi(e.getX());
                if (i != sorot) { sorot = i; repaint(); }
                setToolTipText(i >= 0 ? label.get(i) + ": " + formatTip.apply(nilai.get(i)) : null);
            }
            @Override public void mouseExited(MouseEvent e) { sorot = -1; repaint(); }
        };
        addMouseMotionListener(m);
        addMouseListener(m);
    }

    public static GrafikBatang rupiah(Color warna, Color sorot) {
        return new GrafikBatang(warna, sorot, Rupiah::ringkas, Rupiah::format);
    }

    public void isi(List<String> l, List<Long> v, int jedaLabel) {
        label.clear();
        nilai.clear();
        label.addAll(l);
        nilai.addAll(v);
        this.jedaLabel = Math.max(1, jedaLabel);
        repaint();
    }

    private static final int KIRI = 52, BAWAH = 26, ATAS = 10;

    private int indeksDi(int x) {
        if (nilai.isEmpty()) return -1;
        double lebar = (getWidth() - KIRI - 4.0) / nilai.size();
        int i = (int) ((x - KIRI) / lebar);
        return i >= 0 && i < nilai.size() ? i : -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int tinggiArea = h - BAWAH - ATAS;
        long maks = 1;
        for (long v : nilai) maks = Math.max(maks, v);
        long langkah = langkahBulat(maks / 4.0);
        long puncak = Math.max(langkah * 4, langkah);

        g2.setFont(Tema.mono(11f));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            int y = ATAS + tinggiArea - (int) (tinggiArea * i / 4.0);
            g2.setColor(i == 0 ? Tema.GARIS : new Color(0xEFEBE2));
            g2.drawLine(KIRI, y, w - 4, y);
            g2.setColor(Tema.TEKS_2);
            String s = formatSumbu.apply(langkah * i);
            g2.drawString(s, KIRI - 8 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }
        if (nilai.isEmpty()) { g2.dispose(); return; }
        double lebar = (w - KIRI - 4.0) / nilai.size();
        int lebarBatang = (int) Math.max(3, Math.min(42, lebar * 0.62));
        for (int i = 0; i < nilai.size(); i++) {
            long v = nilai.get(i);
            int bh = (int) Math.round(tinggiArea * (v / (double) puncak));
            int x = (int) (KIRI + lebar * i + (lebar - lebarBatang) / 2);
            g2.setColor(i == sorot ? warnaSorot : warna);
            if (bh > 0) {
                int r = Math.min(Math.min(6, lebarBatang / 2), bh);
                int atas = ATAS + tinggiArea - bh;
                g2.fillRoundRect(x, atas, lebarBatang, bh, r * 2, r * 2);
                g2.fillRect(x, atas + r, lebarBatang, bh - r); // sudut bawah tetap siku
            }
            if (i % jedaLabel == 0) {
                g2.setColor(Tema.TEKS_2);
                String s = label.get(i);
                g2.drawString(s, (int) (KIRI + lebar * i + (lebar - fm.stringWidth(s)) / 2), h - 8);
            }
        }
        g2.dispose();
    }

    /** 1, 2, 2.5, 5 x 10^n agar label sumbu enak dibaca. */
    static long langkahBulat(double kasar) {
        if (kasar <= 1) return 1;
        double pangkat = Math.pow(10, Math.floor(Math.log10(kasar)));
        double[] kandidat = {1, 2, 2.5, 5, 10};
        for (double c : kandidat) if (c * pangkat >= kasar) return (long) Math.ceil(c * pangkat);
        return (long) (10 * pangkat);
    }
}
