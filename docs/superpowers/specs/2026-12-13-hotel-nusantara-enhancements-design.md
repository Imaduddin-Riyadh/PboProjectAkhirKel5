# Design Document: Hotel Nusantara Enhancements (Kelompok 5 PBO)

Date: 2026-12-13
Project: `C:\Users\USER\Documents\PboProjectAkhirKel5\PboProjectAkhir`
Design Reference: `C:\Users\USER\Downloads\ini buat dekstop.pdf` (Page 1 & Page 2)
Dial: `ENERGY 2 / RHYTHM 2 / MOTION 1`

## 1. Intent & Why

Hotel Nusantara already satisfies the baseline PBO assignment (Java Swing GUI, OOP room hierarchy, MySQL JDBC CRUD across relational tables, Check-In/Check-Out workflow, CSV export, and Canva-aligned styling). The goal of this upgrade is to elevate the application from a clean baseline into a standout, realistic, presentation-ready hotel desktop system where:

1. Every Dashboard element behaves as an interactive drill-down control rather than a static summary widget.
2. Core hotel operations cover the full real front-desk lifecycle: Check-In, Extend Stay (`Perpanjang Inap`), Check-Out, Housekeeping turnaround (`Perlu Dibersihkan` -> `Kosong`), Maintenance lock (`Perbaikan`), and Printable Receipt (`Struk`).
3. OOP depth and security are demonstrable during live code walkthroughs (`abstract class Pengguna` -> `Admin` / `Resepsionis`, `StatusKamar` enum, `PasswordUtil` salted SHA-256 hashing, polymorphic pricing reused across Check-In and Extend Stay).
4. Running the app against MySQL works reliably on any teammate's machine via safe automatic startup migration alongside an updated `hotel_nusantara.sql`, backed by permanent regression tests and accurate setup docs.

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- Make Dashboard widgets interactive (`SearchPillField` clickable magnifier + smart routing, clickable KPI tiles, clickable revenue card, clickable calendar dates with activity indicators).
- Add printable/exportable HTML receipt preview (`StrukDialog`) via built-in `JTextPane.print()` and `.txt` export.
- Add `Perpanjang Inap` (extend stay) on active guests with live polymorphic cost recalculation and atomic SQL updates.
- Add role-based access (`Admin` vs `Resepsionis`) and salted SHA-256 password hashing with automatic migration from legacy plaintext rows.
- Add room lifecycle status (`Kosong`, `Terisi`, `Perlu Dibersihkan`, `Perbaikan`) via `StatusKamar` enum and automatic MySQL `ENUM` migration.
- Add numeric/date-aware table sorting (`TableRowSorter`), room-type filter on `Matriks Kamar`, and period/date filter on `Laporan & Rekap`.
- Sync `SETUP_MYSQL.md` and move automated verification into a permanent runnable `test/HotelAppTest.java`.

### Non-Goals
- No extra guest charges / room service / POS billing (`layanan_tambahan` table). Keeping billing focused on room rate and length of stay prevents unnecessary UI/SQL bloat during presentation Q&A.
- No future reservation / calendar booking engine (stays remain walk-in / immediate Check-In).
- No third-party reporting or hashing JAR dependencies (stay strictly on JDK 24 standard library + `mysql-connector-j-26.10.0.jar`).

### Anti-Goals
- No breaking teammates' existing MySQL instances with unguarded schema changes.
- No non-functional controls or decorative widgets (`antislop` R-26).
- No contrast regressions (`antislop` R-25 WCAG AA >= 4.5:1) or visual drift from the warm mocha/cream Canva organizer theme.

## 3. Constraints

- **Runtime & Build**: JDK 24 (`javac.source=24`, `javac.target=24`), NetBeans Ant build (`build.xml`, `nbproject/project.properties`), UTF-8 source encoding.
- **Database**: MySQL 8.x required for grading (`hotel_nusantara`), JDBC driver `../mysql-connector-j-26.10.0.jar`, automatic offline fallback preserved for UI inspection.
- **Design System & Accessibility**: Warm taupe/mocha/cream palette in `Theme.java`, WCAG AA >= 4.5:1 contrast for all text/surfaces, keyboard navigation (`Tab`, `Enter`, `Space`, `Escape`, `Ctrl+F`), and zero em dashes or decorative emoji (`antislop` 4.1.1).

