package pboprojectakhir.model;

/**
 * Kelas abstrak kamar yang menerapkan enkapsulasi status inap dan polimorfisme tarif.
 */
public abstract class Kamar implements RingkasanEntitas {
    private final String nomor;
    private int hargaPerMalam;
    private StatusKamar status;
    private Tamu tamuAktif;
    private int lamaInap;

    protected Kamar(String nomor, int hargaPerMalam) {
        if (nomor == null || nomor.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor kamar wajib diisi.");
        }
        String cleanNo = nomor.trim();
        if (cleanNo.length() > 10) {
            throw new IllegalArgumentException("Nomor kamar maksimal 10 karakter.");
        }
        if (hargaPerMalam <= 0) {
            throw new IllegalArgumentException("Harga per malam harus lebih dari 0.");
        }
        this.nomor = cleanNo;
        this.hargaPerMalam = hargaPerMalam;
        this.status = StatusKamar.KOSONG;
    }

    public abstract String getTipe();

    public abstract String getFasilitas();

    public long hitungTotalBiaya(int jumlahMalam) {
        if (jumlahMalam <= 0) {
            throw new IllegalArgumentException("Lama inap harus minimal 1 malam.");
        }
        return (long) hargaPerMalam * jumlahMalam;
    }

    public String getKeteranganTarif(int jumlahMalam) {
        return "Tarif standar";
    }

    public void checkIn(Tamu tamu, int lamaInap) {
        if (tamu == null) {
            throw new IllegalArgumentException("Data tamu wajib diisi.");
        }
        if (lamaInap <= 0) {
            throw new IllegalArgumentException("Lama inap harus minimal 1 malam.");
        }
        this.status = StatusKamar.TERISI;
        this.tamuAktif = tamu;
        this.lamaInap = lamaInap;
    }

    public void checkOut() {
        this.status = StatusKamar.PERLU_DIBERSIHKAN;
        this.tamuAktif = null;
        this.lamaInap = 0;
    }

    public void tandaiSiap() {
        this.status = StatusKamar.KOSONG;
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
        if (hargaPerMalam <= 0) {
            throw new IllegalArgumentException("Harga per malam harus lebih dari 0.");
        }
        this.hargaPerMalam = hargaPerMalam;
    }

    public StatusKamar getStatus() {
        return status;
    }

    public void setStatus(StatusKamar status) {
        if (status == null) {
            throw new IllegalArgumentException("Status kamar wajib diisi.");
        }
        this.status = status;
        if (status != StatusKamar.TERISI) {
            this.tamuAktif = null;
            this.lamaInap = 0;
        }
    }

    public boolean isTerisi() {
        return status == StatusKamar.TERISI;
    }

    public boolean isKosong() {
        return status == StatusKamar.KOSONG;
    }

    public Tamu getTamuAktif() {
        return tamuAktif;
    }

    public int getLamaInap() {
        return lamaInap;
    }

    @Override
    public String getRingkasan() {
        String infoStatus = status == StatusKamar.TERISI && tamuAktif != null
                ? "Terisi (" + tamuAktif.getNama() + ")"
                : status.getLabel();
        return "Kamar " + nomor + " [" + getTipe() + "] - " + infoStatus;
    }
}
