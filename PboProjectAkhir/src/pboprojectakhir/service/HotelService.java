package pboprojectakhir.service;

import pboprojectakhir.db.DatabaseConnection;
import pboprojectakhir.model.*;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Mengelola operasional hotel dengan persistensi MySQL JDBC.
 * Beralih ke mode in-memory jika server MySQL belum aktif atau driver belum terpasang.
 */
public class HotelService {
    public static final int MAX_NOMOR_KAMAR = 10;
    public static final int MAX_NAMA_TAMU = 100;
    public static final int MAX_NO_HP = 30;
    public static final int MAX_NO_IDENTITAS = 50;
    public static final int MAX_JUDUL_TUGAS = 255;
    public static final int MAX_HARGA_KAMAR = 100_000_000;

    private final List<Kamar> daftarKamar = new ArrayList<>();
    private final List<Transaksi> daftarTransaksi = new ArrayList<>();
    private final List<TugasHarian> daftarTugas = new ArrayList<>();
    private String catatanShift = "";
    private String lastError = "";
    private int urutanTransaksi = 1;
    private boolean dbConnected = false;

    public HotelService() {
        if (DatabaseConnection.testConnection()) {
            dbConnected = true;
            if (!siapkanDanMuatDatabase()) {
                dbConnected = false;
                isiDataAwalOffline();
            }
        } else {
            dbConnected = false;
            lastError = DatabaseConnection.getLastError();
            isiDataAwalOffline();
        }
    }

    public boolean isDbConnected() {
        return dbConnected;
    }

    public String getLastError() {
        return lastError;
    }

    public void clearLastError() {
        lastError = "";
    }

    public String getStatusKoneksi() {
        return dbConnected ? "MySQL Terhubung" : "Mode Offline (In-Memory)";
    }

    public boolean reconnectDatabase() {
        if (!DatabaseConnection.testConnection()) {
            dbConnected = false;
            lastError = DatabaseConnection.getLastError();
            return false;
        }
        dbConnected = true;
        if (!siapkanDanMuatDatabase()) {
            dbConnected = false;
            return false;
        }
        lastError = "";
        return true;
    }

