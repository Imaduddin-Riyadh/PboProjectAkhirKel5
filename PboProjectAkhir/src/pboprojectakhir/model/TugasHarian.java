package pboprojectakhir.model;

/**
 * Model tugas harian resepsionis untuk widget TODAY TASK di Dashboard.
 */
public class TugasHarian {
    private int id;
    private String judul;
    private boolean selesai;

    public TugasHarian(String judul, boolean selesai) {
        this(0, judul, selesai);
    }

    public TugasHarian(int id, String judul, boolean selesai) {
        this.id = id;
        this.judul = judul;
        this.selesai = selesai;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public boolean isSelesai() {
        return selesai;
    }

    public void setSelesai(boolean selesai) {
        this.selesai = selesai;
    }
}
