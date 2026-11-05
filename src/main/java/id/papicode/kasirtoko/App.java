package id.papicode.kasirtoko;

import id.papicode.kasirtoko.ui.LoginFrame;
import id.papicode.kasirtoko.ui.Tema;

import javax.swing.*;
import java.io.File;
import java.time.Clock;

/**
 * Titik masuk aplikasi Kasir Toko.
 * Lokasi database bisa diganti: java -Dkasir.db=D:/data/toko.db -jar kasir-toko.jar
 */
public class App {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("flatlaf.uiScale.allowScaleDown", "true");
        File fileDb = new File(System.getProperty("kasir.db", "data/kasir-toko.db"));
        SwingUtilities.invokeLater(() -> {
            Tema.pasang();
            Konteks k;
            try {
                k = new Konteks(fileDb, Clock.systemDefaultZone());
                k.auth.pastikanAdminAwal();
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null, "Database tidak bisa dibuka:\n" + e.getMessage(),
                        "Kasir Toko", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new LoginFrame(k).setVisible(true);
        });
    }
}
