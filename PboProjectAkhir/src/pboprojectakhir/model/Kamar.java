package pboprojectakhir.model;

/**
 * Kelas abstrak Kamar (menerapkan Abstraction & Encapsulation).
 * Subclass menentukan tipe, fasilitas, dan aturan perhitungan biaya.
 */
public abstract class Kamar {
    private final String nomor;
    private int hargaPerMalam;
    private boolean terisi;
    private Tamu tamuAktif;
    private int lamaInap;

    protected Kamar(String nomor, int hargaPerMalam) {
        this.nomor = nomor;
        this.hargaPerMalam = hargaPerMalam;
        this.terisi = false;
    }

    public abstract String getTipe();

    public abstract String getFasilitas();

    public long hitungTotalBiaya(int jumlahMalam) {
        return (long) hargaPerMalam * jumlahMalam;
    }

    public void checkIn(Tamu tamu, int lamaInap) {
        this.terisi = true;
        this.tamuAktif = tamu;
        this.lamaInap = lamaInap;
    }

    public void checkOut() {
        this.terisi = false;
        this.tamuAktif = null;
        this.lamaInap = 0;
    }

    public String getNomor() {
        return nomor;
    }

    public int getHargaPerMalam() {
        return hargaPerMalam;
    }

    public void setHargaPerMalam(int hargaPerMalam) {
        if (hargaPerMalam > 0) {
            this.hargaPerMalam = hargaPerMalam;
        }
    }

    public boolean isTerisi() {
        return terisi;
    }

    public Tamu getTamuAktif() {
        return tamuAktif;
    }

    public int getLamaInap() {
        return lamaInap;
    }
}
