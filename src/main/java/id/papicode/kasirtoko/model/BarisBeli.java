package id.papicode.kasirtoko.model;

/** Isi keranjang yang dikirim ke server: hanya id produk dan jumlah. Harga selalu diambil ulang dari database. */
public record BarisBeli(long produkId, int qty) { }
