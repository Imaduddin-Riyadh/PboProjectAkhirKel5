package pboprojectakhir.model;

/**
 * Merepresentasikan data tamu yang menginap di hotel.
 */
public class Tamu implements RingkasanEntitas {
    private int idTamu;
    private String nama;
    private String noHp;
    private String noIdentitas;

    public Tamu(String nama, String noHp, String noIdentitas) {
        this(0, nama, noHp, noIdentitas);
    }

    public Tamu(int idTamu, String nama, String noHp, String noIdentitas) {
        this.idTamu = idTamu;
        this.nama = nama == null ? "" : nama.trim();
        this.noHp = noHp == null ? "" : noHp.trim();
        this.noIdentitas = normalisasiIdentitas(noIdentitas);
    }

    private static String normalisasiIdentitas(String noIdentitas) {
        return (noIdentitas == null || noIdentitas.isBlank()) ? "-" : noIdentitas.trim();
    }

    public int getIdTamu() {
        return idTamu;
    }

    public void setIdTamu(int idTamu) {
        this.idTamu = idTamu;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama == null ? "" : nama.trim();
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp == null ? "" : noHp.trim();
    }

    public String getNoIdentitas() {
        return noIdentitas;
    }

    public void setNoIdentitas(String noIdentitas) {
        this.noIdentitas = normalisasiIdentitas(noIdentitas);
    }

    @Override
    public String getRingkasan() {
        return nama + " (" + noHp + ")";
    }
}
