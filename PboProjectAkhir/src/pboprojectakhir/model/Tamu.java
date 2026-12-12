package pboprojectakhir.model;

/**
 * Model data tamu hotel.
 */
public class Tamu {
    private String nama;
    private String noHp;
    private String noIdentitas;

    public Tamu(String nama, String noHp, String noIdentitas) {
        this.nama = nama;
        this.noHp = noHp;
        this.noIdentitas = noIdentitas == null || noIdentitas.isBlank() ? "-" : noIdentitas;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp;
    }

    public String getNoIdentitas() {
        return noIdentitas;
    }

    public void setNoIdentitas(String noIdentitas) {
        this.noIdentitas = noIdentitas;
    }
}
