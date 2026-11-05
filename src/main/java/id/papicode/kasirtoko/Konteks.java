package id.papicode.kasirtoko;

import id.papicode.kasirtoko.db.Database;
import id.papicode.kasirtoko.service.*;

import java.io.File;
import java.time.Clock;

/** Wadah semua service supaya mudah dioper ke layar dan ke tes. */
public class Konteks {
    public final Database db;
    public final Clock jam;
    public final AuthService auth;
    public final ProdukService produk;
    public final TransaksiService transaksi;
    public final LaporanService laporan;
    public final PengaturanService pengaturan;

    public Konteks(File fileDb, Clock jam) {
        this.db = new Database(fileDb);
        this.jam = jam;
        this.auth = new AuthService(db, jam);
        this.produk = new ProdukService(db, jam);
        this.transaksi = new TransaksiService(db, produk, jam);
        this.laporan = new LaporanService(db);
        this.pengaturan = new PengaturanService(db);
    }
}
