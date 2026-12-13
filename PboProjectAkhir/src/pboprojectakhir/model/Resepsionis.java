package pboprojectakhir.model;

/**
 * Staf front-desk untuk operasional check-in, check-out, dan housekeeping kamar.
 */
public class Resepsionis extends Pengguna {
    public Resepsionis(int idUser, String username, String namaLengkap) {
        super(idUser, username, namaLengkap);
    }

    @Override
    public String getRole() {
        return "RESEPSIONIS";
    }

    @Override
    public boolean bolehKelolaMasterKamar() {
        return false;
    }
}
