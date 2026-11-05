package id.papicode.kasirtoko.model;

public record Transaksi(long id, String nomor, String waktu, String kasir, long subtotal, long diskon, long total,
                        long laba, String metode, long bayar, long kembali, String status, String alasanBatal,
                        int jumlahItem) {
    public boolean batal() { return "BATAL".equals(status); }
}