    private boolean siapkanDanMuatDatabase() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            pastikanSkemaSiap(conn);
        } catch (SQLException e) {
            lastError = "Gagal menyiapkan skema MySQL: " + e.getMessage();
            return false;
        }
        return muatSemuaDariDatabase();
    }

    /**
     * Migrasi skema MySQL secara idempoten agar instalasi lama langsung mendukung
     * peran staf, hash password SHA-256, dan status housekeeping kamar.
     */
    public static synchronized void pastikanSkemaSiap(Connection conn) throws SQLException {
        if (conn == null) {
            return;
        }

        Long passwordMaxLen = queryColumnMaxLength(conn, "users", "password");
        if (passwordMaxLen != null) {
            if (!kolomAda(conn, "users", "role")) {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(
                            "ALTER TABLE users ADD COLUMN role ENUM('ADMIN','RESEPSIONIS') NOT NULL DEFAULT 'ADMIN'"
                    );
                }
            }
            if (passwordMaxLen < 128) {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate("ALTER TABLE users MODIFY COLUMN password VARCHAR(128) NOT NULL");
                }
            }

            List<Object[]> legacyUsers = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT id_user, password FROM users");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idUser = rs.getInt("id_user");
                    String stored = rs.getString("password");
                    if (stored != null && !PasswordUtil.isHashed(stored)) {
                        legacyUsers.add(new Object[]{idUser, stored});
                    }
                }
            }
            if (!legacyUsers.isEmpty()) {
                try (PreparedStatement psUpd = conn.prepareStatement("UPDATE users SET password = ? WHERE id_user = ?")) {
                    for (Object[] row : legacyUsers) {
                        psUpd.setString(1, PasswordUtil.hash((String) row[1]));
                        psUpd.setInt(2, (Integer) row[0]);
                        psUpd.executeUpdate();
                    }
                }
            }

            boolean resepsionisAda;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM users WHERE username = 'resepsionis' LIMIT 1");
                 ResultSet rs = ps.executeQuery()) {
                resepsionisAda = rs.next();
            }
            if (!resepsionisAda) {
                String sqlInsert = "INSERT IGNORE INTO users (username, password, nama_lengkap, role) "
                        + "VALUES ('resepsionis', ?, 'Resepsionis Shift', 'RESEPSIONIS')";
                try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                    ps.setString(1, PasswordUtil.hash("resepsionis123"));
                    ps.executeUpdate();
                }
            }
        }

        String statusType = queryColumnType(conn, "kamar", "status");
        if (statusType != null
                && (!statusType.contains("Perlu Dibersihkan") || !statusType.contains("Perbaikan"))) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate(
                        "ALTER TABLE kamar MODIFY COLUMN status "
                                + "ENUM('Kosong','Terisi','Perlu Dibersihkan','Perbaikan') NOT NULL DEFAULT 'Kosong'"
                );
            }
        }
    }

    private static boolean kolomAda(Connection conn, String tableName, String columnName) throws SQLException {
        String sql = "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Long queryColumnMaxLength(Connection conn, String tableName, String columnName) throws SQLException {
        String sql = "SELECT CHARACTER_MAXIMUM_LENGTH FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                return null;
            }
        }
    }

    private static String queryColumnType(Connection conn, String tableName, String columnName) throws SQLException {
        String sql = "SELECT COLUMN_TYPE FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
                return null;
            }
        }
    }

    public static String validasiNomorKamar(String nomor) {
        if (nomor == null || nomor.trim().isEmpty()) {
            return "Nomor kamar wajib diisi.";
        }
        String clean = nomor.trim();
        if (clean.length() > MAX_NOMOR_KAMAR) {
            return "Nomor kamar maksimal " + MAX_NOMOR_KAMAR + " karakter.";
        }
        if (!clean.matches("^[A-Za-z0-9-]+$")) {
            return "Nomor kamar hanya boleh berisi huruf, angka, atau tanda hubung (-).";
        }
        return null;
    }

    public static String validasiHarga(int harga) {
        if (harga <= 0) {
            return "Harga kamar harus lebih dari 0.";
        }
        if (harga > MAX_HARGA_KAMAR) {
            return "Harga kamar melebihi batas maksimum.";
        }
        return null;
    }

    public static String validasiTamu(String nama, String noHp, String noIdentitas) {
        if (nama == null || nama.trim().isEmpty()) {
            return "Nama tamu wajib diisi.";
        }
        if (nama.trim().length() > MAX_NAMA_TAMU) {
            return "Nama tamu maksimal " + MAX_NAMA_TAMU + " karakter.";
        }
        String hp = noHp == null ? "" : noHp.trim();
        if (hp.isEmpty()) {
            return "No. HP wajib diisi.";
        }
        if (!hp.matches("^[0-9]+$")) {
            return "No. HP harus berupa angka saja (0-9).";
        }
        if (hp.length() < 8 || hp.length() > MAX_NO_HP) {
            return "Panjang No. HP harus antara 8 hingga " + MAX_NO_HP + " digit.";
        }
        if (noIdentitas != null && noIdentitas.trim().length() > MAX_NO_IDENTITAS) {
            return "No. KTP / ID maksimal " + MAX_NO_IDENTITAS + " karakter.";
        }
        return null;
    }

    public static String validasiJudulTugas(String judul) {
        if (judul == null || judul.trim().isEmpty()) {
            return "Judul tugas tidak boleh kosong.";
        }
        if (judul.trim().length() > MAX_JUDUL_TUGAS) {
            return "Judul tugas maksimal " + MAX_JUDUL_TUGAS + " karakter.";
        }
        return null;
    }

    public static Pengguna autentikasiPengguna(String username, String password) {
        String user = username == null ? "" : username.trim();
        String pass = password == null ? "" : password;
        if (user.isEmpty() || pass.isEmpty()) {
            return null;
        }
        if (DatabaseConnection.testConnection()) {
            String sql = "SELECT id_user, username, password, nama_lengkap, role FROM users WHERE username = ? LIMIT 1";
            try (Connection conn = DatabaseConnection.getConnection()) {
                pastikanSkemaSiap(conn);
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, user);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int idUser = rs.getInt("id_user");
                            String dbUser = rs.getString("username");
                            String storedPass = rs.getString("password");
                            String namaLengkap = rs.getString("nama_lengkap");
                            String role = rs.getString("role");
                            if (!PasswordUtil.matches(pass, storedPass)) {
                                return null;
                            }
                            if (!PasswordUtil.isHashed(storedPass)) {
                                String upgradeSql = "UPDATE users SET password = ? WHERE id_user = ?";
                                try (PreparedStatement psUpd = conn.prepareStatement(upgradeSql)) {
                                    psUpd.setString(1, PasswordUtil.hash(pass));
                                    psUpd.setInt(2, idUser);
                                    psUpd.executeUpdate();
                                }
                            }
                            return buatObjekPengguna(idUser, dbUser, namaLengkap, role);
                        }
                        return null;
                    }
                }
            } catch (SQLException e) {
                return null;
            }
        }
        if ("admin".equals(user) && "admin123".equals(pass)) {
            return new Admin(0, "admin", "Administrator Hotel");
        }
        if ("resepsionis".equals(user) && "resepsionis123".equals(pass)) {
            return new Resepsionis(0, "resepsionis", "Resepsionis Shift");
        }
        return null;
    }

    private static Pengguna buatObjekPengguna(int idUser, String username, String namaLengkap, String role) {
        if ("RESEPSIONIS".equalsIgnoreCase(role)) {
            return new Resepsionis(idUser, username, namaLengkap);
        }
        return new Admin(idUser, username, namaLengkap);
    }

    public static boolean autentikasi(String username, String password) {
        return autentikasiPengguna(username, password) != null;
    }

    public boolean reloadData() {
        if (dbConnected) {
            return muatSemuaDariDatabase();
        }
        return true;
    }

    private boolean muatSemuaDariDatabase() {
        List<Kamar> tempKamar = new ArrayList<>();
        List<Transaksi> tempTrx = new ArrayList<>();
        List<TugasHarian> tempTugas = new ArrayList<>();
        String tempCatatan = "";
        int maxNum = 0;

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlKamar = "SELECT k.nomor_kamar, k.tipe, k.harga_per_malam, k.status, "
                    + "t.id_tamu, t.nama, t.no_hp, t.no_identitas, tr.lama_inap "
                    + "FROM kamar k "
                    + "LEFT JOIN transaksi tr ON k.nomor_kamar = tr.nomor_kamar AND tr.status = 'Aktif (Check-In)' "
                    + "LEFT JOIN tamu t ON tr.id_tamu = t.id_tamu "
                    + "ORDER BY k.nomor_kamar ASC";
            Set<String> seenRooms = new HashSet<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlKamar);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String nomorKamar = rs.getString("nomor_kamar");
                    if (nomorKamar == null || !seenRooms.add(nomorKamar.toUpperCase())) {
                        continue;
                    }
                    Kamar kamar = buatObjekKamar(
                            nomorKamar,
                            rs.getString("tipe"),
                            rs.getInt("harga_per_malam")
                    );
                    StatusKamar statusKamar = StatusKamar.fromDb(rs.getString("status"));
                    if (statusKamar == StatusKamar.TERISI && rs.getString("nama") != null) {
                        Tamu tamu = new Tamu(
                                rs.getInt("id_tamu"),
                                rs.getString("nama"),
                                rs.getString("no_hp"),
                                rs.getString("no_identitas")
                        );
                        kamar.checkIn(tamu, Math.max(1, rs.getInt("lama_inap")));
                    } else if (statusKamar != StatusKamar.TERISI) {
                        kamar.setStatus(statusKamar);
                    }
                    tempKamar.add(kamar);
                }
            }

            String sqlTrx = "SELECT tr.id_transaksi, tr.nomor_kamar, k.tipe, k.harga_per_malam, "
                    + "t.nama, t.no_hp, t.no_identitas, "
                    + "tr.lama_inap, tr.total_bayar, tr.waktu_check_in, tr.waktu_check_out, tr.status "
                    + "FROM transaksi tr "
                    + "JOIN kamar k ON tr.nomor_kamar = k.nomor_kamar "
                    + "JOIN tamu t ON tr.id_tamu = t.id_tamu "
                    + "ORDER BY tr.waktu_check_in ASC, tr.id_transaksi ASC";
            try (PreparedStatement ps = conn.prepareStatement(sqlTrx);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("id_transaksi");
                    Timestamp tsIn = rs.getTimestamp("waktu_check_in");
                    Timestamp tsOut = rs.getTimestamp("waktu_check_out");
                    LocalDateTime dtIn = tsIn != null ? tsIn.toLocalDateTime() : LocalDateTime.now();
                    LocalDateTime dtOut = tsOut != null ? tsOut.toLocalDateTime() : null;

                    tempTrx.add(new Transaksi(
                            id,
                            rs.getString("nomor_kamar"),
                            rs.getString("tipe"),
                            rs.getString("nama"),
                            rs.getString("no_hp"),
                            rs.getString("no_identitas"),
                            rs.getLong("harga_per_malam"),
                            rs.getInt("lama_inap"),
                            rs.getLong("total_bayar"),
                            dtIn,
                            dtOut,
                            rs.getString("status")
                    ));
                    maxNum = Math.max(maxNum, ekstrakNomorTrx(id));
                }
            }

            String sqlTugas = "SELECT id_tugas, judul, selesai FROM tugas_harian ORDER BY id_tugas ASC";
            try (PreparedStatement ps = conn.prepareStatement(sqlTugas);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tempTugas.add(new TugasHarian(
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
                    String isi = rs.getString("isi");
                    tempCatatan = isi == null ? "" : isi;
                }
            }

            daftarKamar.clear();
            daftarKamar.addAll(tempKamar);
            daftarTransaksi.clear();
            daftarTransaksi.addAll(tempTrx);
            daftarTugas.clear();
            daftarTugas.addAll(tempTugas);
            catatanShift = tempCatatan;
            urutanTransaksi = maxNum + 1;
            lastError = "";
            return true;
        } catch (SQLException e) {
            lastError = "Gagal memuat data MySQL: " + e.getMessage();
            return false;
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
        daftarKamar.clear();
        daftarTransaksi.clear();
        daftarTugas.clear();
        urutanTransaksi = 1;

        String[] nomor = {"101", "102", "103", "104", "201", "202", "203", "204", "301", "302", "303", "304"};
        for (int i = 0; i < nomor.length; i++) {
            String tipe = i < 4 ? "Standard" : (i < 8 ? "Deluxe" : "Suite");
            int harga = i < 4 ? 350000 : (i < 8 ? 550000 : 850000);
            daftarKamar.add(buatObjekKamar(nomor[i], tipe, harga));
        }

        prosesCheckInOffline(daftarKamar.get(1), new Tamu(1, "Budi Santoso", "08123456789", "6371011203980001"), 2);
        prosesCheckInOffline(daftarKamar.get(6), new Tamu(2, "Rina Maulida", "08529876543", "6372054408990002"), 3);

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

    public boolean setCatatanShift(String isiBaru) {
        String safeText = isiBaru == null ? "" : isiBaru;
        if (dbConnected) {
            String sql = "INSERT INTO catatan_shift (id_catatan, isi) VALUES (1, ?) "
                    + "ON DUPLICATE KEY UPDATE isi = VALUES(isi)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, safeText);
                ps.executeUpdate();
                this.catatanShift = safeText;
                lastError = "";
                return true;
            } catch (SQLException e) {
                lastError = "Gagal menyimpan catatan shift ke MySQL: " + e.getMessage();
                return false;
            }
        }
        this.catatanShift = safeText;
        lastError = "";
        return true;
    }

    public Kamar cariKamarByNomor(String nomor) {
        if (nomor == null) return null;
        String clean = nomor.trim();
        for (Kamar k : daftarKamar) {
            if (k.getNomor().equalsIgnoreCase(clean)) {
                return k;
            }
        }
        return null;
    }

    public Transaksi cariTransaksiById(String idTransaksi) {
        if (idTransaksi == null) return null;
        String clean = idTransaksi.trim();
        for (int i = daftarTransaksi.size() - 1; i >= 0; i--) {
            Transaksi t = daftarTransaksi.get(i);
            if (t.getIdTransaksi().equalsIgnoreCase(clean)) {
                return t;
            }
        }
        return null;
    }

    public Transaksi getTransaksiAktifByKamar(String nomorKamar) {
        if (nomorKamar == null) return null;
        String clean = nomorKamar.trim();
        for (int i = daftarTransaksi.size() - 1; i >= 0; i--) {
            Transaksi t = daftarTransaksi.get(i);
            if (t.isAktif() && t.getNomorKamar().equalsIgnoreCase(clean)) {
                return t;
            }
        }
        return null;
    }

    public long getTagihanAktifKamar(Kamar kamar) {
        if (kamar == null) return 0L;
        Transaksi aktif = getTransaksiAktifByKamar(kamar.getNomor());
        if (aktif != null) {
            return aktif.getTotalBayar();
        }
        return kamar.getLamaInap() > 0 ? kamar.hitungTotalBiaya(kamar.getLamaInap()) : 0L;
    }

    private boolean cekAksesMasterKamar(Pengguna pengguna) {
        if (pengguna == null || !pengguna.bolehKelolaMasterKamar()) {
            lastError = "Akses ditolak: fitur ini khusus peran Admin.";
            return false;
        }
        return true;
    }

    public boolean tambahKamar(Pengguna pengguna, String nomor, String tipe, int harga) {
        if (!cekAksesMasterKamar(pengguna)) {
            return false;
        }
        return tambahKamar(nomor, tipe, harga);
    }

    public boolean tambahKamar(String nomor, String tipe, int harga) {
        String errNo = validasiNomorKamar(nomor);
        if (errNo != null) {
            lastError = errNo;
            return false;
        }
        String errHarga = validasiHarga(harga);
        if (errHarga != null) {
            lastError = errHarga;
            return false;
        }
        if (!"Standard".equals(tipe) && !"Deluxe".equals(tipe) && !"Suite".equals(tipe)) {
            lastError = "Tipe kamar tidak dikenali.";
            return false;
        }
        String cleanNo = nomor.trim();
        if (cariKamarByNomor(cleanNo) != null) {
            lastError = "Nomor kamar " + cleanNo + " sudah terdaftar.";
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
                lastError = "";
                return muatSemuaDariDatabase();
            } catch (SQLException e) {
                lastError = "Gagal menambah kamar ke MySQL: " + e.getMessage();
                return false;
            }
        }
        daftarKamar.add(buatObjekKamar(cleanNo, tipe, harga));
        lastError = "";
        return true;
    }

    public boolean updateHargaKamar(Pengguna pengguna, String nomor, int hargaBaru) {
        if (!cekAksesMasterKamar(pengguna)) {
            return false;
        }
        return updateHargaKamar(nomor, hargaBaru);
    }

    public boolean updateHargaKamar(String nomor, int hargaBaru) {
        Kamar k = cariKamarByNomor(nomor);
        if (k == null) {
            lastError = "Kamar tidak ditemukan.";
            return false;
        }
        if (k.isTerisi()) {
            lastError = "Harga kamar tidak dapat diubah saat kamar sedang terisi.";
            return false;
        }
        String errHarga = validasiHarga(hargaBaru);
        if (errHarga != null) {
            lastError = errHarga;
            return false;
        }
        if (dbConnected) {
            String sql = "UPDATE kamar SET harga_per_malam = ? WHERE nomor_kamar = ? AND status <> 'Terisi'";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, hargaBaru);
                ps.setString(2, k.getNomor());
                int affected = ps.executeUpdate();
                if (affected == 0) {
                    muatSemuaDariDatabase();
                    lastError = "Harga kamar tidak dapat diubah saat kamar sedang terisi.";
                    return false;
                }
                lastError = "";
                return muatSemuaDariDatabase();
            } catch (SQLException e) {
                lastError = "Gagal memperbarui harga kamar di MySQL: " + e.getMessage();
                return false;
            }
        }
        k.setHargaPerMalam(hargaBaru);
        lastError = "";
        return true;
    }

    public boolean hapusKamar(Pengguna pengguna, String nomor) {
        if (!cekAksesMasterKamar(pengguna)) {
            return false;
        }
        return hapusKamar(nomor);
    }

    public boolean hapusKamar(String nomor) {
        Kamar target = cariKamarByNomor(nomor);
        if (target == null) {
            lastError = "Kamar tidak ditemukan.";
            return false;
        }
        if (target.isTerisi() || memilikiRiwayatTransaksi(target.getNomor())) {
            lastError = "Kamar sedang terisi atau sudah memiliki riwayat transaksi.";
            return false;
        }
        if (dbConnected) {
            String sql = "DELETE FROM kamar WHERE nomor_kamar = ? AND status <> 'Terisi'";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, target.getNomor());
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    lastError = "";
                    return muatSemuaDariDatabase();
                }
                lastError = "Kamar sedang terisi atau sudah memiliki riwayat transaksi.";
                return false;
            } catch (SQLException e) {
                lastError = "Kamar sedang terisi atau sudah memiliki riwayat transaksi.";
                return false;
            }
        }
        daftarKamar.remove(target);
        lastError = "";
        return true;
    }

    private boolean memilikiRiwayatTransaksi(String nomorKamar) {
        for (Transaksi t : daftarTransaksi) {
            if (t.getNomorKamar().equalsIgnoreCase(nomorKamar)) {
                return true;
            }
        }
        return false;
    }

    public boolean tandaiKamarSiap(Pengguna pengguna, Kamar kamar) {
        Kamar target = kamar == null ? null : cariKamarByNomor(kamar.getNomor());
        if (target == null) {
            lastError = "Kamar tidak ditemukan.";
            return false;
        }
        if (target.getStatus() == StatusKamar.PERBAIKAN && !cekAksesMasterKamar(pengguna)) {
            return false;
        }
        return tandaiKamarSiap(target);
    }

    public boolean tandaiKamarSiap(Kamar kamar) {
        Kamar target = kamar == null ? null : cariKamarByNomor(kamar.getNomor());
        if (target == null) {
            lastError = "Kamar tidak ditemukan.";
            return false;
        }
        if (target.getStatus() != StatusKamar.PERLU_DIBERSIHKAN && target.getStatus() != StatusKamar.PERBAIKAN) {
            lastError = "Kamar " + target.getNomor() + " tidak dalam status Perlu Dibersihkan atau Perbaikan.";
            return false;
        }
        if (dbConnected) {
            String sql = "UPDATE kamar SET status = 'Kosong' "
                    + "WHERE nomor_kamar = ? AND status IN ('Perlu Dibersihkan', 'Perbaikan')";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, target.getNomor());
                int affected = ps.executeUpdate();
                if (affected == 0) {
                    muatSemuaDariDatabase();
                    lastError = "Status kamar sudah berubah. Data telah dimuat ulang.";
                    return false;
                }
                lastError = "";
                return muatSemuaDariDatabase();
            } catch (SQLException e) {
                lastError = "Gagal memperbarui status kamar di MySQL: " + e.getMessage();
                return false;
            }
        }
        target.tandaiSiap();
        if (target != kamar) {
            kamar.tandaiSiap();
        }
        lastError = "";
        return true;
    }

    public boolean setModePerbaikan(Pengguna pengguna, Kamar kamar, boolean perbaikan) {
        if (!cekAksesMasterKamar(pengguna)) {
            return false;
        }
        return setModePerbaikan(kamar, perbaikan);
    }

    public boolean setModePerbaikan(Kamar kamar, boolean perbaikan) {
        Kamar target = kamar == null ? null : cariKamarByNomor(kamar.getNomor());
        if (target == null) {
            lastError = "Kamar tidak ditemukan.";
            return false;
        }
        if (target.isTerisi()) {
            lastError = "Kamar yang sedang terisi tidak dapat diubah ke mode perbaikan.";
            return false;
        }
        if (perbaikan) {
            if (target.getStatus() == StatusKamar.PERBAIKAN) {
                lastError = "Kamar " + target.getNomor() + " sudah dalam status Perbaikan.";
                return false;
            }
            if (dbConnected) {
                String sql = "UPDATE kamar SET status = 'Perbaikan' "
                        + "WHERE nomor_kamar = ? AND status IN ('Kosong', 'Perlu Dibersihkan')";
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, target.getNomor());
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        muatSemuaDariDatabase();
                        lastError = "Status kamar berubah dan tidak dapat masuk mode perbaikan.";
                        return false;
                    }
                    lastError = "";
                    return muatSemuaDariDatabase();
                } catch (SQLException e) {
                    lastError = "Gagal mengaktifkan mode perbaikan di MySQL: " + e.getMessage();
                    return false;
                }
            }
            target.setStatus(StatusKamar.PERBAIKAN);
            if (target != kamar) {
                kamar.setStatus(StatusKamar.PERBAIKAN);
            }
            lastError = "";
            return true;
        } else {
            if (target.getStatus() != StatusKamar.PERBAIKAN) {
                lastError = "Kamar " + target.getNomor() + " tidak dalam status Perbaikan.";
                return false;
            }
            if (dbConnected) {
                String sql = "UPDATE kamar SET status = 'Kosong' WHERE nomor_kamar = ? AND status = 'Perbaikan'";
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, target.getNomor());
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        muatSemuaDariDatabase();
                        lastError = "Status kamar sudah berubah. Data telah dimuat ulang.";
                        return false;
                    }
                    lastError = "";
                    return muatSemuaDariDatabase();
                } catch (SQLException e) {
                    lastError = "Gagal menyelesaikan mode perbaikan di MySQL: " + e.getMessage();
                    return false;
                }
            }
            target.tandaiSiap();
            if (target != kamar) {
                kamar.tandaiSiap();
            }
            lastError = "";
            return true;
        }
    }

    public boolean updateTamuAktif(Kamar kamar, String nama, String noHp, String noIdentitas) {
        if (kamar == null || !kamar.isTerisi() || kamar.getTamuAktif() == null) {
            lastError = "Kamar tidak memiliki tamu aktif.";
            return false;
        }
        String err = validasiTamu(nama, noHp, noIdentitas);
        if (err != null) {
            lastError = err;
            return false;
        }
        String cleanNama = nama.trim();
        String cleanHp = noHp.trim();
        String cleanId = (noIdentitas == null || noIdentitas.isBlank()) ? "-" : noIdentitas.trim();
        Tamu tamuAktif = kamar.getTamuAktif();

        if (dbConnected) {
            try (Connection conn = DatabaseConnection.getConnection()) {
                int idTamu = tamuAktif.getIdTamu();
                if (idTamu <= 0) {
                    String findSql = "SELECT id_tamu FROM transaksi WHERE nomor_kamar = ? AND status = 'Aktif (Check-In)' LIMIT 1";
                    try (PreparedStatement psFind = conn.prepareStatement(findSql)) {
                        psFind.setString(1, kamar.getNomor());
                        try (ResultSet rs = psFind.executeQuery()) {
                            if (rs.next()) {
                                idTamu = rs.getInt("id_tamu");
                            }
                        }
                    }
                }
                if (idTamu <= 0) {
                    lastError = "ID tamu aktif tidak ditemukan di database.";
                    return false;
                }
                String sql = "UPDATE tamu SET nama = ?, no_hp = ?, no_identitas = ? WHERE id_tamu = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, cleanNama);
                    ps.setString(2, cleanHp);
                    ps.setString(3, cleanId);
                    ps.setInt(4, idTamu);
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        lastError = "Data tamu tidak ditemukan di database.";
                        return false;
                    }
                }
                lastError = "";
                return muatSemuaDariDatabase();
            } catch (SQLException e) {
                lastError = "Gagal memperbarui data tamu ke MySQL: " + e.getMessage();
                return false;
            }
        }

        tamuAktif.setNama(cleanNama);
        tamuAktif.setNoHp(cleanHp);
        tamuAktif.setNoIdentitas(cleanId);
        Transaksi aktif = getTransaksiAktifByKamar(kamar.getNomor());
        if (aktif != null) {
            aktif.setNamaTamu(cleanNama);
            aktif.setNoHpTamu(cleanHp);
            aktif.setNoIdentitasTamu(cleanId);
        }
        lastError = "";
        return true;
    }

    public Transaksi prosesCheckIn(Kamar kamar, Tamu tamu, int lamaInap) {
        if (kamar == null) {
            throw new IllegalArgumentException("Kamar harus dipilih.");
        }
        if (!kamar.isKosong()) {
            throw new IllegalStateException(
                    "Kamar " + kamar.getNomor() + " belum siap ditempati (status: " + kamar.getStatus().getLabel() + ")."
            );
        }
        if (tamu == null) {
            throw new IllegalArgumentException("Data tamu wajib diisi.");
        }
        String err = validasiTamu(tamu.getNama(), tamu.getNoHp(), tamu.getNoIdentitas());
        if (err != null) {
            throw new IllegalArgumentException(err);
        }
        if (lamaInap < 1 || lamaInap > 365) {
            throw new IllegalArgumentException("Lama inap harus antara 1 hingga 365 malam.");
        }

        Tamu cleanTamu = new Tamu(tamu.getNama(), tamu.getNoHp(), tamu.getNoIdentitas());
        if (!dbConnected) {
            return prosesCheckInOffline(kamar, cleanTamu, lamaInap);
        }

        long total = kamar.hitungTotalBiaya(lamaInap);

        // Kunci status kamar terlebih dahulu agar double check-in antar sesi ditolak atomik.
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sqlKamar = "UPDATE kamar SET status = 'Terisi' WHERE nomor_kamar = ? AND status = 'Kosong'";
                try (PreparedStatement ps = conn.prepareStatement(sqlKamar)) {
                    ps.setString(1, kamar.getNomor());
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        conn.rollback();
                        muatSemuaDariDatabase();
                        throw new IllegalStateException(
                                "Kamar " + kamar.getNomor() + " sudah tidak kosong. Data telah dimuat ulang."
                        );
                    }
                }

                int nextNum = urutanTransaksi;
                String sqlMax = "SELECT COALESCE(MAX(CAST(SUBSTRING(id_transaksi, 5) AS UNSIGNED)), 0) + 1 "
                        + "FROM transaksi WHERE id_transaksi REGEXP '^TRX-[0-9]+$'";
                try (PreparedStatement psMax = conn.prepareStatement(sqlMax);
                     ResultSet rsMax = psMax.executeQuery()) {
                    if (rsMax.next()) {
                        nextNum = Math.max(1, rsMax.getInt(1));
                    }
                }
                String idTrx = String.format("TRX-%03d", nextNum);

                int idTamu;
                String sqlTamu = "INSERT INTO tamu (nama, no_hp, no_identitas) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlTamu, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, cleanTamu.getNama());
                    ps.setString(2, cleanTamu.getNoHp());
                    ps.setString(3, cleanTamu.getNoIdentitas());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal memperoleh ID tamu baru.");
                        }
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

                conn.commit();
                lastError = "";
                muatSemuaDariDatabase();
                Transaksi loaded = cariTransaksiById(idTrx);
                if (loaded != null) {
                    return loaded;
                }
                return new Transaksi(
                        idTrx, kamar.getNomor(), kamar.getTipe(),
                        cleanTamu.getNama(), cleanTamu.getNoHp(), cleanTamu.getNoIdentitas(),
                        kamar.getHargaPerMalam(), lamaInap, total,
                        LocalDateTime.now(), null, "Aktif (Check-In)"
                );
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {}
                throw ex;
            }
        } catch (SQLException e) {
            lastError = "Gagal memproses Check-In ke MySQL: " + e.getMessage();
            throw new RuntimeException(lastError, e);
        }
    }

    private Transaksi prosesCheckInOffline(Kamar kamar, Tamu tamu, int lamaInap) {
        if (!kamar.isKosong()) {
            throw new IllegalStateException(
                    "Kamar " + kamar.getNomor() + " belum siap ditempati (status: " + kamar.getStatus().getLabel() + ")."
            );
        }
        kamar.checkIn(tamu, lamaInap);
        long total = kamar.hitungTotalBiaya(lamaInap);
        String id = String.format("TRX-%03d", urutanTransaksi++);
        Transaksi trx = new Transaksi(
                id, kamar.getNomor(), kamar.getTipe(),
                tamu.getNama(), tamu.getNoHp(), tamu.getNoIdentitas(),
                kamar.getHargaPerMalam(), lamaInap, total,
                LocalDateTime.now(), null, "Aktif (Check-In)"
        );
        daftarTransaksi.add(trx);
        lastError = "";
        return trx;
    }

    public Transaksi perpanjangInap(Kamar kamar, int tambahanMalam) {
        if (kamar == null || !kamar.isTerisi()) {
            throw new IllegalStateException("Kamar sedang tidak terisi atau tidak ditemukan.");
        }
        if (tambahanMalam < 1 || tambahanMalam > 90) {
            throw new IllegalArgumentException("Tambahan lama inap harus antara 1 hingga 90 malam.");
        }
        Transaksi aktif = getTransaksiAktifByKamar(kamar.getNomor());
        if (aktif == null) {
            throw new IllegalStateException("Transaksi aktif untuk kamar " + kamar.getNomor() + " tidak ditemukan.");
        }
        int lamaSaatIni = aktif.getLamaInap() > 0 ? aktif.getLamaInap() : kamar.getLamaInap();
        int lamaBaru = lamaSaatIni + tambahanMalam;
        if (lamaBaru > 365) {
            throw new IllegalArgumentException("Total lama inap maksimal 365 malam.");
        }
        long totalBaru = kamar.hitungTotalBiaya(lamaBaru);

        if (!dbConnected) {
            Tamu tamuAktif = kamar.getTamuAktif();
            if (tamuAktif != null) {
                kamar.checkIn(tamuAktif, lamaBaru);
            }
            aktif.perbaruiInap(lamaBaru, totalBaru);
            lastError = "";
            return aktif;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "UPDATE transaksi SET lama_inap = ?, total_bayar = ? "
                        + "WHERE id_transaksi = ? AND status = 'Aktif (Check-In)'";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, lamaBaru);
                    ps.setLong(2, totalBaru);
                    ps.setString(3, aktif.getIdTransaksi());
                    int affected = ps.executeUpdate();
                    if (affected != 1) {
                        conn.rollback();
                        muatSemuaDariDatabase();
                        throw new IllegalStateException(
                                "Transaksi aktif untuk kamar " + kamar.getNomor()
                                        + " tidak ditemukan atau sudah selesai. Data telah dimuat ulang."
                        );
                    }
                }

                conn.commit();
                lastError = "";
                muatSemuaDariDatabase();
                Transaksi updated = cariTransaksiById(aktif.getIdTransaksi());
                if (updated != null) {
                    return updated;
                }
                aktif.perbaruiInap(lamaBaru, totalBaru);
                return aktif;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {}
                throw ex;
            }
        } catch (SQLException e) {
            lastError = "Gagal memperpanjang inap di MySQL: " + e.getMessage();
            throw new RuntimeException(lastError, e);
        }
    }

    public void prosesCheckOut(Kamar kamar) {
        if (kamar == null || !kamar.isTerisi()) {
            throw new IllegalStateException("Kamar sedang kosong atau tidak ditemukan.");
        }
        if (!dbConnected) {
            for (int i = daftarTransaksi.size() - 1; i >= 0; i--) {
                Transaksi trx = daftarTransaksi.get(i);
                if (trx.getNomorKamar().equalsIgnoreCase(kamar.getNomor()) && trx.isAktif()) {
                    trx.selesaikan();
                    break;
                }
            }
            kamar.checkOut();
            lastError = "";
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sqlKamar = "UPDATE kamar SET status = 'Perlu Dibersihkan' "
                        + "WHERE nomor_kamar = ? AND status = 'Terisi'";
                try (PreparedStatement ps = conn.prepareStatement(sqlKamar)) {
                    ps.setString(1, kamar.getNomor());
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        conn.rollback();
                        muatSemuaDariDatabase();
                        throw new IllegalStateException(
                                "Kamar " + kamar.getNomor() + " sudah tidak berstatus terisi. Data telah dimuat ulang."
                        );
                    }
                }

                String sqlTrx = "UPDATE transaksi SET status = 'Selesai (Check-Out)', waktu_check_out = CURRENT_TIMESTAMP "
                        + "WHERE nomor_kamar = ? AND status = 'Aktif (Check-In)'";
                try (PreparedStatement ps = conn.prepareStatement(sqlTrx)) {
                    ps.setString(1, kamar.getNomor());
                    ps.executeUpdate();
                }

                conn.commit();
                lastError = "";
                muatSemuaDariDatabase();
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {}
                throw ex;
            }
        } catch (SQLException e) {
            lastError = "Gagal memproses Check-Out ke MySQL: " + e.getMessage();
            throw new RuntimeException(lastError, e);
        }
    }

    public boolean tambahTugas(String judul) {
        String err = validasiJudulTugas(judul);
        if (err != null) {
            lastError = err;
            return false;
        }
        String cleanJudul = judul.trim();
        if (dbConnected) {
            String sql = "INSERT INTO tugas_harian (judul, selesai) VALUES (?, 0)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanJudul);
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    lastError = "";
                    return muatSemuaDariDatabase();
                }
                lastError = "Gagal menambah tugas ke MySQL.";
                return false;
            } catch (SQLException e) {
                lastError = "Gagal menambah tugas ke MySQL: " + e.getMessage();
                return false;
            }
        }
        int nextId = 1;
        for (TugasHarian t : daftarTugas) {
            nextId = Math.max(nextId, t.getId() + 1);
        }
        daftarTugas.add(new TugasHarian(nextId, cleanJudul, false));
        lastError = "";
        return true;
    }

    public boolean toggleTugas(TugasHarian tugas, boolean selesai) {
        if (tugas == null) {
            return false;
        }
        if (dbConnected) {
            if (tugas.getId() <= 0) {
                lastError = "ID tugas tidak valid.";
                return false;
            }
            String sql = "UPDATE tugas_harian SET selesai = ? WHERE id_tugas = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setBoolean(1, selesai);
                ps.setInt(2, tugas.getId());
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    tugas.setSelesai(selesai);
                    lastError = "";
                    return true;
                }
                lastError = "Tugas tidak ditemukan di MySQL.";
                return false;
            } catch (SQLException e) {
                lastError = "Gagal memperbarui status tugas di MySQL: " + e.getMessage();
                return false;
            }
        }
        tugas.setSelesai(selesai);
        lastError = "";
        return true;
    }

    public boolean hapusTugas(TugasHarian tugas) {
        if (tugas == null) {
            return false;
        }
        if (dbConnected) {
            if (tugas.getId() <= 0) {
                lastError = "ID tugas tidak valid.";
                return false;
            }
            String sql = "DELETE FROM tugas_harian WHERE id_tugas = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, tugas.getId());
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    lastError = "";
                    return muatSemuaDariDatabase();
                }
                lastError = "Tugas tidak ditemukan di MySQL.";
                return false;
            } catch (SQLException e) {
                lastError = "Gagal menghapus tugas di MySQL: " + e.getMessage();
                return false;
            }
        }
        daftarTugas.remove(tugas);
        lastError = "";
        return true;
    }

    public int hitungKamarByStatus(StatusKamar status) {
        if (status == null) {
            return 0;
        }
        int count = 0;
        for (Kamar k : daftarKamar) {
            if (k.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    public int hitungKamarTerisi() {
        return hitungKamarByStatus(StatusKamar.TERISI);
    }

    public int hitungKamarKosong() {
        return hitungKamarByStatus(StatusKamar.KOSONG);
    }

    public long getTotalPendapatan() {
        long total = 0;
        for (Transaksi t : daftarTransaksi) {
            total += t.getTotalBayar();
        }
        return total;
    }

    public void exportLaporanCsv(File file) throws IOException {
        exportLaporanCsv(file, daftarTransaksi);
    }

    public void exportLaporanCsv(File file, List<Transaksi> sumber) throws IOException {
        List<Transaksi> rows = sumber == null ? daftarTransaksi : sumber;
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            // Tulis BOM UTF-8 agar Microsoft Excel membaca karakter khusus dengan benar.
            bw.write('\uFEFF');
            bw.write("ID Transaksi,No. Kamar,Tipe,Nama Tamu,Waktu Check-In,Waktu Check-Out,Lama Inap (Malam),Total Bayar,Status");
            bw.newLine();
            for (Transaksi t : rows) {
                bw.write(String.format("%s,%s,%s,%s,%s,%s,%d,%d,%s",
                        csvEscape(t.getIdTransaksi()),
                        csvEscape(t.getNomorKamar()),
                        csvEscape(t.getTipeKamar()),
                        csvEscape(t.getNamaTamu()),
                        csvEscape(t.getWaktuCheckInFormatted()),
                        csvEscape(t.getWaktuCheckOutFormatted()),
                        t.getLamaInap(),
                        t.getTotalBayar(),
                        csvEscape(t.getStatus())));
                bw.newLine();
            }
        }
    }

    private static String csvEscape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