## 4. Approaches Considered

### Approach 1: Auto-Migrating MySQL + Focused New Helpers (Selected)
- Keep the existing clean 4-package layout (`pboprojectakhir.db`, `pboprojectakhir.model`, `pboprojectakhir.service`, `pboprojectakhir.ui`) plus top-level frames (`LoginFrame`, `MainFrame`).
- Add only four focused components where single responsibility prevents bloat: `Admin.java` & `Resepsionis.java` (extending `abstract class Pengguna`), `StatusKamar.java` enum, `PasswordUtil.java` (salted SHA-256), `StrukDialog.java` (receipt print/save), plus `test/HotelAppTest.java`.
- Update `database/hotel_nusantara.sql` for fresh installs AND execute an idempotent `pastikanSkemaSiap()` check on `HotelService` / auth startup (`ALTER TABLE` if `users.role` or extended `kamar.status` enum values are absent, insert default `resepsionis` user if missing, and upgrade plaintext passwords).
- **Why selected**: Any teammate can run the updated app immediately on an already-imported MySQL database without manual SQL re-runs, while the compact file count stays easy to trace during live lecturer Q&A.

### Approach 2: Full Panel & DAO Split + Fresh SQL Re-Import (Rejected)
- Split `MainFrame` into six panel classes and split `HotelService` into per-table DAOs (`KamarDao`, `TamuDao`, `TransaksiDao`, `UserDao`), requiring every developer to drop and re-import `hotel_nusantara.sql`.
- **Why rejected**: Doubles the number of classes the group must walk through during presentation and risks schema mismatch errors if any teammate forgets to re-import SQL before demoing.

## 5. Detailed Design

### 5.1 Clickable Dashboard Drill-Downs

```
+------------------------------------+  +-----------------------------+
| [TOTAL -> Kamar] [KOSONG -> Matriks|  |                             |
|  (Kosong)]       [TERISI -> Tamu]  |  |  PENDAPATAN (klik ->        |
+------------------------------------+  |  Laporan & Rekap)           |
| [ Cari...               (klik 🔍) ]|  +-----------------------------+
|  Enter / Klik 🔍:                  |  |  <  DESEMBER 2026  >        |
|   - "TRX-*" / Aktif/Selesai -> Lap |  |  13* (dot = ada transaksi)  |
|   - Lainnya -> Matriks Kamar       |  |  Klik tgl -> Laporan (tgl)  |
+------------------------------------+  +-----------------------------+
```

- **`SearchPillField`**: Replace the passive painted magnifying glass `JComponent` with an interactive `JButton` (`accessibleName = "Jalankan pencarian"`, `HAND_CURSOR`, visible focus ring, `setMargin(0, 0, 0, 0)`). Triggering `addActionListener` (clicking the magnifier or pressing `Enter` inside `dashSearchPill`) runs smart routing:
  - Trim query; if uppercase query starts with `"TRX-"` or equals `"AKTIF"` or `"SELESAI"`, call `tampilkanHalaman("LAPORAN")`.
  - Otherwise call `tampilkanHalaman("MATRIKS")`.
  - Top-bar `topSearchPill` also exposes a working clickable magnifier button that focuses/triggers live filtering on the active view (or routes from `DASHBOARD`/`CATATAN` to `MATRIKS`/`LAPORAN` using the same rule).
- **Clickable KPI Tiles (`TOTAL`, `KOSONG`, `TERISI`)**: Build each mini-KPI tile as a clickable interactive button/card (`RoundedPanel` or `JButton`-backed custom tile with `HAND_CURSOR`, hover tint `Theme.CARD_BEIGE_HOV`, keyboard focus ring, and `accessibleName`):
  - `TOTAL` -> `tampilkanHalaman("KAMAR")`
  - `KOSONG` -> sets `filterStatusMatriks = "KOSONG"`, updates filter highlight, and opens `"MATRIKS"`
  - `TERISI` -> `tampilkanHalaman("TAMU")`
