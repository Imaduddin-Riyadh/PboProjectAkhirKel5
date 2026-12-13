package pboprojectakhir.model;

/**
 * Kelas abstrak pengguna aplikasi dari tabel users dengan hak akses berbasis peran.
 */
public abstract class Pengguna implements RingkasanEntitas {
    private final int idUser;
    private final String username;
    private final String namaLengkap;

    protected Pengguna(int idUser, String username, String namaLengkap) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username pengguna wajib diisi.");
        }
        this.idUser = idUser;
        this.username = username.trim();
        this.namaLengkap = (namaLengkap == null || namaLengkap.isBlank()) ? this.username : namaLengkap.trim();
    }

    public int getIdUser() {
        return idUser;
    }

    public String getUsername() {
        return username;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public abstract String getRole();

    public abstract boolean bolehKelolaMasterKamar();

    public boolean bolehOperasionalFrontDesk() {
        return true;
    }

    @Override
    public String getRingkasan() {
        return namaLengkap + " (" + username + ") [" + getRole() + "]";
    }
}
