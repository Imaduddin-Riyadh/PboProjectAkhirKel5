package pboprojectakhir.model;

/**
 * Staf dengan hak akses penuh termasuk pengelolaan master kamar dan mode perbaikan.
 */
public class Admin extends Pengguna {
    public Admin(int idUser, String username, String namaLengkap) {
        super(idUser, username, namaLengkap);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public boolean bolehKelolaMasterKamar() {
        return true;
    }
}
