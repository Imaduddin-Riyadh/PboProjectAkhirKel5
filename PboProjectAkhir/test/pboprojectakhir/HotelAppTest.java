package pboprojectakhir;

import pboprojectakhir.db.DatabaseConnection;
import pboprojectakhir.model.Admin;
import pboprojectakhir.model.Kamar;
import pboprojectakhir.model.KamarDeluxe;
import pboprojectakhir.model.KamarStandard;
import pboprojectakhir.model.KamarSuite;
import pboprojectakhir.model.Pengguna;
import pboprojectakhir.model.Resepsionis;
import pboprojectakhir.model.StatusKamar;
import pboprojectakhir.model.Tamu;
import pboprojectakhir.model.Transaksi;
import pboprojectakhir.model.TugasHarian;
import pboprojectakhir.service.HotelService;
import pboprojectakhir.service.PasswordUtil;
import pboprojectakhir.ui.CalendarWidget;
import pboprojectakhir.ui.RoundedImageLabel;
import pboprojectakhir.ui.SearchPillField;
import pboprojectakhir.ui.StrukDialog;
import pboprojectakhir.ui.Theme;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.TableRowSorter;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Suite pengujian mandiri untuk validasi OOP, keamanan password, migrasi MySQL,
 * siklus operasional front-desk, dan smoke test Swing EDT Hotel Nusantara.
 */
public class HotelAppTest {
    private static final String TEMP_ROOM = "TST-99";
    private static final String TEMP_TASK = "[TEST] Verifikasi otomatis HotelAppTest";

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("Menjalankan HotelAppTest...");

        testOopPolymorphism();
        testPasswordUtil();
        testInputValidations();
        testReceiptFormatting();
        testHotelPhotographyAssets();
        testLiveMySqlMigrationAndAuth();
        testLiveMySqlFullLifecycle();
        testSwingEdtSmokeAndDrillDowns();

