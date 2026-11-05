package id.papicode.kasirtoko.ui;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.io.InputStream;

/**
 * Tema "Nordic flat": putih tulang, hijau hutan, aksen kayu. Semua warna solid, tanpa gradasi.
 * Font: Hanken Grotesk (teks) + IBM Plex Mono (angka, struk). Keduanya SIL OFL, ikut di resources/fonts.
 */
public final class Tema {

    // palet
    public static final Color LATAR = new Color(0xF4F1EA);      // putih tulang
    public static final Color KARTU = new Color(0xFFFFFF);
    public static final Color KARTU_2 = new Color(0xFAF8F3);
    public static final Color GARIS = new Color(0xE3DED3);
    public static final Color TEKS = new Color(0x1F2A24);
    public static final Color TEKS_2 = new Color(0x6A746D);
    public static final Color HUTAN = new Color(0x2F5D46);      // hijau hutan (utama)
    public static final Color HUTAN_TUA = new Color(0x1F3D2F);  // sidebar
    public static final Color HUTAN_MUDA = new Color(0xDDE9E0);
    public static final Color KAYU = new Color(0xB07A4A);       // aksen
    public static final Color KAYU_MUDA = new Color(0xF2E5D7);
    public static final Color MERAH = new Color(0xB4452F);
    public static final Color MERAH_MUDA = new Color(0xF6E1DB);
    public static final Color KUNING = new Color(0xC58A16);
    public static final Color KUNING_MUDA = new Color(0xF8EDD3);
    public static final Color KRIM_SIDEBAR = new Color(0xE9E1CF);

    public static Font F_REG, F_SEMI, F_BOLD, F_MONO, F_MONO_SEMI;

    private Tema() { }

    public static void pasang() {
        F_REG = muat("HankenGrotesk-Regular.ttf", Font.SANS_SERIF, Font.PLAIN);
        F_SEMI = muat("HankenGrotesk-SemiBold.ttf", Font.SANS_SERIF, Font.BOLD);
        F_BOLD = muat("HankenGrotesk-ExtraBold.ttf", Font.SANS_SERIF, Font.BOLD);
        F_MONO = muat("IBMPlexMono-Regular.ttf", Font.MONOSPACED, Font.PLAIN);
        F_MONO_SEMI = muat("IBMPlexMono-SemiBold.ttf", Font.MONOSPACED, Font.BOLD);

        FlatLightLaf.setup();
        UIManager.put("defaultFont", new FontUIResource(F_REG.deriveFont(14f)));
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.focusColor", HUTAN_MUDA);
        UIManager.put("Component.focusedBorderColor", HUTAN);
        UIManager.put("Component.borderColor", GARIS);
        UIManager.put("Component.accentColor", HUTAN);
        UIManager.put("Panel.background", LATAR);
        UIManager.put("OptionPane.background", KARTU);
        UIManager.put("RootPane.background", LATAR);
        UIManager.put("TextField.background", KARTU);
        UIManager.put("PasswordField.background", KARTU);
        UIManager.put("FormattedTextField.background", KARTU);
        UIManager.put("ComboBox.background", KARTU);
        UIManager.put("Spinner.background", KARTU);
        UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("PasswordField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("Button.margin", new Insets(7, 14, 7, 14));
        UIManager.put("Table.background", KARTU);
        UIManager.put("Table.alternateRowColor", KARTU_2);
        UIManager.put("Table.selectionBackground", HUTAN_MUDA);
        UIManager.put("Table.selectionForeground", TEKS);
        UIManager.put("Table.selectionInactiveBackground", HUTAN_MUDA);
        UIManager.put("Table.selectionInactiveForeground", TEKS);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", new Color(0xEFEBE2));
        UIManager.put("Table.cellMargins", new Insets(4, 12, 4, 12));
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("TableHeader.background", KARTU);
        UIManager.put("TableHeader.foreground", TEKS_2);
        UIManager.put("TableHeader.separatorColor", KARTU);
        UIManager.put("TableHeader.bottomSeparatorColor", GARIS);
        UIManager.put("TableHeader.height", 38);
        UIManager.put("TableHeader.cellMargins", new Insets(4, 12, 4, 12));
        UIManager.put("TableHeader.font", F_SEMI.deriveFont(12.5f));
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.track", LATAR);
        UIManager.put("ScrollBar.thumb", new Color(0xCFC8B8));
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("ScrollPane.background", LATAR);
        UIManager.put("ComboBox.selectionBackground", HUTAN);
        UIManager.put("List.selectionBackground", HUTAN);
        UIManager.put("CheckBox.icon.checkmarkColor", Color.WHITE);
        UIManager.put("CheckBox.icon.selectedBackground", HUTAN);
        UIManager.put("CheckBox.icon.selectedBorderColor", HUTAN);
        UIManager.put("Button.default.background", HUTAN);
        UIManager.put("Button.default.foreground", Color.WHITE);
        UIManager.put("Button.default.focusedBackground", HUTAN);
        UIManager.put("Button.default.hoverBackground", HUTAN_TUA);
        UIManager.put("Button.default.borderColor", HUTAN);
        UIManager.put("ToolTip.background", HUTAN_TUA);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("TitlePane.background", LATAR);
        UIManager.put("TitlePane.unifiedBackground", true);
        UIManager.put("TabbedPane.selectedBackground", KARTU);
        UIManager.put("TabbedPane.underlineColor", HUTAN);
        UIManager.put("TabbedPane.inactiveUnderlineColor", HUTAN);
        UIManager.put("TabbedPane.tabHeight", 40);
        UIManager.put("TabbedPane.font", F_SEMI.deriveFont(13.5f));
        UIManager.put("Spinner.buttonStyle", "none");
    }

    private static Font muat(String file, String cadangan, int gaya) {
        try (InputStream in = Tema.class.getResourceAsStream("/fonts/" + file)) {
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f.deriveFont(14f);
        } catch (Exception e) {
            return new Font(cadangan, gaya, 14);
        }
    }

    public static Font reg(float s) { return F_REG.deriveFont(s); }
    public static Font semi(float s) { return F_SEMI.deriveFont(s); }
    public static Font bold(float s) { return F_BOLD.deriveFont(s); }
    public static Font mono(float s) { return F_MONO.deriveFont(s); }
    public static Font monoSemi(float s) { return F_MONO_SEMI.deriveFont(s); }
}