- **Clickable `PENDAPATAN` Card**: Make `revBox` clickable (`HAND_CURSOR`, hover tint `Theme.MOCHA_HOVER`, focus ring, `accessibleName = "Buka Laporan Pendapatan"`) to navigate to `"LAPORAN"` with `filterTanggalLaporan = null`, `filterPeriodeLaporan = "SEMUA"`, `filterStatusLaporan = "SEMUA"`.
- **Interactive `CalendarWidget` Date Drill-Down**:
  - Accept `Set<LocalDate> activeDates` (populated from `transaksi.getWaktuCheckIn().toLocalDate()` and `transaksi.getWaktuCheckOut().toLocalDate()`) and `Consumer<LocalDate> onDateSelected`.
  - Replace static day `JLabel`s with keyboard-accessible day `JButton`s (`HAND_CURSOR`, focus ring, tooltip showing date + `"Klik untuk lihat transaksi tanggal ini"`). Days in `activeDates` display a crisp 4px dot beneath the day number (`TEXT_CREAM` on selected/today circle, `SIDEBAR_BROWN` on cream surface).
  - Clicking a day sets `filterTanggalLaporan = date`, `filterPeriodeLaporan = "TANGGAL"`, `filterStatusLaporan = "SEMUA"`, and navigates to `"LAPORAN"`.

### 5.2 Printable Receipt (`StrukDialog`)
- New class `pboprojectakhir.ui.StrukDialog extends JDialog` (modal, resizable false, `600x660`, closes on `Escape`).
- Displays formatted HTML inside a non-editable `JTextPane` (`contentType = "text/html"`, `JScrollPane`), including:
  - Header: `HOTEL NUSANTARA` and `"Bukti Transaksi Inap"`
  - Metadata: `ID Transaksi`, `Status`, `Staf Bertugas` (`pengguna.getNamaLengkap()`), `Waktu Check-In`, `Waktu Check-Out`
  - Guest & Room: `Nama Tamu`, `No. HP`, `No. Identitas`, `Kamar` (`nomor - tipe`), `Tarif / Malam`
  - Billing: `Lama Inap (N malam)`, `Keterangan Tarif` (using `kamar.getKeteranganTarif(lamaInap)` when the room exists, or `"Tarif standar"` fallback), and bold **Total Bayar** (`Transaksi.totalBayar`).
- Action bar (`Theme.CARD_BEIGE`):
  - `"Cetak / Simpan PDF"` -> invokes `textPane.print(null, null, true, null, null, true)` (native OS print / PDF dialog; handles `PrinterException` cleanly with an error dialog).
  - `"Simpan Struk (.txt)"` -> opens `JFileChooser` (`struk_<ID>.txt`), confirms overwrite if file exists, writes UTF-8 plain-text receipt.
  - `"Tutup"` -> closes dialog (`Escape` also triggers close).
- Entry points:
  - `"Lihat / Cetak Struk"` button in `Laporan & Rekap` bottom action bar (plus `Enter`/double-click on selected row).
  - `"Cetak Struk"` option offered directly in a completion dialog right after Check-In, Extend Stay, or Check-Out succeeds.
- Model enrichment in `Transaksi.java`: add `noHpTamu`, `noIdentitasTamu`, `hargaPerMalamSnapshot` (or `getWaktuCheckIn()` / `getWaktuCheckOut()` returning `LocalDateTime` alongside existing getters; keep existing constructors delegating with sensible defaults `"-"`, `"-"`, `0L`).

