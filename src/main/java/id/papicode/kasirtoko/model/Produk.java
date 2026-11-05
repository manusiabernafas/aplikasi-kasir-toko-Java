package id.papicode.kasirtoko.model;

public record Produk(long id, String barcode, String nama, Long kategoriId, String kategori, String satuan,
                     long hargaBeli, long hargaJual, int stok, int stokMin, boolean aktif) {

    public boolean menipis() { return stok <= stokMin; }

    public Produk denganId(long idBaru) {
        return new Produk(idBaru, barcode, nama, kategoriId, kategori, satuan, hargaBeli, hargaJual, stok, stokMin, aktif);
    }
}
