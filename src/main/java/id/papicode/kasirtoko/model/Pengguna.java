package id.papicode.kasirtoko.model;

public record Pengguna(long id, String username, String nama, String peran, boolean aktif) {
    public static final String ADMIN = "ADMIN";
    public static final String KASIR = "KASIR";

    public boolean admin() { return ADMIN.equals(peran); }
}