### 5.3 Extend Stay (`Perpanjang Inap`)
- Trigger: `"Perpanjang Inap"` button in `Data Tamu` bottom bar (and available as an option inside `Matriks Kamar`'s occupied room dialog alongside Check-Out).
- Dialog flow:
  - Displays guest name, room (`nomor - tipe`), current stay (`lamaInapSaatIni` malam), current billed total (`Transaksi.totalBayar`), and a `JSpinner` (`SpinnerNumberModel(1, 1, 90, 1)`) for **Tambahan Malam**.
  - Live preview labels update on spinner change:
    - `Lama Inap Baru`: `lamaSaatIni + tambahan` malam
    - `Total Tagihan Baru`: `kamar.hitungTotalBiaya(lamaBaru)` (applies polymorphic Deluxe 5% / Suite 10% tier discounts automatically!)
    - `Penambahan Biaya`: `totalBaru - totalSaatIni` (formatted in Rupiah, `>= 0` since rate stays locked while occupied)
    - `Keterangan Tarif`: `kamar.getKeteranganTarif(lamaBaru)`
- Service method: `public Transaksi perpanjangInap(Kamar kamar, int tambahanMalam)` in `HotelService`:
  - Validates `kamar != null && kamar.isTerisi()`, `tambahanMalam >= 1 && tambahanMalam <= 90`, and `lamaSaatIni + tambahanMalam <= 365`.
  - Finds active `Transaksi` (`getTransaksiAktifByKamar(kamar.getNomor())`).
  - Computes `lamaBaru` and `totalBaru = kamar.hitungTotalBiaya(lamaBaru)`.
  - In MySQL mode: executes transactional `UPDATE transaksi SET lama_inap = ?, total_bayar = ? WHERE id_transaksi = ? AND status = 'Aktif (Check-In)'`, verifies `affected == 1`, commits, reloads via `muatSemuaDariDatabase()`.
  - In offline mode: updates in-memory `Kamar` (`checkIn(tamuAktif, lamaBaru)`) and active `Transaksi` (`lamaInap`, `totalBayar`).

### 5.4 Staff Roles (`Admin` vs `Resepsionis`) & Password Hashing

- **OOP Hierarchy (`pboprojectakhir.model`)**:
  - Convert `Pengguna` to `public abstract class Pengguna implements RingkasanEntitas` with fields `idUser`, `username`, `namaLengkap`, plus:
    - `public abstract String getRole();` (`"ADMIN"` or `"RESEPSIONIS"`)
    - `public abstract boolean bolehKelolaMasterKamar();`
    - `public boolean bolehOperasionalFrontDesk() { return true; }`
  - Add `Admin extends Pengguna` (`getRole() -> "ADMIN"`, `bolehKelolaMasterKamar() -> true`).
  - Add `Resepsionis extends Pengguna` (`getRole() -> "RESEPSIONIS"`, `bolehKelolaMasterKamar() -> false`).
  - `MainFrame` displays `"Staf: " + pengguna.getNamaLengkap() + " [" + pengguna.getRole() + "]"` in the sidebar.
  - Permission enforcement:
    - On `Data Kamar`, `"Tambah Kamar"`, `"Edit Harga"`, `"Hapus Kamar"`, and `"Mode Perbaikan"` are disabled for `Resepsionis` with tooltip `"Khusus peran Admin"`, while viewing the table and marking `Perlu Dibersihkan` -> `Kosong` remain enabled.
    - `HotelService` mutating room-master methods (`tambahKamar`, `updateHargaKamar`, `hapusKamar`, `ubahModePerbaikan`) accept or check role permission when invoked with a `Pengguna` (or expose overloaded permission-checked methods called by `MainFrame` while preserving clean service signatures for tests).

- **Salted SHA-256 (`pboprojectakhir.service.PasswordUtil`)**:
  - Format: `"sha256$" + hexSalt(16 bytes) + "$" + hexSha256(salt + ":" + plainPassword)`.
  - `hash(String plain)` generates random 16-byte `SecureRandom` salt + SHA-256 digest (`MessageDigest`).
  - `matches(String plain, String stored)`:
    - If `stored.startsWith("sha256$")`, extracts salt, computes SHA-256, compares constant-time via `MessageDigest.isEqual`.
    - Otherwise treats `stored` as legacy plaintext (`stored.equals(plain)`).
  - `isHashed(String stored)` returns `stored != null && stored.startsWith("sha256$")`.
  - During login (`autentikasiPengguna`): when MySQL matches a legacy plaintext password, immediately upgrades that row in `users` to `PasswordUtil.hash(pass)`!
  - Offline demo credentials (only when MySQL is unreachable): `"admin"` / `"admin123"` -> `Admin`, `"resepsionis"` / `"resepsionis123"` -> `Resepsionis`.

### 5.5 Housekeeping Room Status (`StatusKamar`)

```
  [Kosong] --(Check-In)--> [Terisi] --(Check-Out)--> [Perlu Dibersihkan]
     ^  |                                                     |
     |  +---(Admin: Mode Perbaikan / Selesai)---> [Perbaikan] |
     +--------------------(1-klik Tandai Siap)----------------+
```

- New enum `pboprojectakhir.model.StatusKamar`:
  - `KOSONG("Kosong")` (`GREEN_EMPTY = #286646`, `GREEN_HOVER = #1E5036`, contrast 6.82:1)
  - `TERISI("Terisi")` (`RED_OCCUPIED = #A8322A`, `RED_HOVER = #8A261F`, contrast 6.66:1)
  - `PERLU_DIBERSIHKAN("Perlu Dibersihkan")` (`AMBER_CLEAN = #9A5B13`, `AMBER_HOVER = #7D480C`, contrast 5.41:1)
  - `PERBAIKAN("Perbaikan")` (`SLATE_MAINT = #545861`, `SLATE_HOVER = #41454D`, contrast 7.13:1)
  - Helper `fromDb(String)` mapping database enum string safely (default `KOSONG`).
- `Kamar.java` uses `private StatusKamar status = StatusKamar.KOSONG;` (`getStatus()`, `isTerisi()` returns `status == StatusKamar.TERISI`, `isKosong()` returns `status == StatusKamar.KOSONG`, `checkOut()` sets `StatusKamar.PERLU_DIBERSIHKAN`, `tandaiSiap()` sets `StatusKamar.KOSONG`, `setStatus(StatusKamar)`).
- Service operations:
  - `prosesCheckOut(Kamar)`: updates `kamar.status = 'Perlu Dibersihkan' WHERE nomor_kamar = ? AND status = 'Terisi'` and finishes active `transaksi`.
  - `tandaiKamarSiap(Kamar)`: updates `kamar.status = 'Kosong' WHERE nomor_kamar = ? AND status IN ('Perlu Dibersihkan', 'Perbaikan')` (in UI: `"Perlu Dibersihkan"` clickable by both Admin & Resepsionis; `"Perbaikan"` clickable/togglable by Admin only).
  - `setModePerbaikan(Kamar, boolean perbaikan)`: allowed only when `!k.isTerisi()`; sets `'Perbaikan'` (from `'Kosong'`/`'Perlu Dibersihkan'`) or `'Kosong'` (from `'Perbaikan'`).
- UI integration:
  - `Matriks Kamar` bottom filters: `Semua`, `Kosong`, `Terisi`, `Perlu Dibersihkan`, `Perbaikan`, plus a `JComboBox` for room type (`Semua Tipe`, `Standard`, `Deluxe`, `Suite`).
  - Clicking a `Perlu Dibersihkan` room card confirms `"Tandai Kamar <nomor> sudah bersih dan siap digunakan (Kosong)?"`.
  - `Data Kamar` displays exact status (`Kosong`, `Terisi`, `Perlu Dibersihkan`, `Perbaikan`) and adds `"Tandai Siap"` + Admin-only `"Mode Perbaikan"` buttons.
  - Dashboard KPI strip keeps the 3 clean tiles (`TOTAL`, `KOSONG`, `TERISI`) and appends `"| N dibersihkan"` / `"| N perbaikan"` in `lblKpiPersen` whenever non-zero so staff never wonder why `Total != Kosong + Terisi`.

### 5.6 Smart Table Sorting, Period Filters, & Database Auto-Migration

- **Smart Table Sorting**:
  - Apply `TableRowSorter<DefaultTableModel>` to `tblKamar`, `tblTamu`, and `tblLaporan`.
  - Custom comparators:
    - Currency (`"Rp350.000"` -> `Long.parseLong(digits)`) on `Harga / Malam`, `Total Tagihan`, `Total Bayar`.
    - Integer (`"2 malam"` / `"2"` -> `Integer.parseInt(digits)`) on `Lama Inap` and `Malam`.
    - Date/Time (`"dd/MM/yyyy HH:mm"` or `"-"`) on `Check-In` and `Check-Out`.
- **Laporan Period & Date Filters**:
  - Keep `Status` pills (`Semua`, `Aktif`, `Selesai`) and add a `JComboBox` period selector in the `Laporan` bottom bar (`Semua Periode`, `Hari Ini`, `Bulan Ini`, plus dynamic `"Tanggal: dd MMM yyyy"` when triggered by clicking a date on `CalendarWidget`).
  - `exportCsv()` exports the active filtered/sorted rows (`getTransaksiTerfilter()`) with `Waktu Check-Out`.
- **Idempotent Startup Migration (`DatabaseConnection` / `HotelService.pastikanSkemaSiap()`)**:
  - When MySQL connects:
    1. Check `INFORMATION_SCHEMA.COLUMNS` for `users.role`: if absent, run `ALTER TABLE users ADD COLUMN role ENUM('ADMIN','RESEPSIONIS') NOT NULL DEFAULT 'ADMIN'`.
    2. Check `users.password` max length: if `< 128`, run `ALTER TABLE users MODIFY COLUMN password VARCHAR(128) NOT NULL`.
    3. Hash any existing row in `users` whose `password` does not start with `"sha256$"` using `PasswordUtil.hash(...)`.
    4. Insert default `'resepsionis'` user (`role = 'RESEPSIONIS'`, hashed `'resepsionis123'`) if `username = 'resepsionis'` does not exist (`INSERT IGNORE`).
    5. Check `INFORMATION_SCHEMA.COLUMNS.COLUMN_TYPE` for `kamar.status`: if it does not contain `'Perlu Dibersihkan'` or `'Perbaikan'`, run `ALTER TABLE kamar MODIFY COLUMN status ENUM('Kosong','Terisi','Perlu Dibersihkan','Perbaikan') NOT NULL DEFAULT 'Kosong'`.
  - Also update `database/hotel_nusantara.sql` directly with the evolved `users` (`role`, `VARCHAR(128)`), `kamar` (`status` 4-value ENUM), and seed `resepsionis` account (pre-hashed SHA-256).

### 5.7 Docs Sync & Permanent Regression Tests
- Update `SETUP_MYSQL.md` so step 3 references `mysql-connector-j-26.10.0.jar` and notes the default accounts (`admin` / `admin123` as `ADMIN`, `resepsionis` / `resepsionis123` as `RESEPSIONIS`) plus automatic schema migration.
- Move verification from the scratch directory into `C:\Users\USER\Documents\PboProjectAkhirKel5\PboProjectAkhir\test\pboprojectakhir\HotelAppTest.java` (zero external test framework dependencies, runnable via `javac` + `java` from project root) testing:
  - OOP polymorphism (`Pengguna` -> `Admin`/`Resepsionis`, `Kamar` -> `Standard`/`Deluxe`/`Suite`)
  - `PasswordUtil` salted SHA-256 hashing & constant-time verification
  - Validation rules & offline/MySQL CRUD (`tambahKamar`, `updateHargaKamar`, `hapusKamar`, `prosesCheckIn`, `perpanjangInap`, `prosesCheckOut` -> `Perlu Dibersihkan` -> `tandaiKamarSiap`, `setModePerbaikan`, `updateTamuAktif`, `tambahTugas`/`toggleTugas`/`hapusTugas`, `setCatatanShift`)
  - `StrukDialog` text generation & CSV export (`Waktu Check-Out`)
  - Swing EDT UI smoke verification across `LoginFrame` & `MainFrame` (all 6 screens, `TableRowSorter`, `CalendarWidget`, `SearchPillField`, zero dead `AbstractButton` listeners, and `clockTimer` cleanup on `dispose()`).

## 6. Decisions Left to the Builder

- Exact HTML/CSS-subset styling inside `StrukDialog`'s `JTextPane` (using `Theme` hex colors and clean monospace/tabular spacing).
- Exact spacing/layout arrangement of the `JComboBox` filters in the `Matriks Kamar` and `Laporan & Rekap` bottom bars while preserving single-row comfort at `1020x640` minimum frame size.
- Ensuring all test data created by `HotelAppTest.java` in live MySQL is cleaned up in a `finally` block (including restoring any migrated test rows if needed).
