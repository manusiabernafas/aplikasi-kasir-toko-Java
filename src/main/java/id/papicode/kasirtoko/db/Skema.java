package id.papicode.kasirtoko.db;

/** Skema tabel. Dijalankan setiap aplikasi start (CREATE IF NOT EXISTS, aman diulang). */
final class Skema {
    private Skema() { }

    static final String[] SQL = {
        """
        CREATE TABLE IF NOT EXISTS pengaturan (
          kunci TEXT PRIMARY KEY,
          nilai TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS pengguna (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          username TEXT NOT NULL UNIQUE COLLATE NOCASE,
          nama TEXT NOT NULL,
          peran TEXT NOT NULL CHECK (peran IN ('ADMIN','KASIR')),
          hash TEXT NOT NULL,
          aktif INTEGER NOT NULL DEFAULT 1,
          gagal INTEGER NOT NULL DEFAULT 0,
          kunci_sampai INTEGER NOT NULL DEFAULT 0,
          dibuat TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS kategori (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          nama TEXT NOT NULL UNIQUE COLLATE NOCASE
        )""",
        """
        CREATE TABLE IF NOT EXISTS produk (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          barcode TEXT UNIQUE,
          nama TEXT NOT NULL,
          kategori_id INTEGER REFERENCES kategori(id),
          satuan TEXT NOT NULL DEFAULT 'pcs',
          harga_beli INTEGER NOT NULL DEFAULT 0 CHECK (harga_beli >= 0),
          harga_jual INTEGER NOT NULL CHECK (harga_jual >= 0),
          stok INTEGER NOT NULL DEFAULT 0 CHECK (stok >= 0),
          stok_min INTEGER NOT NULL DEFAULT 0,
          aktif INTEGER NOT NULL DEFAULT 1
        )""",
        """
        CREATE TABLE IF NOT EXISTS transaksi (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          nomor TEXT NOT NULL UNIQUE,
          waktu TEXT NOT NULL,
          kasir_id INTEGER NOT NULL REFERENCES pengguna(id),
          subtotal INTEGER NOT NULL,
          diskon INTEGER NOT NULL DEFAULT 0,
          total INTEGER NOT NULL,
          laba INTEGER NOT NULL DEFAULT 0,
          metode TEXT NOT NULL CHECK (metode IN ('TUNAI','QRIS','DEBIT')),
          bayar INTEGER NOT NULL,
          kembali INTEGER NOT NULL,
          status TEXT NOT NULL DEFAULT 'LUNAS' CHECK (status IN ('LUNAS','BATAL')),
          alasan_batal TEXT
        )""",
        "CREATE INDEX IF NOT EXISTS ix_transaksi_waktu ON transaksi(waktu)",
        """
        CREATE TABLE IF NOT EXISTS transaksi_item (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          transaksi_id INTEGER NOT NULL REFERENCES transaksi(id) ON DELETE CASCADE,
          produk_id INTEGER NOT NULL REFERENCES produk(id),
          nama TEXT NOT NULL,
          harga INTEGER NOT NULL,
          harga_beli INTEGER NOT NULL,
          qty INTEGER NOT NULL CHECK (qty > 0),
          subtotal INTEGER NOT NULL
        )""",
        "CREATE INDEX IF NOT EXISTS ix_item_trx ON transaksi_item(transaksi_id)",
        """
        CREATE TABLE IF NOT EXISTS mutasi_stok (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          produk_id INTEGER NOT NULL REFERENCES produk(id),
          waktu TEXT NOT NULL,
          jenis TEXT NOT NULL CHECK (jenis IN ('AWAL','MASUK','JUAL','KOREKSI','BATAL')),
          qty INTEGER NOT NULL,
          stok_akhir INTEGER NOT NULL,
          keterangan TEXT,
          pengguna_id INTEGER REFERENCES pengguna(id)
        )""",
        "CREATE INDEX IF NOT EXISTS ix_mutasi_produk ON mutasi_stok(produk_id, waktu)"
    };
}
