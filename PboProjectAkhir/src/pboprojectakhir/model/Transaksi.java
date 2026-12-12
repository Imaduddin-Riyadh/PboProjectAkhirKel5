package pboprojectakhir.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model catatan transaksi check-in dan check-out hotel.
 */
public class Transaksi {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String idTransaksi;
    private final String nomorKamar;
    private final String tipeKamar;
    private final String namaTamu;
    private final int lamaInap;
    private final long totalBayar;
    private final LocalDateTime waktuCheckIn;
    private LocalDateTime waktuCheckOut;
    private String status;

    public Transaksi(String idTransaksi, String nomorKamar, String tipeKamar,
                     String namaTamu, int lamaInap, long totalBayar) {
        this(idTransaksi, nomorKamar, tipeKamar, namaTamu, lamaInap, totalBayar,
                LocalDateTime.now(), null, "Aktif (Check-In)");
    }

    public Transaksi(String idTransaksi, String nomorKamar, String tipeKamar,
                     String namaTamu, int lamaInap, long totalBayar,
                     LocalDateTime waktuCheckIn, LocalDateTime waktuCheckOut, String status) {
        this.idTransaksi = idTransaksi;
        this.nomorKamar = nomorKamar;
        this.tipeKamar = tipeKamar;
        this.namaTamu = namaTamu;
        this.lamaInap = lamaInap;
        this.totalBayar = totalBayar;
        this.waktuCheckIn = waktuCheckIn == null ? LocalDateTime.now() : waktuCheckIn;
        this.waktuCheckOut = waktuCheckOut;
        this.status = status == null ? "Aktif (Check-In)" : status;
    }

    public void selesaikan() {
        this.status = "Selesai (Check-Out)";
        this.waktuCheckOut = LocalDateTime.now();
    }

    public String getIdTransaksi() { return idTransaksi; }
    public String getNomorKamar() { return nomorKamar; }
    public String getTipeKamar() { return tipeKamar; }
    public String getNamaTamu() { return namaTamu; }
    public int getLamaInap() { return lamaInap; }
    public long getTotalBayar() { return totalBayar; }
    public String getWaktuCheckInFormatted() { return waktuCheckIn.format(FMT); }
    public String getWaktuCheckOutFormatted() { return waktuCheckOut == null ? "-" : waktuCheckOut.format(FMT); }
    public String getStatus() { return status; }
    public boolean isAktif() { return "Aktif (Check-In)".equals(status); }
}
