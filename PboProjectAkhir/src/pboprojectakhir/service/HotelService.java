package pboprojectakhir.service;

import pboprojectakhir.db.DatabaseConnection;
import pboprojectakhir.model.*;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mengelola operasional hotel dengan persistensi MySQL JDBC.
 * Beralih ke mode in-memory jika server MySQL belum aktif atau driver belum terpasang.
 */
public class HotelService {
    private final List<Kamar> daftarKamar = new ArrayList<>();
    private final List<Transaksi> daftarTransaksi = new ArrayList<>();
    private final List<TugasHarian> daftarTugas = new ArrayList<>();
    private String catatanShift = "";
    private int urutanTransaksi = 1;
    private boolean dbConnected = false;

    public HotelService() {
        if (DatabaseConnection.testConnection()) {
            dbConnected = true;
            muatSemuaDariDatabase();
        } else {
            dbConnected = false;
            isiDataAwalOffline();
        }
    }

    public boolean isDbConnected() {
        return dbConnected;
    }

    public String getStatusKoneksi() {
        return dbConnected ? "MySQL Terhubung" : "Mode Offline (In-Memory)";
    }

    public static boolean autentikasi(String username, String password) {
        if (DatabaseConnection.testConnection()) {
            String sql = "SELECT COUNT(*) FROM users WHERE username = ? AND password = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, password);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            } catch (SQLException ignored) {
                // Fallback ke akun demo lokal bila tabel users belum diinisialisasi.
            }
        }
        return "admin".equals(username) && "admin123".equals(password);
    }

    public void reloadData() {
        if (dbConnected) {
            muatSemuaDariDatabase();
        }
    }

    private void muatSemuaDariDatabase() {
        daftarKamar.clear();
        daftarTransaksi.clear();
        daftarTugas.clear();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlKamar = "SELECT k.nomor_kamar, k.tipe, k.harga_per_malam, k.status, "
                    + "t.nama, t.no_hp, t.no_identitas, tr.lama_inap "
                    + "FROM kamar k "
                    + "LEFT JOIN transaksi tr ON k.nomor_kamar = tr.nomor_kamar AND tr.status = 'Aktif (Check-In)' "
                    + "LEFT JOIN tamu t ON tr.id_tamu = t.id_tamu "
                    + "ORDER BY k.nomor_kamar ASC";
            try (PreparedStatement ps = conn.prepareStatement(sqlKamar);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Kamar kamar = buatObjekKamar(
                            rs.getString("nomor_kamar"),
                            rs.getString("tipe"),
                            rs.getInt("harga_per_malam")
                    );
                    if ("Terisi".equalsIgnoreCase(rs.getString("status")) && rs.getString("nama") != null) {
                        Tamu tamu = new Tamu(
                                rs.getString("nama"),
                                rs.getString("no_hp"),
                                rs.getString("no_identitas")
                        );
                        kamar.checkIn(tamu, rs.getInt("lama_inap"));
                    }
                    daftarKamar.add(kamar);
                }
            }

            String sqlTrx = "SELECT tr.id_transaksi, tr.nomor_kamar, k.tipe, t.nama, "
                    + "tr.lama_inap, tr.total_bayar, tr.waktu_check_in, tr.waktu_check_out, tr.status "
                    + "FROM transaksi tr "
                    + "JOIN kamar k ON tr.nomor_kamar = k.nomor_kamar "
                    + "JOIN tamu t ON tr.id_tamu = t.id_tamu "
                    + "ORDER BY tr.waktu_check_in ASC";
            try (PreparedStatement ps = conn.prepareStatement(sqlTrx);
                 ResultSet rs = ps.executeQuery()) {
                int maxNum = 0;
                while (rs.next()) {
                    String id = rs.getString("id_transaksi");
                    Timestamp tsIn = rs.getTimestamp("waktu_check_in");
                    Timestamp tsOut = rs.getTimestamp("waktu_check_out");
                    LocalDateTime dtIn = tsIn != null ? tsIn.toLocalDateTime() : LocalDateTime.now();
                    LocalDateTime dtOut = tsOut != null ? tsOut.toLocalDateTime() : null;

                    daftarTransaksi.add(new Transaksi(
                            id,
                            rs.getString("nomor_kamar"),
                            rs.getString("tipe"),
                            rs.getString("nama"),
                            rs.getInt("lama_inap"),
                            rs.getLong("total_bayar"),
                            dtIn,
                            dtOut,
                            rs.getString("status")
                    ));
                    maxNum = Math.max(maxNum, ekstrakNomorTrx(id));
                }
                urutanTransaksi = maxNum + 1;
            }

            String sqlTugas = "SELECT id_tugas, judul, selesai FROM tugas_harian ORDER BY id_tugas ASC";
            try (PreparedStatement ps = conn.prepareStatement(sqlTugas);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftarTugas.add(new TugasHarian(
                            rs.getInt("id_tugas"),
                            rs.getString("judul"),
                            rs.getBoolean("selesai")
                    ));
                }
            }

            String sqlCatatan = "SELECT isi FROM catatan_shift WHERE id_catatan = 1";
            try (PreparedStatement ps = conn.prepareStatement(sqlCatatan);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    catatanShift = rs.getString("isi");
                }
            }
        } catch (SQLException e) {
            dbConnected = false;
            if (daftarKamar.isEmpty()) {
                isiDataAwalOffline();
            }
        }
    }

    private int ekstrakNomorTrx(String id) {
        if (id == null) return 0;
        String digits = id.replaceAll("\\D+", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Kamar buatObjekKamar(String nomor, String tipe, int harga) {
        if ("Deluxe".equalsIgnoreCase(tipe)) {
            return new KamarDeluxe(nomor, harga);
        } else if ("Suite".equalsIgnoreCase(tipe)) {
            return new KamarSuite(nomor, harga);
        }
        return new KamarStandard(nomor, harga);
    }

    private void isiDataAwalOffline() {
        String[] nomor = {"101", "102", "103", "104", "201", "202", "203", "204", "301", "302", "303", "304"};
        for (int i = 0; i < nomor.length; i++) {
            String tipe = i < 4 ? "Standard" : (i < 8 ? "Deluxe" : "Suite");
            int harga = i < 4 ? 350000 : (i < 8 ? 550000 : 850000);
            daftarKamar.add(buatObjekKamar(nomor[i], tipe, harga));
        }

        prosesCheckInOffline(daftarKamar.get(1), new Tamu("Budi Santoso", "08123456789", "6371011203980001"), 2);
        prosesCheckInOffline(daftarKamar.get(6), new Tamu("Rina Maulida", "08529876543", "6372054408990002"), 3);

        daftarTugas.add(new TugasHarian(1, "Cek kesiapan housekeeping kamar 101 & 201", true));
        daftarTugas.add(new TugasHarian(2, "Konfirmasi sarapan tamu Deluxe kamar 203", false));
        daftarTugas.add(new TugasHarian(3, "Verifikasi pembayaran check-in shift pagi", false));
        daftarTugas.add(new TugasHarian(4, "Rekap laporan harian sebelum pergantian shift", false));

        catatanShift = "Shift Pagi:\n"
                + "- Kamar 102 (Budi Santoso) minta extra pillow.\n"
                + "- Kamar 203 (Rina Maulida) konfirmasi sarapan jam 07.30.\n"
                + "- AC kamar 301 sudah dicek teknisi, kondisi normal.";
    }

    public List<Kamar> getDaftarKamar() {
        return Collections.unmodifiableList(daftarKamar);
    }

    public List<Transaksi> getDaftarTransaksi() {
        return Collections.unmodifiableList(daftarTransaksi);
    }

    public List<TugasHarian> getDaftarTugas() {
        return Collections.unmodifiableList(daftarTugas);
    }

    public String getCatatanShift() {
        return catatanShift;
    }

    public void setCatatanShift(String isiBaru) {
        this.catatanShift = isiBaru;
        if (dbConnected) {
            String sql = "INSERT INTO catatan_shift (id_catatan, isi) VALUES (1, ?) "
                    + "ON DUPLICATE KEY UPDATE isi = VALUES(isi)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, isiBaru);
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public Kamar cariKamarByNomor(String nomor) {
        for (Kamar k : daftarKamar) {
            if (k.getNomor().equalsIgnoreCase(nomor.trim())) {
                return k;
            }
        }
        return null;
    }

    public boolean tambahKamar(String nomor, String tipe, int harga) {
        String cleanNo = nomor.trim();
        if (cleanNo.isEmpty() || harga <= 0 || cariKamarByNomor(cleanNo) != null) {
            return false;
        }
        if (dbConnected) {
            String sql = "INSERT INTO kamar (nomor_kamar, tipe, harga_per_malam, status) VALUES (?, ?, ?, 'Kosong')";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanNo);
                ps.setString(2, tipe);
                ps.setInt(3, harga);
                ps.executeUpdate();
                muatSemuaDariDatabase();
                return true;
            } catch (SQLException e) {
                return false;
            }
        }
        daftarKamar.add(buatObjekKamar(cleanNo, tipe, harga));
        return true;
    }

    public boolean updateHargaKamar(String nomor, int hargaBaru) {
        Kamar k = cariKamarByNomor(nomor);
        if (k == null || hargaBaru <= 0) {
            return false;
        }
        if (dbConnected) {
            String sql = "UPDATE kamar SET harga_per_malam = ? WHERE nomor_kamar = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, hargaBaru);
                ps.setString(2, k.getNomor());
                ps.executeUpdate();
                muatSemuaDariDatabase();
                return true;
            } catch (SQLException e) {
                return false;
            }
        }
        k.setHargaPerMalam(hargaBaru);
        return true;
    }

    public boolean hapusKamar(String nomor) {
        Kamar target = cariKamarByNomor(nomor);
        if (target == null || target.isTerisi()) {
            return false;
        }
        if (dbConnected) {
            String sql = "DELETE FROM kamar WHERE nomor_kamar = ? AND status = 'Kosong'";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, target.getNomor());
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    muatSemuaDariDatabase();
                    return true;
                }
                return false;
            } catch (SQLException e) {
                return false;
            }
        }
        return daftarKamar.remove(target);
    }

    public Transaksi prosesCheckIn(Kamar kamar, Tamu tamu, int lamaInap) {
        if (!dbConnected) {
            return prosesCheckInOffline(kamar, tamu, lamaInap);
        }

        long total = kamar.hitungTotalBiaya(lamaInap);
        String idTrx = String.format("TRX-%03d", urutanTransaksi++);

        // Bungkus insert tamu, transaksi, dan update status kamar dalam satu transaksi atomik.
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idTamu;
                String sqlTamu = "INSERT INTO tamu (nama, no_hp, no_identitas) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlTamu, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, tamu.getNama());
                    ps.setString(2, tamu.getNoHp());
                    ps.setString(3, tamu.getNoIdentitas());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        idTamu = keys.getInt(1);
                    }
                }

                String sqlTrx = "INSERT INTO transaksi (id_transaksi, nomor_kamar, id_tamu, lama_inap, total_bayar, status) "
                        + "VALUES (?, ?, ?, ?, ?, 'Aktif (Check-In)')";
                try (PreparedStatement ps = conn.prepareStatement(sqlTrx)) {
                    ps.setString(1, idTrx);
                    ps.setString(2, kamar.getNomor());
                    ps.setInt(3, idTamu);
                    ps.setInt(4, lamaInap);
                    ps.setLong(5, total);
                    ps.executeUpdate();
                }

                String sqlKamar = "UPDATE kamar SET status = 'Terisi' WHERE nomor_kamar = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlKamar)) {
                    ps.setString(1, kamar.getNomor());
                    ps.executeUpdate();
                }

                conn.commit();
                muatSemuaDariDatabase();
                return new Transaksi(idTrx, kamar.getNomor(), kamar.getTipe(), tamu.getNama(), lamaInap, total);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memproses Check-In ke MySQL: " + e.getMessage(), e);
        }
    }

    private Transaksi prosesCheckInOffline(Kamar kamar, Tamu tamu, int lamaInap) {
        kamar.checkIn(tamu, lamaInap);
        long total = kamar.hitungTotalBiaya(lamaInap);
        String id = String.format("TRX-%03d", urutanTransaksi++);
        Transaksi trx = new Transaksi(id, kamar.getNomor(), kamar.getTipe(), tamu.getNama(), lamaInap, total);
        daftarTransaksi.add(trx);
        return trx;
    }

    public void prosesCheckOut(Kamar kamar) {
        if (!dbConnected) {
            for (int i = daftarTransaksi.size() - 1; i >= 0; i--) {
                Transaksi trx = daftarTransaksi.get(i);
                if (trx.getNomorKamar().equals(kamar.getNomor()) && trx.isAktif()) {
                    trx.selesaikan();
                    break;
                }
            }
            kamar.checkOut();
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sqlTrx = "UPDATE transaksi SET status = 'Selesai (Check-Out)', waktu_check_out = CURRENT_TIMESTAMP "
                        + "WHERE nomor_kamar = ? AND status = 'Aktif (Check-In)'";
                try (PreparedStatement ps = conn.prepareStatement(sqlTrx)) {
                    ps.setString(1, kamar.getNomor());
                    ps.executeUpdate();
                }

                String sqlKamar = "UPDATE kamar SET status = 'Kosong' WHERE nomor_kamar = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlKamar)) {
                    ps.setString(1, kamar.getNomor());
                    ps.executeUpdate();
                }

                conn.commit();
                muatSemuaDariDatabase();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memproses Check-Out ke MySQL: " + e.getMessage(), e);
        }
    }

    public void tambahTugas(String judul) {
        if (dbConnected) {
            String sql = "INSERT INTO tugas_harian (judul, selesai) VALUES (?, 0)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, judul);
                ps.executeUpdate();
                muatSemuaDariDatabase();
                return;
            } catch (SQLException ignored) {}
        }
        daftarTugas.add(new TugasHarian(daftarTugas.size() + 1, judul, false));
    }

    public void toggleTugas(TugasHarian tugas, boolean selesai) {
        tugas.setSelesai(selesai);
        if (dbConnected && tugas.getId() > 0) {
            String sql = "UPDATE tugas_harian SET selesai = ? WHERE id_tugas = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setBoolean(1, selesai);
                ps.setInt(2, tugas.getId());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public int hitungKamarTerisi() {
        int count = 0;
        for (Kamar k : daftarKamar) {
            if (k.isTerisi()) count++;
        }
        return count;
    }

    public int hitungKamarKosong() {
        return daftarKamar.size() - hitungKamarTerisi();
    }

    public long getTotalPendapatan() {
        long total = 0;
        for (Transaksi t : daftarTransaksi) {
            total += t.getTotalBayar();
        }
        return total;
    }

    public void exportLaporanCsv(File file) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("ID Transaksi,No. Kamar,Tipe,Nama Tamu,Waktu Check-In,Lama Inap (Malam),Total Bayar,Status");
            bw.newLine();
            for (Transaksi t : daftarTransaksi) {
                bw.write(String.format("%s,%s,%s,\"%s\",%s,%d,%d,%s",
                        t.getIdTransaksi(),
                        t.getNomorKamar(),
                        t.getTipeKamar(),
                        t.getNamaTamu().replace("\"", "\"\""),
                        t.getWaktuCheckInFormatted(),
                        t.getLamaInap(),
                        t.getTotalBayar(),
                        t.getStatus()));
                bw.newLine();
            }
        }
    }
}
