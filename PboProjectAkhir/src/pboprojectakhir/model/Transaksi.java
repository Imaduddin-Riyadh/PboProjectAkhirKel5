package pboprojectakhir.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Catatan transaksi check-in dan check-out hotel.
 */
public class Transaksi implements RingkasanEntitas {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String idTransaksi;
    private final String nomorKamar;
    private final String tipeKamar;
    private String namaTamu;
    private String noHpTamu;
    private String noIdentitasTamu;
    private final long hargaPerMalamSnapshot;
    private int lamaInap;
    private long totalBayar;
    private final LocalDateTime waktuCheckIn;
    private LocalDateTime waktuCheckOut;
    private String status;

    public Transaksi(String idTransaksi, String nomorKamar, String tipeKamar,
                     String namaTamu, int lamaInap, long totalBayar) {
        this(idTransaksi, nomorKamar, tipeKamar, namaTamu, "-", "-", 0L,
                lamaInap, totalBayar, LocalDateTime.now(), null, "Aktif (Check-In)");
    }

    public Transaksi(String idTransaksi, String nomorKamar, String tipeKamar,
                     String namaTamu, int lamaInap, long totalBayar,
                     LocalDateTime waktuCheckIn, LocalDateTime waktuCheckOut, String status) {
        this(idTransaksi, nomorKamar, tipeKamar, namaTamu, "-", "-", 0L,
                lamaInap, totalBayar, waktuCheckIn, waktuCheckOut, status);
    }

    public Transaksi(String idTransaksi, String nomorKamar, String tipeKamar,
                     String namaTamu, String noHpTamu, String noIdentitasTamu,
                     long hargaPerMalamSnapshot, int lamaInap, long totalBayar,
                     LocalDateTime waktuCheckIn, LocalDateTime waktuCheckOut, String status) {
        this.idTransaksi = idTransaksi;
        this.nomorKamar = nomorKamar;
        this.tipeKamar = tipeKamar;
        this.namaTamu = namaTamu;
        this.noHpTamu = normalisasiTeks(noHpTamu);
        this.noIdentitasTamu = normalisasiTeks(noIdentitasTamu);
        this.hargaPerMalamSnapshot = Math.max(0L, hargaPerMalamSnapshot);
        this.lamaInap = lamaInap;
        this.totalBayar = totalBayar;
        this.waktuCheckIn = waktuCheckIn == null ? LocalDateTime.now() : waktuCheckIn;
        this.waktuCheckOut = waktuCheckOut;
        this.status = status == null ? "Aktif (Check-In)" : status;
    }

    private static String normalisasiTeks(String value) {
        return (value == null || value.isBlank()) ? "-" : value.trim();
    }

    public void selesaikan() {
        this.status = "Selesai (Check-Out)";
        this.waktuCheckOut = LocalDateTime.now();
    }

    public void perbaruiInap(int lamaBaru, long totalBaru) {
        if (lamaBaru <= 0) {
            throw new IllegalArgumentException("Lama inap harus minimal 1 malam.");
        }
        if (totalBaru < 0) {
            throw new IllegalArgumentException("Total bayar tidak boleh negatif.");
        }
        this.lamaInap = lamaBaru;
        this.totalBayar = totalBaru;
    }

    public String getIdTransaksi() { return idTransaksi; }
    public String getNomorKamar() { return nomorKamar; }
    public String getTipeKamar() { return tipeKamar; }
    public String getNamaTamu() { return namaTamu; }
    public void setNamaTamu(String namaTamu) { this.namaTamu = namaTamu; }
    public String getNoHpTamu() { return noHpTamu; }
    public void setNoHpTamu(String noHpTamu) { this.noHpTamu = normalisasiTeks(noHpTamu); }
    public String getNoIdentitasTamu() { return noIdentitasTamu; }
    public void setNoIdentitasTamu(String noIdentitasTamu) { this.noIdentitasTamu = normalisasiTeks(noIdentitasTamu); }
    public long getHargaPerMalamSnapshot() { return hargaPerMalamSnapshot; }
    public int getLamaInap() { return lamaInap; }
    public long getTotalBayar() { return totalBayar; }
    public LocalDateTime getWaktuCheckIn() { return waktuCheckIn; }
    public LocalDateTime getWaktuCheckOut() { return waktuCheckOut; }
    public String getWaktuCheckInFormatted() { return waktuCheckIn.format(FMT); }
    public String getWaktuCheckOutFormatted() { return waktuCheckOut == null ? "-" : waktuCheckOut.format(FMT); }
    public String getStatus() { return status; }
    public boolean isAktif() { return "Aktif (Check-In)".equals(status); }

    @Override
    public String getRingkasan() {
        return idTransaksi + " - Kamar " + nomorKamar + " (" + namaTamu + ") [" + status + "]";
    }
}