        System.out.println("========================================");
        System.out.println("Ringkasan HotelAppTest: PASS=" + passed + ", FAIL=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[OK] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name);
        }
    }

    private static void checkEquals(String name, Object expected, Object actual) {
        boolean eq = expected == null ? actual == null : expected.equals(actual);
        if (eq) {
            passed++;
            System.out.println("[OK] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name + " | expected=" + expected + ", actual=" + actual);
        }
    }

    private static void testOopPolymorphism() {
        Pengguna admin = new Admin(1, "admin", "Administrator Hotel");
        Pengguna resepsionis = new Resepsionis(2, "resepsionis", "Resepsionis Shift");

        checkEquals("Admin getRole", "ADMIN", admin.getRole());
        check("Admin bolehKelolaMasterKamar", admin.bolehKelolaMasterKamar());
        check("Admin bolehOperasionalFrontDesk", admin.bolehOperasionalFrontDesk());
        check("Admin getRingkasan memuat role", admin.getRingkasan().contains("[ADMIN]"));

        checkEquals("Resepsionis getRole", "RESEPSIONIS", resepsionis.getRole());
        check("Resepsionis tidak bolehKelolaMasterKamar", !resepsionis.bolehKelolaMasterKamar());
        check("Resepsionis bolehOperasionalFrontDesk", resepsionis.bolehOperasionalFrontDesk());
        check("Resepsionis getRingkasan memuat role", resepsionis.getRingkasan().contains("[RESEPSIONIS]"));

        Kamar std = new KamarStandard("101", 350_000);
        Kamar dlx = new KamarDeluxe("201", 550_000);
        Kamar sui = new KamarSuite("301", 850_000);

        checkEquals("Standard 5 malam tanpa diskon", 1_750_000L, std.hitungTotalBiaya(5));
        checkEquals("Deluxe 4 malam tanpa diskon", 2_200_000L, dlx.hitungTotalBiaya(4));
        checkEquals("Deluxe 5 malam diskon 5%", 2_612_500L, dlx.hitungTotalBiaya(5));
        check("Deluxe keterangan diskon 5%", dlx.getKeteranganTarif(5).contains("5%"));
        checkEquals("Suite 2 malam tanpa diskon", 1_700_000L, sui.hitungTotalBiaya(2));
        checkEquals("Suite 3 malam diskon 10%", 2_295_000L, sui.hitungTotalBiaya(3));
        check("Suite keterangan diskon 10%", sui.getKeteranganTarif(3).contains("10%"));

        checkEquals("StatusKamar fromDb Kosong", StatusKamar.KOSONG, StatusKamar.fromDb("Kosong"));
        checkEquals("StatusKamar fromDb Terisi", StatusKamar.TERISI, StatusKamar.fromDb("Terisi"));
        checkEquals("StatusKamar fromDb Perlu Dibersihkan", StatusKamar.PERLU_DIBERSIHKAN, StatusKamar.fromDb("Perlu Dibersihkan"));
        checkEquals("StatusKamar fromDb Perbaikan", StatusKamar.PERBAIKAN, StatusKamar.fromDb("Perbaikan"));
        checkEquals("StatusKamar fromDb null fallback", StatusKamar.KOSONG, StatusKamar.fromDb(null));

        std.checkIn(new Tamu("Uji", "0812345678", "-"), 2);
        check("Kamar checkIn set TERISI", std.getStatus() == StatusKamar.TERISI && std.isTerisi());
        std.checkOut();
        check("Kamar checkOut set PERLU_DIBERSIHKAN", std.getStatus() == StatusKamar.PERLU_DIBERSIHKAN && !std.isTerisi() && !std.isKosong());
        std.tandaiSiap();
        check("Kamar tandaiSiap set KOSONG", std.getStatus() == StatusKamar.KOSONG && std.isKosong());
    }

    private static void testPasswordUtil() {
        String h1 = PasswordUtil.hash("admin123");
        String h2 = PasswordUtil.hash("admin123");

        check("PasswordUtil isHashed true untuk hash baru", PasswordUtil.isHashed(h1));
        check("PasswordUtil format sha256$<32hex>$<64hex>", h1.matches("^sha256\\$[0-9a-f]{32}\\$[0-9a-f]{64}$"));
        check("PasswordUtil salt acak menghasilkan hash berbeda", !h1.equals(h2));
        check("PasswordUtil matches benar", PasswordUtil.matches("admin123", h1));
        check("PasswordUtil menolak password salah", !PasswordUtil.matches("salah123", h1));
        check("PasswordUtil isHashed false untuk legacy plaintext", !PasswordUtil.isHashed("legacyPlain"));
        check("PasswordUtil fallback legacy plaintext cocok", PasswordUtil.matches("legacyPlain", "legacyPlain"));
        check("PasswordUtil fallback legacy plaintext menolak salah", !PasswordUtil.matches("beda", "legacyPlain"));
        check("PasswordUtil menolak format sha256 korup", !PasswordUtil.matches("admin123", "sha256$pendek$korup"));
    }

    private static void testInputValidations() {
        check("Validasi nomor kamar kosong ditolak", HotelService.validasiNomorKamar("   ") != null);
        check("Validasi nomor kamar >10 karakter ditolak", HotelService.validasiNomorKamar("12345678901") != null);
        check("Validasi nomor kamar karakter ilegal ditolak", HotelService.validasiNomorKamar("101@#") != null);
        check("Validasi nomor kamar valid diterima", HotelService.validasiNomorKamar("T-101") == null);

        check("Validasi harga 0 ditolak", HotelService.validasiHarga(0) != null);
        check("Validasi harga negatif ditolak", HotelService.validasiHarga(-50000) != null);
        check("Validasi harga di atas batas ditolak", HotelService.validasiHarga(HotelService.MAX_HARGA_KAMAR + 1) != null);
        check("Validasi harga valid diterima", HotelService.validasiHarga(450_000) == null);

        check("Validasi tamu nama kosong ditolak", HotelService.validasiTamu("", "0812345678", "-") != null);
        check("Validasi tamu HP non-angka ditolak", HotelService.validasiTamu("Budi", "0812-345678", "-") != null);
        check("Validasi tamu HP terlalu pendek ditolak", HotelService.validasiTamu("Budi", "0812345", "-") != null);
        check("Validasi tamu HP terlalu panjang ditolak", HotelService.validasiTamu("Budi", "0".repeat(31), "-") != null);
        check("Validasi tamu ID >50 karakter ditolak", HotelService.validasiTamu("Budi", "08123456789", "K".repeat(51)) != null);
        check("Validasi tamu valid diterima", HotelService.validasiTamu("Budi Santoso", "08123456789", "6371011203980001") == null);

        check("Validasi judul tugas kosong ditolak", HotelService.validasiJudulTugas("   ") != null);
        check("Validasi judul tugas >255 ditolak", HotelService.validasiJudulTugas("T".repeat(256)) != null);
        check("Validasi judul tugas valid diterima", HotelService.validasiJudulTugas("Periksa kamar 101") == null);
    }

    private static void testReceiptFormatting() {
        Transaksi trx = new Transaksi(
                "TRX-900", "301", "Suite",
                "Dewi <Script>", "081299990000", "3171001122334455",
                850_000L, 3, 2_295_000L,
                LocalDateTime.of(2026, 12, 13, 14, 0),
                LocalDateTime.of(2026, 12, 16, 12, 0),
                "Selesai (Check-Out)"
        );
        String html = StrukDialog.buildHtmlReceipt(trx, "Administrator Hotel", "Diskon menginap >= 3 malam (10%)", 850_000L);
        String txt = StrukDialog.buildPlainTextReceipt(trx, "Administrator Hotel", "Diskon menginap >= 3 malam (10%)", 850_000L);
        String formattedTotal = Theme.formatRupiah(2_295_000L);

        check("HTML receipt memuat ID transaksi", html.contains("TRX-900"));
        check("HTML receipt meng-escape nama tamu", html.contains("Dewi &lt;Script&gt;") && !html.contains("<Script>"));
        check("HTML receipt memuat No. HP", html.contains("081299990000"));
        check("HTML receipt memuat total bayar", html.contains(formattedTotal));
        check("HTML receipt memuat nama staf", html.contains("Administrator Hotel"));

        check("Plain text receipt memuat ID transaksi", txt.contains("TRX-900"));
        check("Plain text receipt memuat nama tamu", txt.contains("Dewi <Script>"));
        check("Plain text receipt memuat No. HP", txt.contains("081299990000"));
        check("Plain text receipt memuat total bayar", txt.contains(formattedTotal));
        check("Plain text receipt memuat nama staf", txt.contains("Administrator Hotel"));
    }

    private static void testHotelPhotographyAssets() {
        RoundedImageLabel lounge = new RoundedImageLabel("hotel_lounge.jpg", 340, 124, 16, "Lobi Hotel Nusantara");
        RoundedImageLabel standard = new RoundedImageLabel("room_standard.jpg", 320, 144, 14, "Kamar Standard");
        RoundedImageLabel deluxe = new RoundedImageLabel("room_deluxe.jpg", 320, 144, 14, "Kamar Deluxe");
        RoundedImageLabel suite = new RoundedImageLabel("room_suite.jpg", 320, 144, 14, "Kamar Suite");
        RoundedImageLabel missing = new RoundedImageLabel("tidak_ada_file.jpg", 100, 80, 10, "Fallback");

        check("RoundedImageLabel memuat hotel_lounge.jpg", lounge.hasLoadedImage());
        check("RoundedImageLabel memuat room_standard.jpg", standard.hasLoadedImage());
        check("RoundedImageLabel memuat room_deluxe.jpg", deluxe.hasLoadedImage());
        check("RoundedImageLabel memuat room_suite.jpg", suite.hasLoadedImage());
        check("RoundedImageLabel.forRoomType Standard memuat gambar",
                RoundedImageLabel.forRoomType("Standard", 320, 144, 14).hasLoadedImage());
        check("RoundedImageLabel.forRoomType Deluxe memuat gambar",
                RoundedImageLabel.forRoomType("Deluxe", 320, 144, 14).hasLoadedImage());
        check("RoundedImageLabel.forRoomType Suite memuat gambar",
                RoundedImageLabel.forRoomType("Suite", 320, 144, 14).hasLoadedImage());
        check("RoundedImageLabel.forRoomType fallback memuat hotel_lounge.jpg",
                RoundedImageLabel.forRoomType("Lainnya", 320, 144, 14).hasLoadedImage());
        check("RoundedImageLabel aset hilang mengembalikan hasLoadedImage false", !missing.hasLoadedImage());
    }

    private static void testLiveMySqlMigrationAndAuth() throws Exception {
        check("MySQL aktif dan dapat dihubungi", DatabaseConnection.testConnection());
        HotelService service = new HotelService();
        check("HotelService terhubung ke MySQL", service.isDbConnected());

        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COLUMN_NAME, CHARACTER_MAXIMUM_LENGTH, COLUMN_TYPE "
                            + "FROM INFORMATION_SCHEMA.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME IN ('role','password')");
                 ResultSet rs = ps.executeQuery()) {
                boolean hasRole = false;
                boolean passwordWidened = false;
                while (rs.next()) {
                    String col = rs.getString("COLUMN_NAME");
                    if ("role".equalsIgnoreCase(col)) {
                        String type = rs.getString("COLUMN_TYPE");
                        hasRole = type != null && type.contains("ADMIN") && type.contains("RESEPSIONIS");
                    } else if ("password".equalsIgnoreCase(col)) {
                        passwordWidened = rs.getLong("CHARACTER_MAXIMUM_LENGTH") >= 128;
                    }
                }
                check("Migrasi skema users.role ENUM(ADMIN,RESEPSIONIS)", hasRole);
                check("Migrasi skema users.password VARCHAR >= 128", passwordWidened);
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COLUMN_TYPE FROM INFORMATION_SCHEMA.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'kamar' AND COLUMN_NAME = 'status'");
                 ResultSet rs = ps.executeQuery()) {
                String statusEnum = rs.next() ? rs.getString(1) : "";
                check("Migrasi skema kamar.status 4-value ENUM",
                        statusEnum.contains("Kosong")
                                && statusEnum.contains("Terisi")
                                && statusEnum.contains("Perlu Dibersihkan")
                                && statusEnum.contains("Perbaikan"));
            }

            boolean adminRow = false;
            boolean resepsionisRow = false;
            boolean allHashed = true;
            try (PreparedStatement ps = conn.prepareStatement("SELECT username, password, role FROM users");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String u = rs.getString("username");
                    String p = rs.getString("password");
                    String r = rs.getString("role");
                    if (!PasswordUtil.isHashed(p)) {
                        allHashed = false;
                    }
                    if ("admin".equals(u) && "ADMIN".equalsIgnoreCase(r)) {
                        adminRow = true;
                    }
                    if ("resepsionis".equals(u) && "RESEPSIONIS".equalsIgnoreCase(r)) {
                        resepsionisRow = true;
                    }
                }
            }
            check("Akun seed admin (ADMIN) tersedia di MySQL", adminRow);
            check("Akun seed resepsionis (RESEPSIONIS) tersedia di MySQL", resepsionisRow);
            check("Seluruh password pada tabel users sudah ter-hash SHA-256", allHashed);
        }

        Pengguna pAdmin = HotelService.autentikasiPengguna("admin", "admin123");
        Pengguna pResep = HotelService.autentikasiPengguna("resepsionis", "resepsionis123");
        Pengguna pWrong = HotelService.autentikasiPengguna("admin", "password-salah");
        Pengguna pWrongResep = HotelService.autentikasiPengguna("resepsionis", "admin123");

        check("Autentikasi admin/admin123 mengembalikan Admin", pAdmin instanceof Admin && "ADMIN".equals(pAdmin.getRole()));
        check("Autentikasi resepsionis/resepsionis123 mengembalikan Resepsionis", pResep instanceof Resepsionis && "RESEPSIONIS".equals(pResep.getRole()));
        check("Autentikasi password salah ditolak (admin)", pWrong == null);
        check("Autentikasi password salah ditolak (resepsionis)", pWrongResep == null);
    }

    private static void testLiveMySqlFullLifecycle() throws Exception {
        HotelService service = new HotelService();
        check("Lifecycle mulai dalam mode MySQL", service.isDbConnected());

        Pengguna admin = new Admin(1, "admin", "Administrator Hotel");
        Pengguna resepsionis = new Resepsionis(2, "resepsionis", "Resepsionis Shift");
        String catatanAsli = service.getCatatanShift();

        cleanupTempArtifacts(catatanAsli);
        service.reloadData();

        File tempCsv = File.createTempFile("hotel_nusantara_test_", ".csv");
        try {
            check("Resepsionis ditolak tambahKamar", !service.tambahKamar(resepsionis, TEMP_ROOM, "Suite", 800_000));
            check("Admin berhasil tambahKamar temp Suite", service.tambahKamar(admin, TEMP_ROOM, "Suite", 800_000));

            check("Resepsionis ditolak updateHargaKamar", !service.updateHargaKamar(resepsionis, TEMP_ROOM, 900_000));
            check("Admin berhasil updateHargaKamar ke 900000", service.updateHargaKamar(admin, TEMP_ROOM, 900_000));
            Kamar tempKamar = service.cariKamarByNomor(TEMP_ROOM);
            check("Harga kamar baru tersimpan", tempKamar != null && tempKamar.getHargaPerMalam() == 900_000);

            Tamu tamuAwal = new Tamu("Tamu Uji Verifier", "081299998888", "3171001122334455");
            Transaksi trxIn = service.prosesCheckIn(tempKamar, tamuAwal, 2);
            check("Check-In menghasilkan transaksi aktif", trxIn != null && trxIn.isAktif());
            checkEquals("Total awal Suite 2 malam (tanpa diskon)", 1_800_000L, trxIn.getTotalBayar());

            Kamar terisi = service.cariKamarByNomor(TEMP_ROOM);
            checkEquals("Data Tamu bill == Transaksi.totalBayar", trxIn.getTotalBayar(), service.getTagihanAktifKamar(terisi));
            check("Edit harga ditolak saat kamar terisi", !service.updateHargaKamar(admin, TEMP_ROOM, 950_000));

            // Perpanjang +2 malam menjadi 4 malam memicu diskon polimorfik Suite 10%.
            Transaksi trxExt = service.perpanjangInap(terisi, 2);
            long expectedExtTotal = Math.round(900_000L * 4 * 0.90);
            checkEquals("Perpanjang Inap lamaInap menjadi 4", 4, trxExt.getLamaInap());
            checkEquals("Perpanjang Inap total polimorfik Suite 10%", expectedExtTotal, trxExt.getTotalBayar());

            HotelService reloadedAfterExt = new HotelService();
            Transaksi trxExtDb = reloadedAfterExt.cariTransaksiById(trxIn.getIdTransaksi());
            Kamar kamarExtDb = reloadedAfterExt.cariKamarByNomor(TEMP_ROOM);
            check("Perpanjang Inap tersimpan permanen di MySQL",
                    trxExtDb != null && trxExtDb.getLamaInap() == 4 && trxExtDb.getTotalBayar() == expectedExtTotal);
            checkEquals("Tagihan aktif setelah reload sama dengan total baru",
                    expectedExtTotal, reloadedAfterExt.getTagihanAktifKamar(kamarExtDb));

            boolean editContactOk = service.updateTamuAktif(
                    service.cariKamarByNomor(TEMP_ROOM),
                    "Tamu Uji Diperbarui",
                    "081377776666",
                    "3171009988776655"
            );
            check("Edit kontak tamu aktif berhasil", editContactOk);
            HotelService reloadedAfterEdit = new HotelService();
            Kamar kamarAfterEdit = reloadedAfterEdit.cariKamarByNomor(TEMP_ROOM);
            check("Edit kontak tamu tersimpan di MySQL",
                    kamarAfterEdit != null
                            && kamarAfterEdit.getTamuAktif() != null
                            && "Tamu Uji Diperbarui".equals(kamarAfterEdit.getTamuAktif().getNama())
                            && "081377776666".equals(kamarAfterEdit.getTamuAktif().getNoHp()));

            boolean staleBlocked = false;
            try {
                Kamar staleRoom = new KamarSuite(TEMP_ROOM, 900_000);
                service.prosesCheckIn(staleRoom, new Tamu("Dobel", "081200001111", "-"), 1);
            } catch (IllegalStateException expected) {
                staleBlocked = true;
            }
            check("Stale double Check-In ditolak secara atomik", staleBlocked);

            service.prosesCheckOut(service.cariKamarByNomor(TEMP_ROOM));
            Kamar afterOut = service.cariKamarByNomor(TEMP_ROOM);
            checkEquals("Check-Out mengubah status ke PERLU_DIBERSIHKAN", StatusKamar.PERLU_DIBERSIHKAN, afterOut.getStatus());

            boolean checkInOnDirtyBlocked = false;
            try {
                service.prosesCheckIn(afterOut, new Tamu("Gagal", "081200002222", "-"), 1);
            } catch (IllegalStateException expected) {
                checkInOnDirtyBlocked = true;
            }
            check("Check-In ditolak pada kamar PERLU_DIBERSIHKAN", checkInOnDirtyBlocked);

            check("Resepsionis dapat tandaiKamarSiap dari PERLU_DIBERSIHKAN", service.tandaiKamarSiap(resepsionis, afterOut));
            checkEquals("tandaiKamarSiap mengubah status ke KOSONG",
                    StatusKamar.KOSONG, service.cariKamarByNomor(TEMP_ROOM).getStatus());

            check("Resepsionis ditolak setModePerbaikan", !service.setModePerbaikan(resepsionis, service.cariKamarByNomor(TEMP_ROOM), true));
            check("Admin mengaktifkan mode PERBAIKAN", service.setModePerbaikan(admin, service.cariKamarByNomor(TEMP_ROOM), true));
            checkEquals("Status kamar berubah ke PERBAIKAN",
                    StatusKamar.PERBAIKAN, service.cariKamarByNomor(TEMP_ROOM).getStatus());
            check("Resepsionis ditolak membuka kamar PERBAIKAN",
                    !service.tandaiKamarSiap(resepsionis, service.cariKamarByNomor(TEMP_ROOM)));
            check("Admin menonaktifkan mode PERBAIKAN -> KOSONG",
                    service.setModePerbaikan(admin, service.cariKamarByNomor(TEMP_ROOM), false));
            checkEquals("Status kamar kembali ke KOSONG",
                    StatusKamar.KOSONG, service.cariKamarByNomor(TEMP_ROOM).getStatus());

            check("Resepsionis ditolak hapusKamar", !service.hapusKamar(resepsionis, TEMP_ROOM));
            boolean hapusBlocked = !service.hapusKamar(admin, TEMP_ROOM);
            check("Hapus kamar dengan riwayat transaksi ditolak", hapusBlocked);
            checkEquals("Pesan error hapus kamar dengan riwayat sesuai",
                    "Kamar sedang terisi atau sudah memiliki riwayat transaksi.",
                    service.getLastError());

            Transaksi trxSelesai = service.cariTransaksiById(trxIn.getIdTransaksi());
            check("Transaksi selesai memiliki waktuCheckOut", trxSelesai != null && trxSelesai.getWaktuCheckOut() != null);
            service.exportLaporanCsv(tempCsv, List.of(trxSelesai));
            byte[] csvBytes = Files.readAllBytes(tempCsv.toPath());
            check("Export CSV menulis UTF-8 BOM",
                    csvBytes.length >= 3
                            && (csvBytes[0] & 0xFF) == 0xEF
                            && (csvBytes[1] & 0xFF) == 0xBB
                            && (csvBytes[2] & 0xFF) == 0xBF);
            String csvContent = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
            check("Export CSV memuat kolom Waktu Check-Out", csvContent.contains("Waktu Check-Out"));
            check("Export CSV memuat ID transaksi dan waktu check-out",
                    csvContent.contains(trxSelesai.getIdTransaksi())
                            && csvContent.contains(trxSelesai.getWaktuCheckOutFormatted()));

            check("Tambah tugas harian berhasil", service.tambahTugas(TEMP_TASK));
            HotelService reloadTaskAdd = new HotelService();
            TugasHarian addedTask = findTaskByTitle(reloadTaskAdd.getDaftarTugas(), TEMP_TASK);
            check("Tugas baru tersimpan di MySQL", addedTask != null && !addedTask.isSelesai());

            check("Toggle tugas harian berhasil", service.toggleTugas(addedTask, true));
            HotelService reloadTaskToggle = new HotelService();
            TugasHarian toggledTask = findTaskByTitle(reloadTaskToggle.getDaftarTugas(), TEMP_TASK);
            check("Status selesai tugas tersimpan di MySQL", toggledTask != null && toggledTask.isSelesai());

            check("Hapus tugas harian berhasil", service.hapusTugas(toggledTask));
            HotelService reloadTaskDel = new HotelService();
            check("Tugas terhapus permanen dari MySQL", findTaskByTitle(reloadTaskDel.getDaftarTugas(), TEMP_TASK) == null);

            String noteUji = catatanAsli + "\n[TEST] Verifikasi catatan shift.";
            check("Simpan catatan shift berhasil", service.setCatatanShift(noteUji));
            HotelService reloadNote = new HotelService();
            checkEquals("Catatan shift tersimpan di MySQL", noteUji, reloadNote.getCatatanShift());
            check("Restore catatan shift berhasil", service.setCatatanShift(catatanAsli));
        } finally {
            if (tempCsv.exists()) {
                tempCsv.delete();
            }
            cleanupTempArtifacts(catatanAsli);
        }
    }

    private static TugasHarian findTaskByTitle(List<TugasHarian> list, String title) {
        for (TugasHarian t : list) {
            if (title.equals(t.getJudul())) {
                return t;
            }
        }
        return null;
    }

    private static void cleanupTempArtifacts(String catatanAsli) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            List<Integer> tamuIds = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT id_tamu FROM transaksi WHERE nomor_kamar = ?")) {
                ps.setString(1, TEMP_ROOM);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        tamuIds.add(rs.getInt(1));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM transaksi WHERE nomor_kamar = ?")) {
                ps.setString(1, TEMP_ROOM);
                ps.executeUpdate();
            }
            for (Integer idTamu : tamuIds) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM tamu WHERE id_tamu = ?")) {
                    ps.setInt(1, idTamu);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM kamar WHERE nomor_kamar = ?")) {
                ps.setString(1, TEMP_ROOM);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM tugas_harian WHERE judul = ?")) {
                ps.setString(1, TEMP_TASK);
                ps.executeUpdate();
            }
            if (catatanAsli != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO catatan_shift (id_catatan, isi) VALUES (1, ?) "
                                + "ON DUPLICATE KEY UPDATE isi = VALUES(isi)")) {
                    ps.setString(1, catatanAsli);
                    ps.executeUpdate();
                }
            }
        } catch (Exception e) {
            System.err.println("Peringatan cleanup MySQL: " + e.getMessage());
        }
    }

    private static void testSwingEdtSmokeAndDrillDowns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginFrame login = new LoginFrame();
            try {
                JButton defaultBtn = login.getRootPane().getDefaultButton();
                check("LoginFrame defaultButton adalah Masuk", defaultBtn != null && "Masuk".equals(defaultBtn.getText()));
                check("LoginFrame memuat foto hotel via RoundedImageLabel", hasLoadedRoundedImage(login));
            } finally {
                login.dispose();
            }
            check("LoginFrame dispose bersih", !login.isDisplayable());

            MainFrame adminFrame = new MainFrame(new Admin(1, "admin", "Administrator Hotel"));
            try {
                adminFrame.pack();
                adminFrame.setSize(1220, 740);
                adminFrame.doLayout();

                check("Sidebar Admin menampilkan role [ADMIN]", hasLabelContaining(adminFrame, "[ADMIN]"));
                check("Dashboard MainFrame memuat foto hotel via RoundedImageLabel", hasLoadedRoundedImage(adminFrame));

                SearchPillField dashSearch = (SearchPillField) getField(adminFrame, "dashSearchPill");
                dashSearch.setText("TRX-001");
                dashSearch.getSearchButton().doClick();
                checkEquals("SearchPillField magnifier TRX-001 -> LAPORAN", "LAPORAN", getField(adminFrame, "activeCardKey"));

                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"DASHBOARD"});
                dashSearch.setText("101");
                dashSearch.getSearchButton().doClick();
                checkEquals("SearchPillField magnifier 101 -> MATRIKS", "MATRIKS", getField(adminFrame, "activeCardKey"));

                invokeMethod(adminFrame, "resetPencarian", new Class<?>[]{}, new Object[]{});
                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"DASHBOARD"});

                AbstractButton kpiTotal = findButtonByAccessibleName(adminFrame, "Lihat semua kamar");
                check("KPI TOTAL ditemukan", kpiTotal != null);
                if (kpiTotal != null) {
                    kpiTotal.doClick();
                    checkEquals("KPI TOTAL -> KAMAR", "KAMAR", getField(adminFrame, "activeCardKey"));
                }

                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"DASHBOARD"});
                AbstractButton kpiKosong = findButtonByAccessibleName(adminFrame, "Lihat kamar kosong");
                check("KPI KOSONG ditemukan", kpiKosong != null);
                if (kpiKosong != null) {
                    kpiKosong.doClick();
                    checkEquals("KPI KOSONG -> MATRIKS", "MATRIKS", getField(adminFrame, "activeCardKey"));
                    checkEquals("KPI KOSONG set filter KOSONG", "KOSONG", getField(adminFrame, "filterStatusMatriks"));
                }

                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"DASHBOARD"});
                AbstractButton kpiTerisi = findButtonByAccessibleName(adminFrame, "Lihat tamu aktif");
                check("KPI TERISI ditemukan", kpiTerisi != null);
                if (kpiTerisi != null) {
                    kpiTerisi.doClick();
                    checkEquals("KPI TERISI -> TAMU", "TAMU", getField(adminFrame, "activeCardKey"));
                }

                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"DASHBOARD"});
                AbstractButton revCard = findButtonByAccessibleName(adminFrame, "Buka Laporan Pendapatan");
                check("Kartu PENDAPATAN ditemukan", revCard != null);
                if (revCard != null) {
                    revCard.doClick();
                    checkEquals("Kartu PENDAPATAN -> LAPORAN", "LAPORAN", getField(adminFrame, "activeCardKey"));
                }

                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"DASHBOARD"});
                CalendarWidget cal = (CalendarWidget) getField(adminFrame, "calendarWidget");
                AbstractButton todayBtn = findCalendarDayButton(cal, String.valueOf(LocalDate.now().getDayOfMonth()));
                check("CalendarWidget tombol tanggal hari ini ditemukan", todayBtn != null);
                if (todayBtn != null) {
                    todayBtn.doClick();
                    checkEquals("CalendarWidget klik tanggal -> LAPORAN", "LAPORAN", getField(adminFrame, "activeCardKey"));
                    checkEquals("CalendarWidget set filterPeriodeLaporan TANGGAL", "TANGGAL", getField(adminFrame, "filterPeriodeLaporan"));
                    checkEquals("CalendarWidget set filterTanggalLaporan hari ini", LocalDate.now(), getField(adminFrame, "filterTanggalLaporan"));
                }

                JTable tblKamar = (JTable) getField(adminFrame, "tblKamar");
                JTable tblTamu = (JTable) getField(adminFrame, "tblTamu");
                JTable tblLaporan = (JTable) getField(adminFrame, "tblLaporan");
                check("TableRowSorter aktif di tblKamar", tblKamar.getRowSorter() instanceof TableRowSorter);
                check("TableRowSorter aktif di tblTamu", tblTamu.getRowSorter() instanceof TableRowSorter);
                check("TableRowSorter aktif di tblLaporan", tblLaporan.getRowSorter() instanceof TableRowSorter);

                invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"KAMAR"});
                AbstractButton btnTambahAdmin = (AbstractButton) getField(adminFrame, "btnKamarTambah");
                AbstractButton btnEditAdmin = (AbstractButton) getField(adminFrame, "btnKamarEditHarga");
                AbstractButton btnHapusAdmin = (AbstractButton) getField(adminFrame, "btnKamarHapus");
                AbstractButton btnPerbaikanAdmin = (AbstractButton) getField(adminFrame, "btnKamarPerbaikan");
                check("Admin: tombol master Data Kamar aktif",
                        btnTambahAdmin.isEnabled() && btnEditAdmin.isEnabled()
                                && btnHapusAdmin.isEnabled() && btnPerbaikanAdmin.isEnabled());

                String[] pages = {"DASHBOARD", "MATRIKS", "KAMAR", "TAMU", "LAPORAN", "CATATAN"};
                List<String> deadButtons = new ArrayList<>();
                for (String page : pages) {
                    invokeMethod(adminFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{page});
                    collectDeadButtons(adminFrame.getContentPane(), page, deadButtons);
                }
                check("Nol tombol aplikasi tanpa ActionListener di semua 6 halaman (" + deadButtons + ")", deadButtons.isEmpty());

                Timer timerAdmin = (Timer) getField(adminFrame, "clockTimer");
                check("clockTimer berjalan sebelum dispose (Admin)", timerAdmin != null && timerAdmin.isRunning());
                adminFrame.dispose();
                check("clockTimer berhenti setelah dispose (Admin)", timerAdmin != null && !timerAdmin.isRunning());
            } catch (Exception e) {
                adminFrame.dispose();
                throw new RuntimeException(e);
            }

            MainFrame resepFrame = new MainFrame(new Resepsionis(2, "resepsionis", "Resepsionis Shift"));
            try {
                check("Sidebar Resepsionis menampilkan role [RESEPSIONIS]", hasLabelContaining(resepFrame, "[RESEPSIONIS]"));
                invokeMethod(resepFrame, "tampilkanHalaman", new Class<?>[]{String.class}, new Object[]{"KAMAR"});
                AbstractButton btnTambahR = (AbstractButton) getField(resepFrame, "btnKamarTambah");
                AbstractButton btnEditR = (AbstractButton) getField(resepFrame, "btnKamarEditHarga");
                AbstractButton btnHapusR = (AbstractButton) getField(resepFrame, "btnKamarHapus");
                AbstractButton btnPerbaikanR = (AbstractButton) getField(resepFrame, "btnKamarPerbaikan");
                check("Resepsionis: tombol Tambah/Edit/Hapus/Perbaikan nonaktif",
                        !btnTambahR.isEnabled() && !btnEditR.isEnabled()
                                && !btnHapusR.isEnabled() && !btnPerbaikanR.isEnabled());
                check("Resepsionis: tooltip khusus peran Admin",
                        "Khusus peran Admin".equals(btnTambahR.getToolTipText())
                                && "Khusus peran Admin".equals(btnPerbaikanR.getToolTipText()));

                Timer timerResep = (Timer) getField(resepFrame, "clockTimer");
                resepFrame.dispose();
                check("clockTimer berhenti setelah dispose (Resepsionis)", timerResep != null && !timerResep.isRunning());
            } catch (Exception e) {
                resepFrame.dispose();
                throw new RuntimeException(e);
            }
        });
    }

    private static Object getField(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static Object invokeMethod(Object target, String name, Class<?>[] types, Object[] args) throws Exception {
        Method m = target.getClass().getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m.invoke(target, args);
    }

    private static boolean hasLabelContaining(Container root, String needle) {
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel) {
                String text = ((JLabel) c).getText();
                if (text != null && text.contains(needle)) {
                    return true;
                }
            }
            if (c instanceof Container && hasLabelContaining((Container) c, needle)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLoadedRoundedImage(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof RoundedImageLabel && ((RoundedImageLabel) c).hasLoadedImage()) {
                return true;
            }
            if (c instanceof Container && hasLoadedRoundedImage((Container) c)) {
                return true;
            }
        }
        return false;
    }

    private static AbstractButton findButtonByAccessibleName(Container root, String accessibleName) {
        for (Component c : root.getComponents()) {
            if (c instanceof AbstractButton) {
                String name = c.getAccessibleContext() != null ? c.getAccessibleContext().getAccessibleName() : null;
                if (accessibleName.equals(name)) {
                    return (AbstractButton) c;
                }
            }
            if (c instanceof Container) {
                AbstractButton found = findButtonByAccessibleName((Container) c, accessibleName);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static AbstractButton findCalendarDayButton(Container root, String dayText) {
        for (Component c : root.getComponents()) {
            if (c instanceof AbstractButton) {
                AbstractButton b = (AbstractButton) c;
                if (dayText.equals(b.getText())) {
                    return b;
                }
            }
            if (c instanceof Container) {
                AbstractButton found = findCalendarDayButton((Container) c, dayText);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void collectDeadButtons(Container root, String page, List<String> dead) {
        for (Component c : root.getComponents()) {
            if (c instanceof JScrollBar || c instanceof JComboBox) {
                continue;
            }
            if (c instanceof AbstractButton) {
                AbstractButton b = (AbstractButton) c;
                if (b.getActionListeners().length == 0) {
                    dead.add(page + ":" + b.getClass().getSimpleName() + "(" + b.getText() + ")");
                }
            }
            if (c instanceof Container) {
                collectDeadButtons((Container) c, page, dead);
            }
        }
    }
}
