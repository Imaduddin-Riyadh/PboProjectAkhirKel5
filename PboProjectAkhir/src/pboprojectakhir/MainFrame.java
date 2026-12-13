package pboprojectakhir;

import pboprojectakhir.model.Admin;
import pboprojectakhir.model.Kamar;
import pboprojectakhir.model.Pengguna;
import pboprojectakhir.model.StatusKamar;
import pboprojectakhir.model.Tamu;
import pboprojectakhir.model.Transaksi;
import pboprojectakhir.model.TugasHarian;
import pboprojectakhir.service.HotelService;
import pboprojectakhir.ui.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Jendela utama operasional Hotel Nusantara dengan tata letak berbasis desain Canva.
 */
public class MainFrame extends JFrame {
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter FMT_WAKTU_TABEL = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FMT_TANGGAL_SINGKAT = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter FMT_TANGGAL_LENGKAP = DateTimeFormatter.ofPattern("d MMMM yyyy", LOCALE_ID);

    private final HotelService service = new HotelService();
    private final Pengguna pengguna;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final JLabel lblJudulHalaman = new JLabel();
    private final JLabel lblKeterangan = new JLabel();
    private final SearchPillField topSearchPill = new SearchPillField("Cari kamar, tamu, transaksi...");
    private final SearchPillField dashSearchPill = new SearchPillField("Cari kamar atau tamu...");
    private final JPanel bottomButtonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));

    private final RoundedPanel errorBanner = new RoundedPanel(14, new Color(0xF9, 0xE8, 0xE6), Theme.RED_INK);
    private final JLabel lblErrorBanner = new JLabel();
    private RoundedButton btnDbStatus;

    private final List<RoundedButton> navButtons = new ArrayList<>();
    private final List<RoundedButton> matrixFilterButtons = new ArrayList<>();
    private final List<RoundedButton> laporanFilterButtons = new ArrayList<>();
    private String activeCardKey = "DASHBOARD";
    private String filterStatusMatriks = "SEMUA";
    private String filterTipeMatriks = "SEMUA";
    private String filterStatusLaporan = "SEMUA";
    private String filterPeriodeLaporan = "SEMUA";
    private LocalDate filterTanggalLaporan;

    private final JComboBox<String> cbFilterTipeMatriks = new JComboBox<>(
            new String[]{"Semua Tipe", "Standard", "Deluxe", "Suite"}
    );
    private final JComboBox<String> cbPeriodeLaporan = new JComboBox<>(
            new String[]{"Semua Periode", "Hari Ini", "Bulan Ini"}
    );
    private boolean updatingFilterCombos;

    private RoundedButton btnKamarTambah;
    private RoundedButton btnKamarEditHarga;
    private RoundedButton btnKamarHapus;
    private RoundedButton btnKamarTandaiSiap;
    private RoundedButton btnKamarPerbaikan;

    private final JLabel lblKpiTotal = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKpiKosong = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKpiTerisi = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKpiPersen = new JLabel("Okupansi: 0%");
    private final JProgressBar pbOkupansi = new JProgressBar(0, 100);
    private final JLabel lblClock = new JLabel("10:10", SwingConstants.CENTER);
    private final JLabel lblDate = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblDashPendapatan = new JLabel("Rp 0", SwingConstants.CENTER);
    private final JLabel lblDashRingkasTrx = new JLabel("", SwingConstants.CENTER);
    private final CalendarWidget calendarWidget = new CalendarWidget();
    private final JPanel taskListPanel = new ScrollableTaskPanel();
    private JScrollPane spTask;
    private int lastTaskWrapWidth = 128;
    private final JTextArea txtDashJournal = new JTextArea();

    private final JPanel matrixContainer = new JPanel(new BorderLayout());
    private final JPanel matrixGrid = new JPanel(new GridLayout(0, 4, 14, 14));
    private final JTextArea txtFullJournal = new JTextArea();
    private final JLabel lblJournalStatus = new JLabel("Tersimpan");
    private final JLabel lblTotalPendapatan = new JLabel("Total Pendapatan: Rp 0");

    private final CardLayout kamarStateLayout = new CardLayout();
    private final JPanel kamarStatePanel = new JPanel(kamarStateLayout);
    private final JLabel lblKamarEmpty = new JLabel("", SwingConstants.CENTER);
    private final RoundedButton btnKamarEmptyAction = new RoundedButton("Tambah Kamar", Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 16);

    private final CardLayout tamuStateLayout = new CardLayout();
    private final JPanel tamuStatePanel = new JPanel(tamuStateLayout);
    private final JLabel lblTamuEmpty = new JLabel("", SwingConstants.CENTER);
    private final RoundedButton btnTamuEmptyAction = new RoundedButton("Buka Status Kamar", Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 16);

    private final CardLayout laporanStateLayout = new CardLayout();
    private final JPanel laporanStatePanel = new JPanel(laporanStateLayout);
    private final JLabel lblLaporanEmpty = new JLabel("", SwingConstants.CENTER);
    private final RoundedButton btnLaporanEmptyAction = new RoundedButton("Reset Filter", Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 16);

    private final DefaultTableModel modelKamar = buatModelTabel(
            new String[]{"No. Kamar", "Tipe", "Fasilitas", "Harga / Malam", "Status", "Tamu Saat Ini"}
    );
    private final DefaultTableModel modelTamu = buatModelTabel(
            new String[]{"Nama Tamu", "No. HP", "No. Identitas", "Kamar", "Lama Inap", "Total Tagihan"}
    );
    private final DefaultTableModel modelLaporan = buatModelTabel(
            new String[]{"ID", "Kamar", "Tipe", "Tamu", "Check-In", "Check-Out", "Malam", "Total Bayar", "Status"}
    );

    private JTable tblKamar;
    private JTable tblTamu;
    private JTable tblLaporan;
    private Timer clockTimer;
    private boolean syncingSearch;

    public MainFrame(String username) {
        this(new Admin(0, username, username));
    }

    public MainFrame(Pengguna pengguna) {
        super("Sistem Manajemen Hotel | Hotel Nusantara");
        this.pengguna = pengguna != null ? pengguna : new Admin(0, "admin", "Administrator Hotel");
        UIManager.put("Button.disabledText", Theme.MUTED_BROWN);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1220, 740);
        setMinimumSize(new Dimension(1020, 640));
        setLocationRelativeTo(null);

        siapkanComboFilter();

        JPanel root = new JPanel(new BorderLayout());
        root.add(buatSidebar(), BorderLayout.WEST);
        root.add(buatAreaUtama(), BorderLayout.CENTER);
        setContentPane(root);

        pasangPintasanKeyboard();
        mulaiJamLive();
        tampilkanHalaman("DASHBOARD");
    }

    @Override
    public void dispose() {
        if (clockTimer != null) {
            clockTimer.stop();
        }
        super.dispose();
    }

    private void siapkanComboFilter() {
        gayaComboBox(cbFilterTipeMatriks, 118, "Filter tipe kamar", "Filter kamar berdasarkan tipe");
        cbFilterTipeMatriks.addActionListener(e -> {
            if (updatingFilterCombos) return;
            String sel = (String) cbFilterTipeMatriks.getSelectedItem();
            filterTipeMatriks = (sel == null || "Semua Tipe".equals(sel)) ? "SEMUA" : sel;
            refreshMatriks();
        });

        gayaComboBox(cbPeriodeLaporan, 156, "Filter periode laporan", "Filter transaksi berdasarkan periode atau tanggal");
        cbPeriodeLaporan.addActionListener(e -> {
            if (updatingFilterCombos) return;
            String sel = (String) cbPeriodeLaporan.getSelectedItem();
            if ("Hari Ini".equals(sel)) {
                filterPeriodeLaporan = "HARI_INI";
                filterTanggalLaporan = null;
                sinkronkanComboPeriodeLaporan();
            } else if ("Bulan Ini".equals(sel)) {
                filterPeriodeLaporan = "BULAN_INI";
                filterTanggalLaporan = null;
                sinkronkanComboPeriodeLaporan();
            } else if ("Semua Periode".equals(sel)) {
                filterPeriodeLaporan = "SEMUA";
                filterTanggalLaporan = null;
                sinkronkanComboPeriodeLaporan();
            }
            perbaruiKeteranganLaporan();
            refreshLaporan();
        });
    }

    private void gayaComboBox(JComboBox<String> combo, int width, String accessibleName, String tooltip) {
        combo.setFont(Theme.font(Font.BOLD, 11));
        combo.setBackground(Theme.SURFACE_WHITE);
        combo.setForeground(Theme.ESPRESSO_DARK);
        combo.setPreferredSize(new Dimension(width, 32));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.getAccessibleContext().setAccessibleName(accessibleName);
        combo.setToolTipText(tooltip);
    }

    private void sinkronkanComboTipeMatriks() {
        updatingFilterCombos = true;
        try {
            if ("SEMUA".equals(filterTipeMatriks)) {
                cbFilterTipeMatriks.setSelectedIndex(0);
            } else {
                cbFilterTipeMatriks.setSelectedItem(filterTipeMatriks);
            }
        } finally {
            updatingFilterCombos = false;
        }
    }

    private void sinkronkanComboPeriodeLaporan() {
        updatingFilterCombos = true;
        try {
            cbPeriodeLaporan.removeAllItems();
            cbPeriodeLaporan.addItem("Semua Periode");
            cbPeriodeLaporan.addItem("Hari Ini");
            cbPeriodeLaporan.addItem("Bulan Ini");
            if ("TANGGAL".equals(filterPeriodeLaporan) && filterTanggalLaporan != null) {
                String labelTgl = "Tanggal: " + filterTanggalLaporan.format(FMT_TANGGAL_SINGKAT);
                cbPeriodeLaporan.addItem(labelTgl);
                cbPeriodeLaporan.setSelectedItem(labelTgl);
            } else if ("HARI_INI".equals(filterPeriodeLaporan)) {
                cbPeriodeLaporan.setSelectedItem("Hari Ini");
            } else if ("BULAN_INI".equals(filterPeriodeLaporan)) {
                cbPeriodeLaporan.setSelectedItem("Bulan Ini");
            } else {
                cbPeriodeLaporan.setSelectedItem("Semua Periode");
            }
        } finally {
            updatingFilterCombos = false;
        }
    }

    private void pasangPintasanKeyboard() {
        KeyStroke ctrlF = KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(ctrlF, "fokusPencarian");
        getRootPane().getActionMap().put("fokusPencarian", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if ("DASHBOARD".equals(activeCardKey)) {
                    dashSearchPill.focusInput();
                } else {
                    topSearchPill.focusInput();
                }
            }
        });
    }

    private static DefaultTableModel buatModelTabel(String[] kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    private JPanel buatSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR_BROWN);
        sidebar.setPreferredSize(new Dimension(244, 0));
        sidebar.setBorder(new EmptyBorder(24, 16, 18, 16));

        JLabel lblHotel = new JLabel("HOTEL");
        lblHotel.setFont(Theme.trackedFont(Font.BOLD, 16, 0.26f));
        lblHotel.setForeground(Theme.TEXT_LIGHT);
        lblHotel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSubHotel = new JLabel("NUSANTARA");
        lblSubHotel.setFont(Theme.trackedFont(Font.PLAIN, 12, 0.28f));
        lblSubHotel.setForeground(Theme.TEXT_CREAM);
        lblSubHotel.setAlignmentX(Component.CENTER_ALIGNMENT);

        String infoStaf = "Staf: " + pengguna.getNamaLengkap() + " [" + pengguna.getRole() + "]";
        JLabel lblUser = new JLabel(infoStaf);
        lblUser.setFont(Theme.font(Font.PLAIN, 11));
        lblUser.setForeground(Theme.TEXT_CREAM);
        lblUser.setToolTipText(infoStaf);
        lblUser.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(lblHotel);
        sidebar.add(Box.createVerticalStrut(2));
        sidebar.add(lblSubHotel);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(lblUser);
        sidebar.add(Box.createVerticalStrut(22));

        tambahTombolNav(sidebar, "Dashboard", "DASHBOARD");
        tambahTombolNav(sidebar, "Status Kamar", "MATRIKS");
        tambahTombolNav(sidebar, "Data Kamar", "KAMAR");
        tambahTombolNav(sidebar, "Data Tamu", "TAMU");
        tambahTombolNav(sidebar, "Laporan & Rekap", "LAPORAN");
        tambahTombolNav(sidebar, "Catatan Shift", "CATATAN");

        sidebar.add(Box.createVerticalGlue());

        btnDbStatus = new RoundedButton(
                "",
                Theme.GREEN_EMPTY,
                Theme.GREEN_HOVER,
                Theme.TEXT_LIGHT,
                16
        );
        btnDbStatus.setFont(Theme.font(Font.BOLD, 10));
        btnDbStatus.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        btnDbStatus.setPreferredSize(new Dimension(204, 30));
        btnDbStatus.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnDbStatus.addActionListener(e -> cobaHubungkanUlangDb());
        perbaruiBadgeDb();
        sidebar.add(btnDbStatus);
        sidebar.add(Box.createVerticalStrut(10));

        RoundedButton btnLogout = new RoundedButton("Logout", Theme.RED_OCCUPIED, Theme.RED_HOVER, Theme.TEXT_LIGHT, 22);
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnLogout.setPreferredSize(new Dimension(204, 38));
        btnLogout.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLogout.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this, "Keluar ke halaman login?", "Konfirmasi Logout", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                dispose();
                new LoginFrame().setVisible(true);
            }
        });
        sidebar.add(btnLogout);

        return sidebar;
    }

    private void perbaruiBadgeDb() {
        if (btnDbStatus == null) return;
        if (service.isDbConnected()) {
            btnDbStatus.setText("DB: MySQL Terhubung");
            btnDbStatus.setColors(Theme.GREEN_EMPTY, Theme.GREEN_HOVER, Theme.TEXT_LIGHT);
            btnDbStatus.setToolTipText("Klik untuk memuat ulang data dari MySQL");
        } else {
            btnDbStatus.setText("DB: Mode Offline (Hubungkan)");
            btnDbStatus.setColors(Theme.ESPRESSO_DARK, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT);
            btnDbStatus.setToolTipText("Klik untuk mencoba koneksi ke MySQL");
        }
    }

    private void cobaHubungkanUlangDb() {
        boolean connected = service.reconnectDatabase();
        perbaruiBadgeDb();
        refreshSemuaData();
        if (connected) {
            JOptionPane.showMessageDialog(this, "Koneksi MySQL berhasil dan data telah dimuat ulang.");
        } else {
            String err = service.getLastError();
            JOptionPane.showMessageDialog(
                    this,
                    "MySQL belum dapat dihubungi. Aplikasi tetap berjalan dalam mode offline.\n"
                            + (err == null || err.isBlank() ? "" : err),
                    "Koneksi MySQL",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private void tambahTombolNav(JPanel sidebar, String label, String cardKey) {
        RoundedButton btn = new RoundedButton(label, Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 22);
        btn.putClientProperty("cardKey", cardKey);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(204, 38));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.addActionListener(e -> tampilkanHalaman(cardKey));
        navButtons.add(btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(10));
    }

    private JPanel buatAreaUtama() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.CANVAS_TAUPE);

        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(Theme.CARD_BEIGE);
        topBar.setBorder(new EmptyBorder(10, 20, 10, 20));

        JPanel infoWrap = new JPanel(new GridBagLayout());
        infoWrap.setOpaque(false);
        GridBagConstraints ic = new GridBagConstraints();
        ic.anchor = GridBagConstraints.WEST;
        ic.weightx = 1.0;

        JPanel infoBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        infoBox.setOpaque(false);
        lblJudulHalaman.setFont(Theme.trackedFont(Font.BOLD, 13, 0.14f));
        lblJudulHalaman.setForeground(Theme.ESPRESSO_DARK);
        lblKeterangan.setFont(Theme.font(Font.PLAIN, 12));
        lblKeterangan.setForeground(Theme.MUTED_BROWN);
        infoBox.add(lblJudulHalaman);
        infoBox.add(lblKeterangan);
        infoWrap.add(infoBox, ic);
        topBar.add(infoWrap, BorderLayout.CENTER);

        topSearchPill.setPreferredSize(new Dimension(255, 34));
        topSearchPill.addSearchListener(() -> sinkronkanPencarian(topSearchPill, dashSearchPill));
        topSearchPill.addActionListener(e -> jalankanPencarianCerdas(topSearchPill));
        topBar.add(topSearchPill, BorderLayout.EAST);

        errorBanner.setLayout(new BorderLayout(10, 0));
        errorBanner.setBorder(new EmptyBorder(8, 14, 8, 12));
        errorBanner.setVisible(false);

        lblErrorBanner.setFont(Theme.font(Font.BOLD, 12));
        lblErrorBanner.setForeground(Theme.RED_INK);
        errorBanner.add(lblErrorBanner, BorderLayout.CENTER);

        JPanel errBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        errBtns.setOpaque(false);
        RoundedButton btnRetryDb = new RoundedButton("Coba Lagi", Theme.RED_OCCUPIED, Theme.RED_HOVER, Theme.TEXT_LIGHT, 12);
        btnRetryDb.setFont(Theme.font(Font.BOLD, 11));
        btnRetryDb.setPreferredSize(new Dimension(92, 26));
        btnRetryDb.addActionListener(e -> cobaHubungkanUlangDb());

        RoundedButton btnDismissErr = new RoundedButton("Tutup", Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 12);
        btnDismissErr.setFont(Theme.font(Font.BOLD, 11));
        btnDismissErr.setPreferredSize(new Dimension(70, 26));
        btnDismissErr.addActionListener(e -> {
            service.clearLastError();
            perbaruiBannerError();
        });
        errBtns.add(btnRetryDb);
        errBtns.add(btnDismissErr);
        errorBanner.add(errBtns, BorderLayout.EAST);

        JPanel centerWrapper = new JPanel(new BorderLayout(0, 10));
        centerWrapper.setOpaque(false);
        centerWrapper.setBorder(new EmptyBorder(16, 18, 16, 18));

        centerWrapper.add(errorBanner, BorderLayout.NORTH);

        cardPanel.setOpaque(false);
        cardPanel.add(buatPanelDashboard(), "DASHBOARD");
        cardPanel.add(buatPanelMatriks(), "MATRIKS");
        cardPanel.add(buatPanelKamar(), "KAMAR");
        cardPanel.add(buatPanelTamu(), "TAMU");
        cardPanel.add(buatPanelLaporan(), "LAPORAN");
        cardPanel.add(buatPanelCatatan(), "CATATAN");
        centerWrapper.add(cardPanel, BorderLayout.CENTER);

        bottomButtonBar.setBackground(Theme.CARD_BEIGE);
        bottomButtonBar.setBorder(new EmptyBorder(6, 14, 6, 14));

        main.add(topBar, BorderLayout.NORTH);
        main.add(centerWrapper, BorderLayout.CENTER);
        main.add(bottomButtonBar, BorderLayout.SOUTH);
        return main;
    }

    private void sinkronkanPencarian(SearchPillField sumber, SearchPillField target) {
        if (syncingSearch) return;
        syncingSearch = true;
        try {
            target.setText(sumber.getText());
        } finally {
            syncingSearch = false;
        }
        refreshSemuaData();
    }

    private void jalankanPencarianCerdas(SearchPillField sumber) {
        SearchPillField target = (sumber == dashSearchPill) ? topSearchPill : dashSearchPill;
        sinkronkanPencarian(sumber, target);
        String q = sumber.getText().trim().toUpperCase(LOCALE_ID);
        if (q.startsWith("TRX-") || "AKTIF".equals(q) || "SELESAI".equals(q)) {
            filterStatusLaporan = "SEMUA";
            filterPeriodeLaporan = "SEMUA";
            filterTanggalLaporan = null;
            tampilkanHalaman("LAPORAN");
        } else {
            if (!"MATRIKS".equals(activeCardKey)) {
                filterStatusMatriks = "SEMUA";
                filterTipeMatriks = "SEMUA";
            }
            tampilkanHalaman("MATRIKS");
        }
    }

    private void perbaruiBannerError() {
        String err = service.getLastError();
        boolean show = err != null && !err.isBlank();
        if (show) {
            lblErrorBanner.setText("Gangguan database: " + err);
        }
        if (errorBanner.isVisible() != show) {
            errorBanner.setVisible(show);
            errorBanner.revalidate();
            errorBanner.repaint();
        }
    }

    private JPanel buatPanelDashboard() {
        JPanel dash = new JPanel(new GridBagLayout());
        dash.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.insets = new Insets(6, 6, 6, 6);

        RoundedPanel kpiCard = new RoundedPanel(22, Theme.CARD_BEIGE);
        kpiCard.setLayout(new BorderLayout(0, 8));
        kpiCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 10, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(buatMiniKpi(
                "TOTAL", lblKpiTotal, Theme.ESPRESSO_DARK,
                "Lihat semua kamar", "Buka Data Kamar",
                e -> tampilkanHalaman("KAMAR")
        ));
        kpiRow.add(buatMiniKpi(
                "KOSONG", lblKpiKosong, Theme.GREEN_INK,
                "Lihat kamar kosong", "Buka Status Kamar dengan filter Kosong",
                e -> {
                    filterStatusMatriks = "KOSONG";
                    filterTipeMatriks = "SEMUA";
                    tampilkanHalaman("MATRIKS");
                }
        ));
        kpiRow.add(buatMiniKpi(
                "TERISI", lblKpiTerisi, Theme.RED_INK,
                "Lihat tamu aktif", "Buka Data Tamu Aktif",
                e -> tampilkanHalaman("TAMU")
        ));
        kpiCard.add(kpiRow, BorderLayout.CENTER);

        JPanel progWrap = new JPanel(new BorderLayout(0, 4));
        progWrap.setOpaque(false);
        lblKpiPersen.setFont(Theme.font(Font.BOLD, 11));
        lblKpiPersen.setForeground(Theme.ESPRESSO_DARK);
        pbOkupansi.setForeground(Theme.SIDEBAR_BROWN);
        pbOkupansi.setBackground(Theme.SURFACE_WHITE);
        pbOkupansi.setBorderPainted(false);
        pbOkupansi.setPreferredSize(new Dimension(0, 7));
        progWrap.add(lblKpiPersen, BorderLayout.NORTH);
        progWrap.add(pbOkupansi, BorderLayout.SOUTH);
        kpiCard.add(progWrap, BorderLayout.SOUTH);

        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; g.gridheight = 1;
        g.weightx = 0.37; g.weighty = 0.22;
        dash.add(kpiCard, g);

        dashSearchPill.setPreferredSize(new Dimension(100, 38));
        dashSearchPill.addSearchListener(() -> sinkronkanPencarian(dashSearchPill, topSearchPill));
        dashSearchPill.addActionListener(e -> jalankanPencarianCerdas(dashSearchPill));

        g.gridx = 0; g.gridy = 1; g.gridwidth = 2; g.gridheight = 1;
        g.weightx = 0.37; g.weighty = 0.0;
        dash.add(dashSearchPill, g);

        RoundedPanel journalCard = new RoundedPanel(22, Theme.SIDEBAR_BROWN);
        journalCard.setLayout(new BorderLayout(0, 8));
        journalCard.setBorder(new EmptyBorder(14, 14, 14, 14));

        JLabel lblJournal = new JLabel("CATATAN SHIFT", SwingConstants.CENTER);
        lblJournal.setFont(Theme.trackedFont(Font.BOLD, 12, 0.20f));
        lblJournal.setForeground(Theme.TEXT_LIGHT);
        journalCard.add(lblJournal, BorderLayout.NORTH);

        txtDashJournal.setLineWrap(true);
        txtDashJournal.setWrapStyleWord(true);
        txtDashJournal.setEditable(false);
        txtDashJournal.setOpaque(false);
        txtDashJournal.setForeground(Theme.TEXT_CREAM);
        txtDashJournal.setFont(Theme.font(Font.PLAIN, 12));
        JScrollPane spJournal = new JScrollPane(txtDashJournal);
        spJournal.setOpaque(false);
        spJournal.getViewport().setOpaque(false);
        spJournal.setBorder(BorderFactory.createEmptyBorder());
        journalCard.add(spJournal, BorderLayout.CENTER);

        RoundedButton btnBukaJournal = new RoundedButton("Buka Catatan", Theme.ESPRESSO_DARK, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 14);
        btnBukaJournal.setFont(Theme.font(Font.BOLD, 11));
        btnBukaJournal.setPreferredSize(new Dimension(0, 32));
        btnBukaJournal.addActionListener(e -> tampilkanHalaman("CATATAN"));
        journalCard.add(btnBukaJournal, BorderLayout.SOUTH);

        g.gridx = 0; g.gridy = 2; g.gridwidth = 1; g.gridheight = 2;
        g.weightx = 0.18; g.weighty = 0.78;
        dash.add(journalCard, g);

        RoundedPanel clockCard = new RoundedPanel(22, Theme.CARD_BEIGE);
        clockCard.setLayout(new BorderLayout(0, 6));
        clockCard.setBorder(new EmptyBorder(16, 12, 16, 12));

        JLabel lblLoc = new JLabel("Front Desk", SwingConstants.CENTER);
        lblLoc.setFont(Theme.font(Font.BOLD, 11));
        lblLoc.setForeground(Theme.MUTED_BROWN);

        lblClock.setFont(Theme.font(Font.BOLD, 34));
        lblClock.setForeground(Theme.CLOCK_MOCHA);

        lblDate.setFont(Theme.font(Font.BOLD, 12));
        lblDate.setForeground(Theme.ESPRESSO_DARK);

        clockCard.add(lblLoc, BorderLayout.NORTH);
        clockCard.add(lblClock, BorderLayout.CENTER);
        clockCard.add(lblDate, BorderLayout.SOUTH);

        g.gridx = 1; g.gridy = 2; g.gridwidth = 1; g.gridheight = 1;
        g.weightx = 0.19; g.weighty = 0.50;
        dash.add(clockCard, g);

        RoundedPanel taskCard = new RoundedPanel(22, Theme.SIDEBAR_BROWN);
        taskCard.setLayout(new BorderLayout(0, 10));
        taskCard.setBorder(new EmptyBorder(16, 16, 14, 16));

        JLabel lblTaskTitle = new JLabel("TUGAS HARI INI", SwingConstants.CENTER);
        lblTaskTitle.setFont(Theme.trackedFont(Font.BOLD, 13, 0.20f));
        lblTaskTitle.setForeground(Theme.TEXT_LIGHT);
        taskCard.add(lblTaskTitle, BorderLayout.NORTH);

        taskListPanel.setOpaque(false);
        taskListPanel.setLayout(new GridBagLayout());
        spTask = new JScrollPane(taskListPanel);
        spTask.setOpaque(false);
        spTask.getViewport().setOpaque(false);
        spTask.setBorder(BorderFactory.createEmptyBorder());
        spTask.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        spTask.getVerticalScrollBar().setUnitIncrement(14);
        spTask.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int w = hitungLebarTeksTugas();
                if (Math.abs(w - lastTaskWrapWidth) >= 8) {
                    lastTaskWrapWidth = w;
                    perbaruiLebarSemuaTugas();
                }
            }
        });
        taskCard.add(spTask, BorderLayout.CENTER);

        RoundedButton btnAddTask = new RoundedButton("+ Tambah Tugas", Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 14);
        btnAddTask.setFont(Theme.font(Font.BOLD, 11));
        btnAddTask.setPreferredSize(new Dimension(0, 32));
        btnAddTask.addActionListener(e -> tambahTugasBaru());
        taskCard.add(btnAddTask, BorderLayout.SOUTH);

        g.gridx = 2; g.gridy = 0; g.gridwidth = 1; g.gridheight = 3;
        g.weightx = 0.33; g.weighty = 0.72;
        dash.add(taskCard, g);

        RoundedPanel folderCard = new RoundedPanel(22, Theme.CARD_BEIGE);
        folderCard.setLayout(new GridLayout(1, 3, 10, 0));
        folderCard.setBorder(new EmptyBorder(6, 10, 6, 10));

        FolderIconButton fMatriks = new FolderIconButton("Status Kamar");
        fMatriks.addActionListener(e -> tampilkanHalaman("MATRIKS"));
        FolderIconButton fTamu = new FolderIconButton("Data Tamu");
        fTamu.addActionListener(e -> tampilkanHalaman("TAMU"));
        FolderIconButton fLaporan = new FolderIconButton("Laporan");
        fLaporan.addActionListener(e -> tampilkanHalaman("LAPORAN"));
        folderCard.add(fMatriks);
        folderCard.add(fTamu);
        folderCard.add(fLaporan);

        g.gridx = 1; g.gridy = 3; g.gridwidth = 2; g.gridheight = 1;
        g.weightx = 0.52; g.weighty = 0.28;
        dash.add(folderCard, g);

        RoundedPanel rightCol = new RoundedPanel(24, Theme.CARD_BEIGE);
        rightCol.setPunchHole(true);
        rightCol.setLayout(new BorderLayout(0, 10));
        rightCol.setBorder(new EmptyBorder(42, 14, 12, 14));

        RoundedImageLabel lblLoungePhoto = new RoundedImageLabel(
                "hotel_lounge.jpg", 252, 102, 16, "Lobi Hotel Nusantara"
        );

        JButton revBox = buatKartuInteraktif(
                Theme.SIDEBAR_BROWN,
                Theme.MOCHA_HOVER,
                Theme.ESPRESSO_DARK,
                null,
                16,
                "Buka Laporan Pendapatan",
                "Klik untuk membuka Laporan & Rekap pendapatan",
                e -> {
                    filterStatusLaporan = "SEMUA";
                    filterPeriodeLaporan = "SEMUA";
                    filterTanggalLaporan = null;
                    tampilkanHalaman("LAPORAN");
                }
        );
        revBox.setLayout(new BorderLayout(0, 2));
        revBox.setBorder(new EmptyBorder(9, 12, 9, 12));

        JLabel lblRevTitle = new JLabel("PENDAPATAN", SwingConstants.CENTER);
        lblRevTitle.setFont(Theme.trackedFont(Font.BOLD, 10, 0.18f));
        lblRevTitle.setForeground(Theme.TEXT_CREAM);

        lblDashPendapatan.setFont(Theme.font(Font.BOLD, 18));
        lblDashPendapatan.setForeground(Theme.TEXT_LIGHT);

        lblDashRingkasTrx.setFont(Theme.font(Font.PLAIN, 11));
        lblDashRingkasTrx.setForeground(Theme.TEXT_CREAM);

        revBox.add(lblRevTitle, BorderLayout.NORTH);
        revBox.add(lblDashPendapatan, BorderLayout.CENTER);
        revBox.add(lblDashRingkasTrx, BorderLayout.SOUTH);

        JPanel rightTop = new JPanel(new BorderLayout(0, 8));
        rightTop.setOpaque(false);
        rightTop.add(lblLoungePhoto, BorderLayout.NORTH);
        rightTop.add(revBox, BorderLayout.CENTER);

        calendarWidget.setOnDateSelected(date -> {
            filterTanggalLaporan = date;
            filterPeriodeLaporan = "TANGGAL";
            filterStatusLaporan = "SEMUA";
            tampilkanHalaman("LAPORAN");
        });

        rightCol.add(rightTop, BorderLayout.NORTH);
        rightCol.add(calendarWidget, BorderLayout.CENTER);

        g.gridx = 3; g.gridy = 0; g.gridwidth = 1; g.gridheight = 4;
        g.weightx = 0.30; g.weighty = 1.0;
        dash.add(rightCol, g);

        return dash;
    }

    private JButton buatKartuInteraktif(Color bg, Color hover, Color pressed, Color borderColor,
                                        int radius, String accessibleName, String tooltip, ActionListener aksi) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color fill = getModel().isPressed()
                        ? pressed
                        : (getModel().isRollover() ? hover : bg);
                g2.setColor(fill);
                g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, radius, radius);

                if (borderColor != null) {
                    g2.setColor(borderColor);
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, radius, radius);
                }

                if (isFocusOwner()) {
                    g2.setColor(Theme.contrastFocusColor(fill));
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, Math.max(4, radius - 4), Math.max(4, radius - 4));
                }
                g2.dispose();
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.getAccessibleContext().setAccessibleName(accessibleName);
        btn.setToolTipText(tooltip);
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.repaint(); }
            @Override public void mouseExited(MouseEvent e) { btn.repaint(); }
        });
        btn.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { btn.repaint(); }
            @Override public void focusLost(FocusEvent e) { btn.repaint(); }
        });
        btn.addActionListener(aksi);
        return btn;
    }

    private JButton buatMiniKpi(String judul, JLabel lblAngka, Color warnaAngka,
                                String accessibleName, String tooltip, ActionListener aksi) {
        JButton tile = buatKartuInteraktif(
                Theme.SURFACE_WHITE,
                Theme.CARD_BEIGE_HOV,
                Theme.CARD_BEIGE,
                Theme.BORDER_SOFT,
                14,
                accessibleName,
                tooltip,
                aksi
        );
        tile.setLayout(new BorderLayout(0, 2));
        tile.setBorder(new EmptyBorder(8, 6, 8, 6));

        JLabel lblT = new JLabel(judul, SwingConstants.CENTER);
        lblT.setFont(Theme.font(Font.BOLD, 10));
        lblT.setForeground(Theme.ESPRESSO_DARK);

        lblAngka.setFont(Theme.font(Font.BOLD, 20));
        lblAngka.setForeground(warnaAngka);

        tile.add(lblT, BorderLayout.NORTH);
        tile.add(lblAngka, BorderLayout.CENTER);
        return tile;
    }

    private JPanel buatPanelMatriks() {
        matrixContainer.setOpaque(false);
        matrixGrid.setOpaque(false);
        return matrixContainer;
    }

    private JPanel buatPanelKamar() {
        tblKamar = buatTabelStyled(modelKamar);
        tblKamar.getColumnModel().getColumn(3).setCellRenderer(buatRendererSel(SwingConstants.RIGHT));
        tblKamar.getColumnModel().getColumn(4).setCellRenderer(buatRendererStatusKamar());
        aturLebarKolom(tblKamar, new int[]{74, 70, 395, 104, 114, 125}, new int[]{68, 64, 365, 96, 106, 92});

        TableRowSorter<DefaultTableModel> sorterKamar = new TableRowSorter<>(modelKamar);
        sorterKamar.setComparator(3, Comparator.comparingLong(MainFrame::parseAngkaLong));
        tblKamar.setRowSorter(sorterKamar);

        tblKamar.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                perbaruiTombolAksiKamar();
            }
        });
        tblKamar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblKamar.getSelectedRow() >= 0 && pengguna.bolehKelolaMasterKamar()) {
                    dialogEditHargaKamar();
                }
            }
        });
        tblKamar.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && tblKamar.getSelectedRow() >= 0 && pengguna.bolehKelolaMasterKamar()) {
                    e.consume();
                    dialogEditHargaKamar();
                }
            }
        });

        RoundedPanel tableWrap = bungkusTabel(tblKamar);
        btnKamarEmptyAction.addActionListener(e -> {
            if (service.getDaftarKamar().isEmpty()) {
                if (pengguna.bolehKelolaMasterKamar()) {
                    dialogTambahKamar();
                }
            } else {
                resetPencarian();
            }
        });
        JPanel emptyPanel = buatEmptyStatePanel(lblKamarEmpty, btnKamarEmptyAction);

        kamarStatePanel.setOpaque(false);
        kamarStatePanel.add(tableWrap, "TABLE");
        kamarStatePanel.add(emptyPanel, "EMPTY");
        return kamarStatePanel;
    }

    private JPanel buatPanelTamu() {
        tblTamu = buatTabelStyled(modelTamu);
        tblTamu.getColumnModel().getColumn(5).setCellRenderer(buatRendererSel(SwingConstants.RIGHT));
        aturLebarKolom(tblTamu, new int[]{180, 130, 165, 76, 92, 132}, new int[]{120, 100, 120, 64, 76, 110});

        TableRowSorter<DefaultTableModel> sorterTamu = new TableRowSorter<>(modelTamu);
        sorterTamu.setComparator(4, Comparator.comparingInt(MainFrame::parseAngkaInt));
        sorterTamu.setComparator(5, Comparator.comparingLong(MainFrame::parseAngkaLong));
        tblTamu.setRowSorter(sorterTamu);

        tblTamu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblTamu.getSelectedRow() >= 0) {
                    checkOutDariTabelTamu();
                }
            }
        });
        tblTamu.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && tblTamu.getSelectedRow() >= 0) {
                    e.consume();
                    checkOutDariTabelTamu();
                }
            }
        });

        RoundedPanel tableWrap = bungkusTabel(tblTamu);
        btnTamuEmptyAction.addActionListener(e -> {
            if (service.hitungKamarTerisi() == 0) {
                tampilkanHalaman("MATRIKS");
            } else {
                resetPencarian();
            }
        });
        JPanel emptyPanel = buatEmptyStatePanel(lblTamuEmpty, btnTamuEmptyAction);

        tamuStatePanel.setOpaque(false);
        tamuStatePanel.add(tableWrap, "TABLE");
        tamuStatePanel.add(emptyPanel, "EMPTY");
        return tamuStatePanel;
    }

    private JPanel buatPanelLaporan() {
        tblLaporan = buatTabelStyled(modelLaporan);
        DefaultTableCellRenderer rightRenderer = buatRendererSel(SwingConstants.RIGHT);
        tblLaporan.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);
        tblLaporan.getColumnModel().getColumn(7).setCellRenderer(rightRenderer);
        aturLebarKolom(
                tblLaporan,
                new int[]{74, 62, 76, 124, 128, 128, 60, 110, 138},
                new int[]{68, 56, 68, 96, 122, 122, 54, 100, 126}
        );

        TableRowSorter<DefaultTableModel> sorterLaporan = new TableRowSorter<>(modelLaporan);
        Comparator<Object> cmpWaktu = Comparator.comparing(MainFrame::parseWaktuTabel);
        sorterLaporan.setComparator(4, cmpWaktu);
        sorterLaporan.setComparator(5, cmpWaktu);
        sorterLaporan.setComparator(6, Comparator.comparingInt(MainFrame::parseAngkaInt));
        sorterLaporan.setComparator(7, Comparator.comparingLong(MainFrame::parseAngkaLong));
        tblLaporan.setRowSorter(sorterLaporan);

        tblLaporan.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblLaporan.getSelectedRow() >= 0) {
                    lihatStrukTerpilih();
                }
            }
        });
        tblLaporan.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && tblLaporan.getSelectedRow() >= 0) {
                    e.consume();
                    lihatStrukTerpilih();
                }
            }
        });

        RoundedPanel tableWrap = bungkusTabel(tblLaporan);

        btnLaporanEmptyAction.addActionListener(e -> {
            if (service.getDaftarTransaksi().isEmpty()) {
                tampilkanHalaman("MATRIKS");
            } else {
                filterStatusLaporan = "SEMUA";
                filterPeriodeLaporan = "SEMUA";
                filterTanggalLaporan = null;
                sinkronkanComboPeriodeLaporan();
                perbaruiKeteranganLaporan();
                resetPencarian();
                perbaruiTombolFilterLaporan();
            }
        });
        JPanel emptyPanel = buatEmptyStatePanel(lblLaporanEmpty, btnLaporanEmptyAction);

        laporanStatePanel.setOpaque(false);
        laporanStatePanel.add(tableWrap, "TABLE");
        laporanStatePanel.add(emptyPanel, "EMPTY");

        JPanel outer = new JPanel(new BorderLayout(0, 12));
        outer.setOpaque(false);
        outer.add(laporanStatePanel, BorderLayout.CENTER);

        RoundedPanel info = new RoundedPanel(18, Theme.CARD_BEIGE);
        info.setLayout(new FlowLayout(FlowLayout.RIGHT, 16, 10));
        lblTotalPendapatan.setFont(Theme.font(Font.BOLD, 14));
        lblTotalPendapatan.setForeground(Theme.ESPRESSO_DARK);
        info.add(lblTotalPendapatan);
        outer.add(info, BorderLayout.SOUTH);
        return outer;
    }

    private static long parseAngkaLong(Object value) {
        if (value == null) return 0L;
        String digits = value.toString().replaceAll("[^0-9-]", "");
        if (digits.isEmpty() || "-".equals(digits)) return 0L;
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    private static int parseAngkaInt(Object value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(Integer.MIN_VALUE, parseAngkaLong(value)));
    }

    private static LocalDateTime parseWaktuTabel(Object value) {
        if (value == null) return LocalDateTime.MIN;
        String text = value.toString().trim();
        if (text.isEmpty() || "-".equals(text)) return LocalDateTime.MIN;
        try {
            return LocalDateTime.parse(text, FMT_WAKTU_TABEL);
        } catch (DateTimeParseException ex) {
            return LocalDateTime.MIN;
        }
    }

    private JPanel buatEmptyStatePanel(JLabel lblPesan, RoundedButton btnAksi) {
        RoundedPanel emptyCard = new RoundedPanel(20, Theme.CARD_BEIGE);
        emptyCard.setLayout(new GridBagLayout());

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        lblPesan.setFont(Theme.font(Font.BOLD, 14));
        lblPesan.setForeground(Theme.ESPRESSO_DARK);
        lblPesan.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnAksi.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnAksi.setPreferredSize(new Dimension(190, 36));

        inner.add(lblPesan);
        inner.add(Box.createVerticalStrut(12));
        inner.add(btnAksi);
        emptyCard.add(inner);
        return emptyCard;
    }

    private DefaultTableCellRenderer buatRendererSel(int align) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(align);
                setBorder(new EmptyBorder(0, 8, 0, 10));
                return this;
            }
        };
    }

    private DefaultTableCellRenderer buatRendererStatusKamar() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 8, 0, 10));
                setFont(Theme.font(Font.BOLD, 12));
                StatusKamar status = StatusKamar.fromDb(value == null ? "" : value.toString());
                switch (status) {
                    case TERISI:
                        setForeground(Theme.RED_INK);
                        break;
                    case PERLU_DIBERSIHKAN:
                        setForeground(Theme.AMBER_INK);
                        break;
                    case PERBAIKAN:
                        setForeground(Theme.SLATE_INK);
                        break;
                    default:
                        setForeground(Theme.GREEN_INK);
                        break;
                }
                return this;
            }
        };
    }

    private void aturLebarKolom(JTable table, int[] lebar, int[] minLebar) {
        for (int i = 0; i < lebar.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
            if (minLebar != null && i < minLebar.length) {
                table.getColumnModel().getColumn(i).setMinWidth(minLebar[i]);
            }
        }
    }

    private JTable buatTabelStyled(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(34);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setForeground(Theme.ESPRESSO_DARK);
        table.setBackground(Theme.SURFACE_WHITE);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setGridColor(Theme.CARD_BEIGE);
        table.setSelectionBackground(Theme.CARD_BEIGE);
        table.setSelectionForeground(Theme.ESPRESSO_DARK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, buatRendererSel(SwingConstants.LEFT));

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.font(Font.BOLD, 12));
        header.setBackground(Theme.CARD_BEIGE);
        header.setForeground(Theme.ESPRESSO_DARK);
        header.setPreferredSize(new Dimension(0, 36));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                String teks = value == null ? "" : value.toString();
                if (t != null && t.getRowSorter() != null) {
                    int modelCol = t.convertColumnIndexToModel(column);
                    for (RowSorter.SortKey sk : t.getRowSorter().getSortKeys()) {
                        if (sk.getColumn() == modelCol) {
                            if (sk.getSortOrder() == SortOrder.ASCENDING) {
                                teks += " ^";
                            } else if (sk.getSortOrder() == SortOrder.DESCENDING) {
                                teks += " v";
                            }
                            break;
                        }
                    }
                }
                super.getTableCellRendererComponent(t, teks, false, false, row, column);
                setOpaque(true);
                setBackground(Theme.CARD_BEIGE);
                setForeground(Theme.ESPRESSO_DARK);
                setFont(Theme.font(Font.BOLD, 12));
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_SOFT),
                        new EmptyBorder(0, 8, 0, 10)
                ));
                return this;
            }
        });
        return table;
    }

    private RoundedPanel bungkusTabel(JTable table) {
        RoundedPanel panel = new RoundedPanel(20, Theme.SURFACE_WHITE);
        panel.setLayout(new BorderLayout());
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE_WHITE);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatPanelCatatan() {
        RoundedPanel card = new RoundedPanel(22, Theme.CARD_BEIGE);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);

        JLabel lbl = new JLabel("CATATAN SHIFT RESEPSIONIS");
        lbl.setFont(Theme.trackedFont(Font.BOLD, 14, 0.12f));
        lbl.setForeground(Theme.ESPRESSO_DARK);

        lblJournalStatus.setFont(Theme.font(Font.BOLD, 11));
        lblJournalStatus.setForeground(Theme.MUTED_BROWN);

        head.add(lbl, BorderLayout.WEST);
        head.add(lblJournalStatus, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        txtFullJournal.setFont(Theme.font(Font.PLAIN, 14));
        txtFullJournal.setForeground(Theme.ESPRESSO_DARK);
        txtFullJournal.setCaretColor(Theme.ESPRESSO_DARK);
        txtFullJournal.setBackground(Theme.SURFACE_WHITE);
        txtFullJournal.setLineWrap(true);
        txtFullJournal.setWrapStyleWord(true);
        txtFullJournal.setBorder(new EmptyBorder(12, 14, 12, 14));
        txtFullJournal.setText(service.getCatatanShift());
        txtFullJournal.getAccessibleContext().setAccessibleName("Isi catatan shift resepsionis");
        txtFullJournal.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { tandaiCatatanBelumSimpan(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { tandaiCatatanBelumSimpan(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { tandaiCatatanBelumSimpan(); }
        });

        JScrollPane sp = new JScrollPane(txtFullJournal);
        sp.setBorder(BorderFactory.createLineBorder(Theme.SEARCH_TAUPE, 1, true));
        card.add(sp, BorderLayout.CENTER);

        return card;
    }

    private void tandaiCatatanBelumSimpan() {
        boolean sama = txtFullJournal.getText().equals(service.getCatatanShift());
        lblJournalStatus.setText(sama ? "Tersimpan" : "Perubahan belum disimpan (" + txtFullJournal.getText().length() + " karakter)");
        lblJournalStatus.setForeground(sama ? Theme.GREEN_INK : Theme.MUTED_BROWN);
    }

    private void resetPencarian() {
        syncingSearch = true;
        try {
            topSearchPill.setText("");
            dashSearchPill.setText("");
        } finally {
            syncingSearch = false;
        }
        refreshSemuaData();
    }

    private void tampilkanHalaman(String key) {
        activeCardKey = key;
        service.reloadData();
        refreshSemuaData();
        cardLayout.show(cardPanel, key);

        for (RoundedButton b : navButtons) {
            boolean aktif = key.equals(b.getClientProperty("cardKey"));
            b.setActive(aktif);
            b.setFont(Theme.font(aktif ? Font.BOLD : Font.PLAIN, 12));
            b.setColors(aktif ? Theme.SURFACE_WHITE : Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK);
        }

        bottomButtonBar.removeAll();
        matrixFilterButtons.clear();
        laporanFilterButtons.clear();
        btnKamarTambah = null;
        btnKamarEditHarga = null;
        btnKamarHapus = null;
        btnKamarTandaiSiap = null;
        btnKamarPerbaikan = null;

        switch (key) {
            case "DASHBOARD":
                lblJudulHalaman.setText("DASHBOARD");
                lblKeterangan.setText("Ringkasan operasional Hotel Nusantara hari ini");
                tambahTombolBawah("Check-In Cepat", 136, e -> tampilkanHalaman("MATRIKS"));
                tambahTombolBawah("Tambah Tugas", 128, e -> tambahTugasBaru());
                break;
            case "MATRIKS":
                lblJudulHalaman.setText("STATUS KAMAR");
                lblKeterangan.setText("Hijau: Kosong  |  Merah: Terisi  |  Kuning: Dibersihkan  |  Abu: Perbaikan");
                sinkronkanComboTipeMatriks();
                bottomButtonBar.add(cbFilterTipeMatriks);
                tambahTombolFilterMatriks("Semua", "SEMUA", 82);
                tambahTombolFilterMatriks("Kosong", "KOSONG", 84);
                tambahTombolFilterMatriks("Terisi", "TERISI", 78);
                tambahTombolFilterMatriks("Dibersihkan", "PERLU_DIBERSIHKAN", 108);
                tambahTombolFilterMatriks("Perbaikan", "PERBAIKAN", 96);
                perbaruiTombolFilterMatriks();
                break;
            case "KAMAR":
                lblJudulHalaman.setText("DATA KAMAR");
                lblKeterangan.setText("Kelola nomor, tipe, fasilitas, tarif, dan kesiapan kamar");
                btnKamarTambah = tambahTombolBawah("Tambah Kamar", 124, e -> dialogTambahKamar());
                btnKamarEditHarga = tambahTombolBawah("Edit Harga", 102, e -> dialogEditHargaKamar());
                btnKamarHapus = tambahTombolBawah("Hapus Kamar", 112, e -> hapusKamarTerpilih());
                btnKamarTandaiSiap = tambahTombolBawah("Tandai Siap", 108, e -> tandaiKamarSiapDariTabel());
                btnKamarPerbaikan = tambahTombolBawah("Mode Perbaikan", 132, e -> toggleModePerbaikanTerpilih());
                perbaruiTombolAksiKamar();
                break;
            case "TAMU":
                lblJudulHalaman.setText("DATA TAMU AKTIF");
                lblKeterangan.setText("Daftar tamu yang sedang menginap saat ini");
                tambahTombolBawah("Perpanjang Inap", 138, e -> dialogPerpanjangInapTerpilih());
                tambahTombolBawah("Edit Kontak Tamu", 142, e -> dialogEditTamuTerpilih());
                tambahTombolBawah("Check-Out Terpilih", 142, e -> checkOutDariTabelTamu());
                break;
            case "LAPORAN":
                lblJudulHalaman.setText("LAPORAN & REKAP");
                perbaruiKeteranganLaporan();
                tambahTombolFilterLaporan("Semua", "SEMUA", 74);
                tambahTombolFilterLaporan("Aktif", "AKTIF", 70);
                tambahTombolFilterLaporan("Selesai", "SELESAI", 76);
                perbaruiTombolFilterLaporan();
                sinkronkanComboPeriodeLaporan();
                bottomButtonBar.add(cbPeriodeLaporan);
                tambahTombolBawah("Lihat Struk", 106, e -> lihatStrukTerpilih());
                tambahTombolBawah("Export CSV", 106, e -> exportCsv());
                break;
            case "CATATAN":
                lblJudulHalaman.setText("CATATAN SHIFT");
                lblKeterangan.setText("Log serah terima resepsionis dan permintaan tamu");
                txtFullJournal.setText(service.getCatatanShift());
                tandaiCatatanBelumSimpan();
                tambahTombolBawah("Simpan Catatan", 138, e -> simpanCatatanShift());
                break;
        }
        bottomButtonBar.revalidate();
        bottomButtonBar.repaint();
    }

    private void perbaruiKeteranganLaporan() {
        if (!"LAPORAN".equals(activeCardKey)) return;
        if ("TANGGAL".equals(filterPeriodeLaporan) && filterTanggalLaporan != null) {
            lblKeterangan.setText("Riwayat transaksi tanggal " + filterTanggalLaporan.format(FMT_TANGGAL_LENGKAP));
        } else {
            lblKeterangan.setText("Riwayat transaksi check-in, check-out, dan pendapatan");
        }
    }

    private void perbaruiTombolAksiKamar() {
        boolean isAdmin = pengguna.bolehKelolaMasterKamar();
        aturAksesTombolAdmin(btnKamarTambah, isAdmin);
        aturAksesTombolAdmin(btnKamarEditHarga, isAdmin);
        aturAksesTombolAdmin(btnKamarHapus, isAdmin);
        aturAksesTombolAdmin(btnKamarPerbaikan, isAdmin);

        if (btnKamarTandaiSiap != null) {
            Kamar terpilih = getKamarTerpilihDiTabel();
            if (terpilih == null) {
                btnKamarTandaiSiap.setEnabled(true);
                btnKamarTandaiSiap.setToolTipText("Tandai kamar berstatus Perlu Dibersihkan menjadi Kosong");
            } else if (terpilih.getStatus() == StatusKamar.PERLU_DIBERSIHKAN) {
                btnKamarTandaiSiap.setEnabled(true);
                btnKamarTandaiSiap.setToolTipText("Tandai Kamar " + terpilih.getNomor() + " siap digunakan (Kosong)");
            } else if (terpilih.getStatus() == StatusKamar.PERBAIKAN) {
                btnKamarTandaiSiap.setEnabled(isAdmin);
                btnKamarTandaiSiap.setToolTipText(isAdmin
                        ? "Kembalikan Kamar " + terpilih.getNomor() + " dari Perbaikan ke Kosong"
                        : "Khusus peran Admin");
            } else {
                btnKamarTandaiSiap.setEnabled(false);
                btnKamarTandaiSiap.setToolTipText("Hanya aktif untuk kamar berstatus Perlu Dibersihkan");
            }
        }
    }

    private void aturAksesTombolAdmin(RoundedButton btn, boolean isAdmin) {
        if (btn == null) return;
        btn.setEnabled(isAdmin);
        btn.setToolTipText(isAdmin ? null : "Khusus peran Admin");
    }

    private Kamar getKamarTerpilihDiTabel() {
        if (tblKamar == null) return null;
        int viewRow = tblKamar.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = tblKamar.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= modelKamar.getRowCount()) return null;
        String nomor = (String) modelKamar.getValueAt(modelRow, 0);
        return service.cariKamarByNomor(nomor);
    }

    private Kamar getKamarTamuTerpilihDiTabel() {
        if (tblTamu == null) return null;
        int viewRow = tblTamu.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = tblTamu.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= modelTamu.getRowCount()) return null;
        String nomor = (String) modelTamu.getValueAt(modelRow, 3);
        return service.cariKamarByNomor(nomor);
    }

    private Transaksi getTransaksiTerpilihDiTabel() {
        if (tblLaporan == null) return null;
        int viewRow = tblLaporan.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = tblLaporan.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= modelLaporan.getRowCount()) return null;
        String idTrx = (String) modelLaporan.getValueAt(modelRow, 0);
        return service.cariTransaksiById(idTrx);
    }

    private void simpanCatatanShift() {
        boolean ok = service.setCatatanShift(txtFullJournal.getText());
        perbaruiBannerError();
        if (ok) {
            refreshDashboard();
            tandaiCatatanBelumSimpan();
            JOptionPane.showMessageDialog(this, "Catatan shift berhasil disimpan.");
        } else {
            JOptionPane.showMessageDialog(this, service.getLastError(), "Error Database", JOptionPane.ERROR_MESSAGE);
        }
    }

    private RoundedButton tambahTombolBawah(String teks, int lebar, ActionListener aksi) {
        RoundedButton btn = new RoundedButton(teks, Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 16);
        btn.setFont(Theme.font(Font.BOLD, 11));
        btn.setPreferredSize(new Dimension(lebar, 32));
        btn.addActionListener(aksi);
        bottomButtonBar.add(btn);
        return btn;
    }

    private void tambahTombolFilterMatriks(String teks, String statusFilter, int lebar) {
        RoundedButton btn = tambahTombolBawah(teks, lebar, e -> {
            filterStatusMatriks = statusFilter;
            perbaruiTombolFilterMatriks();
            refreshMatriks();
        });
        btn.putClientProperty("filterKey", statusFilter);
        matrixFilterButtons.add(btn);
    }

    private void perbaruiTombolFilterMatriks() {
        for (RoundedButton b : matrixFilterButtons) {
            boolean aktif = filterStatusMatriks.equals(b.getClientProperty("filterKey"));
            b.setActive(aktif);
            if (aktif) {
                b.setColors(Theme.SURFACE_WHITE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK);
            } else {
                b.setColors(Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT);
            }
        }
    }

    private void tambahTombolFilterLaporan(String teks, String statusFilter, int lebar) {
        RoundedButton btn = tambahTombolBawah(teks, lebar, e -> {
            filterStatusLaporan = statusFilter;
            perbaruiTombolFilterLaporan();
            refreshLaporan();
        });
        btn.putClientProperty("filterKey", statusFilter);
        laporanFilterButtons.add(btn);
    }

    private void perbaruiTombolFilterLaporan() {
        for (RoundedButton b : laporanFilterButtons) {
            boolean aktif = filterStatusLaporan.equals(b.getClientProperty("filterKey"));
            b.setActive(aktif);
            if (aktif) {
                b.setColors(Theme.SURFACE_WHITE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK);
            } else {
                b.setColors(Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT);
            }
        }
    }

    private void refreshSemuaData() {
        perbaruiBadgeDb();
        perbaruiBannerError();
        refreshDashboard();
        refreshMatriks();
        refreshKamarDanTamu();
        refreshLaporan();
    }

    private void refreshKamarDanTamu() {
        String q = topSearchPill.getText().trim().toLowerCase(LOCALE_ID);

        modelKamar.setRowCount(0);
        modelTamu.setRowCount(0);
        for (Kamar k : service.getDaftarKamar()) {
            String namaTamu = k.isTerisi() && k.getTamuAktif() != null ? k.getTamuAktif().getNama() : "-";
            String statusLabel = k.getStatus().getLabel();
            boolean matchKamar = q.isEmpty()
                    || k.getNomor().toLowerCase(LOCALE_ID).contains(q)
                    || k.getTipe().toLowerCase(LOCALE_ID).contains(q)
                    || statusLabel.toLowerCase(LOCALE_ID).contains(q)
                    || namaTamu.toLowerCase(LOCALE_ID).contains(q);
            if (matchKamar) {
                modelKamar.addRow(new Object[]{
                        k.getNomor(),
                        k.getTipe(),
                        k.getFasilitas(),
                        Theme.formatRupiah(k.getHargaPerMalam()),
                        statusLabel,
                        namaTamu
                });
            }

            if (k.isTerisi() && k.getTamuAktif() != null) {
                Tamu t = k.getTamuAktif();
                boolean matchTamu = q.isEmpty()
                        || t.getNama().toLowerCase(LOCALE_ID).contains(q)
                        || t.getNoHp().toLowerCase(LOCALE_ID).contains(q)
                        || t.getNoIdentitas().toLowerCase(LOCALE_ID).contains(q)
                        || k.getNomor().toLowerCase(LOCALE_ID).contains(q);
                if (matchTamu) {
                    long tagihan = service.getTagihanAktifKamar(k);
                    modelTamu.addRow(new Object[]{
                            t.getNama(),
                            t.getNoHp(),
                            t.getNoIdentitas(),
                            k.getNomor(),
                            k.getLamaInap() + " malam",
                            Theme.formatRupiah(tagihan)
                    });
                }
            }
        }

        if (modelKamar.getRowCount() == 0) {
            if (service.getDaftarKamar().isEmpty()) {
                lblKamarEmpty.setText("Belum ada kamar terdaftar. Tambahkan kamar terlebih dahulu.");
                btnKamarEmptyAction.setText("Tambah Kamar");
                btnKamarEmptyAction.setEnabled(pengguna.bolehKelolaMasterKamar());
                btnKamarEmptyAction.setToolTipText(pengguna.bolehKelolaMasterKamar() ? null : "Khusus peran Admin");
            } else {
                lblKamarEmpty.setText("Tidak ada kamar yang cocok dengan pencarian \"" + topSearchPill.getText().trim() + "\".");
                btnKamarEmptyAction.setText("Reset Pencarian");
                btnKamarEmptyAction.setEnabled(true);
                btnKamarEmptyAction.setToolTipText(null);
            }
            kamarStateLayout.show(kamarStatePanel, "EMPTY");
        } else {
            kamarStateLayout.show(kamarStatePanel, "TABLE");
        }

        if (modelTamu.getRowCount() == 0) {
            if (service.hitungKamarTerisi() == 0) {
                lblTamuEmpty.setText("Belum ada tamu yang sedang menginap. Mulai Check-In dari Status Kamar.");
                btnTamuEmptyAction.setText("Buka Status Kamar");
            } else {
                lblTamuEmpty.setText("Tidak ada tamu aktif yang cocok dengan pencarian \"" + topSearchPill.getText().trim() + "\".");
                btnTamuEmptyAction.setText("Reset Pencarian");
            }
            tamuStateLayout.show(tamuStatePanel, "EMPTY");
        } else {
            tamuStateLayout.show(tamuStatePanel, "TABLE");
        }

        perbaruiTombolAksiKamar();
    }

    private List<Transaksi> getTransaksiTerfilter() {
        String q = topSearchPill.getText().trim().toLowerCase(LOCALE_ID);
        LocalDate hariIni = LocalDate.now();
        YearMonth bulanIni = YearMonth.from(hariIni);
        List<Transaksi> result = new ArrayList<>();
        for (Transaksi trx : service.getDaftarTransaksi()) {
            if ("AKTIF".equals(filterStatusLaporan) && !trx.isAktif()) continue;
            if ("SELESAI".equals(filterStatusLaporan) && trx.isAktif()) continue;

            LocalDate tglIn = trx.getWaktuCheckIn() != null ? trx.getWaktuCheckIn().toLocalDate() : null;
            LocalDate tglOut = trx.getWaktuCheckOut() != null ? trx.getWaktuCheckOut().toLocalDate() : null;

            if ("HARI_INI".equals(filterPeriodeLaporan)) {
                boolean cocok = hariIni.equals(tglIn) || hariIni.equals(tglOut);
                if (!cocok) continue;
            } else if ("BULAN_INI".equals(filterPeriodeLaporan)) {
                boolean cocok = (tglIn != null && bulanIni.equals(YearMonth.from(tglIn)))
                        || (tglOut != null && bulanIni.equals(YearMonth.from(tglOut)));
                if (!cocok) continue;
            } else if ("TANGGAL".equals(filterPeriodeLaporan) && filterTanggalLaporan != null) {
                boolean cocok = filterTanggalLaporan.equals(tglIn) || filterTanggalLaporan.equals(tglOut);
                if (!cocok) continue;
            }

            boolean matchTrx = q.isEmpty()
                    || trx.getIdTransaksi().toLowerCase(LOCALE_ID).contains(q)
                    || trx.getNomorKamar().toLowerCase(LOCALE_ID).contains(q)
                    || trx.getTipeKamar().toLowerCase(LOCALE_ID).contains(q)
                    || trx.getNamaTamu().toLowerCase(LOCALE_ID).contains(q)
                    || trx.getStatus().toLowerCase(LOCALE_ID).contains(q);
            if (matchTrx) {
                result.add(trx);
            }
        }
        return result;
    }

    private void refreshLaporan() {
        List<Transaksi> filtered = getTransaksiTerfilter();
        modelLaporan.setRowCount(0);
        long subtotalFiltered = 0;
        for (Transaksi trx : filtered) {
            subtotalFiltered += trx.getTotalBayar();
            modelLaporan.addRow(new Object[]{
                    trx.getIdTransaksi(),
                    trx.getNomorKamar(),
                    trx.getTipeKamar(),
                    trx.getNamaTamu(),
                    trx.getWaktuCheckInFormatted(),
                    trx.getWaktuCheckOutFormatted(),
                    trx.getLamaInap(),
                    Theme.formatRupiah(trx.getTotalBayar()),
                    trx.getStatus()
            });
        }

        if (filtered.isEmpty()) {
            if (service.getDaftarTransaksi().isEmpty()) {
                lblLaporanEmpty.setText("Belum ada riwayat transaksi. Proses Check-In dari Status Kamar.");
                btnLaporanEmptyAction.setText("Buka Status Kamar");
            } else if ("TANGGAL".equals(filterPeriodeLaporan) && filterTanggalLaporan != null) {
                lblLaporanEmpty.setText("Tidak ada transaksi pada tanggal " + filterTanggalLaporan.format(FMT_TANGGAL_LENGKAP) + ".");
                btnLaporanEmptyAction.setText("Reset Filter");
            } else {
                lblLaporanEmpty.setText("Tidak ada transaksi yang sesuai filter atau kata kunci pencarian.");
                btnLaporanEmptyAction.setText("Reset Filter");
            }
            laporanStateLayout.show(laporanStatePanel, "EMPTY");
        } else {
            laporanStateLayout.show(laporanStatePanel, "TABLE");
        }

        long totalSemua = service.getTotalPendapatan();
        if (filtered.size() == service.getDaftarTransaksi().size()) {
            lblTotalPendapatan.setText("Total Pendapatan: " + Theme.formatRupiah(totalSemua) + " (" + filtered.size() + " transaksi)");
        } else {
            lblTotalPendapatan.setText(
                    "Subtotal Tampil: " + Theme.formatRupiah(subtotalFiltered)
                            + " (" + filtered.size() + " transaksi)  |  Total Keseluruhan: " + Theme.formatRupiah(totalSemua)
            );
        }
    }

    private void refreshDashboard() {
        int total = service.getDaftarKamar().size();
        int terisi = service.hitungKamarTerisi();
        int kosong = service.hitungKamarKosong();
        int dibersihkan = service.hitungKamarByStatus(StatusKamar.PERLU_DIBERSIHKAN);
        int perbaikan = service.hitungKamarByStatus(StatusKamar.PERBAIKAN);
        int persen = total == 0 ? 0 : (terisi * 100 / total);

        lblKpiTotal.setText(String.valueOf(total));
        lblKpiKosong.setText(String.valueOf(kosong));
        lblKpiTerisi.setText(String.valueOf(terisi));

        StringBuilder infoOkupansi = new StringBuilder();
        infoOkupansi.append("Okupansi: ").append(persen).append("% (").append(terisi).append("/").append(total).append(")");
        if (dibersihkan > 0) {
            infoOkupansi.append(" | ").append(dibersihkan).append(" dibersihkan");
        }
        if (perbaikan > 0) {
            infoOkupansi.append(" | ").append(perbaikan).append(" perbaikan");
        }
        lblKpiPersen.setText(infoOkupansi.toString());
        pbOkupansi.setValue(persen);

        lblDashPendapatan.setText(Theme.formatRupiah(service.getTotalPendapatan()));
        lblDashRingkasTrx.setText(terisi + " tamu menginap  |  " + service.getDaftarTransaksi().size() + " transaksi");

        Set<LocalDate> tanggalAktif = new HashSet<>();
        for (Transaksi trx : service.getDaftarTransaksi()) {
            if (trx.getWaktuCheckIn() != null) {
                tanggalAktif.add(trx.getWaktuCheckIn().toLocalDate());
            }
            if (trx.getWaktuCheckOut() != null) {
                tanggalAktif.add(trx.getWaktuCheckOut().toLocalDate());
            }
        }
        calendarWidget.setActiveDates(tanggalAktif);

        String catatan = service.getCatatanShift();
        txtDashJournal.setText(catatan == null || catatan.isBlank()
                ? "Belum ada catatan shift. Klik Buka Catatan untuk menulis log shift."
                : catatan);
        txtDashJournal.setCaretPosition(0);

        taskListPanel.removeAll();
        List<TugasHarian> daftarTugas = service.getDaftarTugas();
        if (daftarTugas.isEmpty()) {
            JLabel lblEmptyTask = new JLabel(
                    "<html><center>Belum ada tugas harian.<br>Klik + Tambah Tugas di bawah.</center></html>",
                    SwingConstants.CENTER
            );
            lblEmptyTask.setFont(Theme.font(Font.PLAIN, 12));
            lblEmptyTask.setForeground(Theme.TEXT_CREAM);
            lblEmptyTask.setBorder(new EmptyBorder(18, 6, 6, 6));
            GridBagConstraints ec = new GridBagConstraints();
            ec.gridx = 0;
            ec.gridy = 0;
            ec.weightx = 1.0;
            ec.weighty = 1.0;
            ec.anchor = GridBagConstraints.NORTH;
            ec.fill = GridBagConstraints.HORIZONTAL;
            taskListPanel.add(lblEmptyTask, ec);
        } else {
            for (int idx = 0; idx < daftarTugas.size(); idx++) {
                TugasHarian tugas = daftarTugas.get(idx);
                JPanel row = new JPanel(new BorderLayout(6, 0));
                row.setOpaque(false);

                JCheckBox cb = new JCheckBox();
                cb.putClientProperty("tugasRef", tugas);
                cb.setSelected(tugas.isSelesai());
                cb.setOpaque(false);
                cb.setForeground(Theme.TEXT_LIGHT);
                cb.setFocusPainted(true);
                cb.setVerticalAlignment(SwingConstants.TOP);
                cb.setVerticalTextPosition(SwingConstants.TOP);
                cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                perbaruiTeksTugas(cb, tugas);
                cb.addActionListener(e -> {
                    boolean targetState = cb.isSelected();
                    boolean ok = service.toggleTugas(tugas, targetState);
                    perbaruiBannerError();
                    if (!ok) {
                        cb.setSelected(!targetState);
                        perbaruiTeksTugas(cb, tugas);
                        JOptionPane.showMessageDialog(
                                this,
                                service.getLastError().isBlank() ? "Gagal memperbarui status tugas ke MySQL." : service.getLastError(),
                                "Error Tugas Harian",
                                JOptionPane.ERROR_MESSAGE
                        );
                        return;
                    }
                    perbaruiTeksTugas(cb, tugas);
                });

                RoundedButton btnHapus = new RoundedButton("x", Theme.MOCHA_HOVER, Theme.RED_OCCUPIED, Theme.TEXT_LIGHT, 10);
                btnHapus.setFont(Theme.font(Font.BOLD, 10));
                btnHapus.setPreferredSize(new Dimension(24, 24));
                btnHapus.setMargin(new Insets(0, 0, 0, 0));
                btnHapus.getAccessibleContext().setAccessibleName("Hapus tugas " + tugas.getJudul());
                btnHapus.setToolTipText("Hapus tugas");
                btnHapus.addActionListener(e -> hapusTugas(tugas));

                JPanel delWrap = new JPanel(new BorderLayout());
                delWrap.setOpaque(false);
                delWrap.add(btnHapus, BorderLayout.NORTH);

                row.add(cb, BorderLayout.CENTER);
                row.add(delWrap, BorderLayout.EAST);

                GridBagConstraints rc = new GridBagConstraints();
                rc.gridx = 0;
                rc.gridy = idx;
                rc.weightx = 1.0;
                rc.weighty = 0.0;
                rc.fill = GridBagConstraints.HORIZONTAL;
                rc.insets = new Insets(0, 0, 10, 0);
                taskListPanel.add(row, rc);
            }

            JPanel filler = new JPanel();
            filler.setOpaque(false);
            GridBagConstraints fc = new GridBagConstraints();
            fc.gridx = 0;
            fc.gridy = daftarTugas.size();
            fc.weightx = 1.0;
            fc.weighty = 1.0;
            fc.fill = GridBagConstraints.BOTH;
            taskListPanel.add(filler, fc);
        }
        taskListPanel.revalidate();
        taskListPanel.repaint();
    }

    private int hitungLebarTeksTugas() {
        int vp = (spTask != null && spTask.getViewport() != null) ? spTask.getViewport().getWidth() : 0;
        return vp > 80 ? Math.max(105, vp - 64) : 128;
    }

    private void perbaruiLebarSemuaTugas() {
        for (Component comp : taskListPanel.getComponents()) {
            if (comp instanceof Container) {
                perbaruiLebarTugasDalam((Container) comp);
            }
        }
        taskListPanel.revalidate();
        taskListPanel.repaint();
    }

    private void perbaruiLebarTugasDalam(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JCheckBox) {
                JCheckBox cb = (JCheckBox) child;
                Object ref = cb.getClientProperty("tugasRef");
                if (ref instanceof TugasHarian) {
                    perbaruiTeksTugas(cb, (TugasHarian) ref);
                }
            } else if (child instanceof Container) {
                perbaruiLebarTugasDalam((Container) child);
            }
        }
    }

    private void perbaruiTeksTugas(JCheckBox cb, TugasHarian tugas) {
        int w = hitungLebarTeksTugas();
        lastTaskWrapWidth = w;
        String safeJudul = Theme.escapeHtml(tugas.getJudul());
        if (tugas.isSelesai()) {
            cb.setForeground(Theme.TEXT_CREAM);
            cb.setFont(Theme.font(Font.ITALIC, 12));
            cb.setText("<html><body style='width:" + w + "px'><s>" + safeJudul + "</s></body></html>");
        } else {
            cb.setForeground(Theme.TEXT_LIGHT);
            cb.setFont(Theme.font(Font.PLAIN, 12));
            cb.setText("<html><body style='width:" + w + "px'>" + safeJudul + "</body></html>");
        }
    }

    private void hapusTugas(TugasHarian tugas) {
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Hapus tugas \"" + tugas.getJudul() + "\"?",
                "Konfirmasi Hapus Tugas",
                JOptionPane.YES_NO_OPTION
        );
        if (ok != JOptionPane.YES_OPTION) return;
        boolean berhasil = service.hapusTugas(tugas);
        perbaruiBannerError();
        if (!berhasil) {
            JOptionPane.showMessageDialog(this, service.getLastError(), "Error Database", JOptionPane.ERROR_MESSAGE);
        } else {
            refreshDashboard();
        }
    }

    private void refreshMatriks() {
        String q = topSearchPill.getText().trim().toLowerCase(LOCALE_ID);
        matrixGrid.removeAll();
        matrixContainer.removeAll();

        int shown = 0;
        for (Kamar k : service.getDaftarKamar()) {
            StatusKamar status = k.getStatus();
            if ("KOSONG".equals(filterStatusMatriks) && status != StatusKamar.KOSONG) continue;
            if ("TERISI".equals(filterStatusMatriks) && status != StatusKamar.TERISI) continue;
            if ("PERLU_DIBERSIHKAN".equals(filterStatusMatriks) && status != StatusKamar.PERLU_DIBERSIHKAN) continue;
            if ("PERBAIKAN".equals(filterStatusMatriks) && status != StatusKamar.PERBAIKAN) continue;

            if (!"SEMUA".equals(filterTipeMatriks) && !filterTipeMatriks.equalsIgnoreCase(k.getTipe())) {
                continue;
            }

            String tamu = k.isTerisi() && k.getTamuAktif() != null ? k.getTamuAktif().getNama() : "";
            String statusLabel = status.getLabel();
            if (!q.isEmpty()
                    && !k.getNomor().toLowerCase(LOCALE_ID).contains(q)
                    && !k.getTipe().toLowerCase(LOCALE_ID).contains(q)
                    && !statusLabel.toLowerCase(LOCALE_ID).contains(q)
                    && !tamu.toLowerCase(LOCALE_ID).contains(q)) {
                continue;
            }

            String safeNo = Theme.escapeHtml(k.getNomor());
            String safeTipe = Theme.escapeHtml(k.getTipe());
            String safeStatus;
            Color bg;
            Color hover;
            String tooltip;

            switch (status) {
                case TERISI:
                    safeStatus = "TERISI (" + Theme.escapeHtml(tamu) + ")";
                    bg = Theme.RED_OCCUPIED;
                    hover = Theme.RED_HOVER;
                    tooltip = k.getFasilitas() + " | Terisi oleh " + tamu + " (klik untuk Check-Out / Perpanjang / Struk)";
                    break;
                case PERLU_DIBERSIHKAN:
                    safeStatus = "DIBERSIHKAN | Klik siap";
                    bg = Theme.AMBER_CLEAN;
                    hover = Theme.AMBER_HOVER;
                    tooltip = "Status: Perlu Dibersihkan. Klik untuk menandai kamar siap digunakan (Kosong).";
                    break;
                case PERBAIKAN:
                    safeStatus = pengguna.bolehKelolaMasterKamar() ? "PERBAIKAN | Klik selesai" : "PERBAIKAN | Admin";
                    bg = Theme.SLATE_MAINT;
                    hover = Theme.SLATE_HOVER;
                    tooltip = pengguna.bolehKelolaMasterKamar()
                            ? "Status: Perbaikan. Klik untuk mengembalikan ke Kosong."
                            : "Status: Perbaikan. Hubungi Admin untuk membuka kamar ini.";
                    break;
                default:
                    safeStatus = "KOSONG | " + Theme.escapeHtml(Theme.formatRupiah(k.getHargaPerMalam()));
                    bg = Theme.GREEN_EMPTY;
                    hover = Theme.GREEN_HOVER;
                    tooltip = k.getFasilitas() + " | " + Theme.formatRupiah(k.getHargaPerMalam()) + "/malam (klik untuk Check-In)";
                    break;
            }

            String html = "<html><center><span style='font-size:15px'><b>Kamar " + safeNo + "</b></span><br>"
                    + "<span style='font-size:11px'>" + safeTipe + "</span><br>"
                    + "<span style='font-size:10px'>" + safeStatus + "</span></center></html>";

            RoundedButton btn = new RoundedButton(html, bg, hover, Theme.TEXT_LIGHT, 20);
            btn.setPreferredSize(new Dimension(180, 112));
            btn.getAccessibleContext().setAccessibleName(
                    "Kamar " + k.getNomor() + " " + k.getTipe() + " " + statusLabel.toLowerCase(LOCALE_ID)
            );
            btn.setToolTipText(tooltip);
            btn.addActionListener(e -> klikKamar(k));
            matrixGrid.add(btn);
            shown++;
        }

        if (shown == 0) {
            String msg;
            if (service.getDaftarKamar().isEmpty()) {
                msg = "Belum ada data kamar. Tambahkan kamar dari menu Data Kamar.";
            } else if (q.isEmpty()) {
                msg = "Belum ada kamar yang cocok dengan filter aktif.";
            } else {
                msg = "Tidak ada kamar yang cocok dengan pencarian \"" + topSearchPill.getText().trim() + "\".";
            }
            JLabel lblEmpty = new JLabel(msg, SwingConstants.CENTER);
            RoundedButton btnReset = new RoundedButton(
                    service.getDaftarKamar().isEmpty() ? "Buka Data Kamar" : "Reset Filter",
                    Theme.SIDEBAR_BROWN,
                    Theme.MOCHA_HOVER,
                    Theme.TEXT_LIGHT,
                    16
            );
            btnReset.addActionListener(e -> {
                if (service.getDaftarKamar().isEmpty()) {
                    tampilkanHalaman("KAMAR");
                } else {
                    filterStatusMatriks = "SEMUA";
                    filterTipeMatriks = "SEMUA";
                    sinkronkanComboTipeMatriks();
                    perbaruiTombolFilterMatriks();
                    resetPencarian();
                }
            });
            matrixContainer.add(buatEmptyStatePanel(lblEmpty, btnReset), BorderLayout.CENTER);
        } else {
            JPanel topAligned = new JPanel(new BorderLayout());
            topAligned.setOpaque(false);
            topAligned.add(matrixGrid, BorderLayout.NORTH);

            JScrollPane scroll = new JScrollPane(topAligned);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            matrixContainer.add(scroll, BorderLayout.CENTER);
        }

        matrixContainer.revalidate();
        matrixContainer.repaint();
    }

    private void klikKamar(Kamar k) {
        switch (k.getStatus()) {
            case KOSONG:
                tampilkanDialogCheckIn(k);
                break;
            case TERISI:
                tampilkanDialogKamarTerisi(k);
                break;
            case PERLU_DIBERSIHKAN:
                konfirmasiTandaiKamarSiap(k);
                break;
            case PERBAIKAN:
                tanganiKlikKamarPerbaikan(k);
                break;
        }
    }

    private void konfirmasiTandaiKamarSiap(Kamar k) {
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Tandai Kamar " + k.getNomor() + " sudah bersih dan siap digunakan (Kosong)?",
                "Konfirmasi Housekeeping",
                JOptionPane.YES_NO_OPTION
        );
        if (ok != JOptionPane.YES_OPTION) return;

        boolean berhasil = service.tandaiKamarSiap(pengguna, k);
        perbaruiBannerError();
        refreshSemuaData();
        if (!berhasil) {
            JOptionPane.showMessageDialog(this, service.getLastError(), "Gagal Memperbarui Status", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Kamar " + k.getNomor() + " kini berstatus Kosong dan siap digunakan.",
                    "Kamar Siap",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void tanganiKlikKamarPerbaikan(Kamar k) {
        if (!pengguna.bolehKelolaMasterKamar()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Kamar " + k.getNomor() + " sedang dalam status Perbaikan.\nHubungi Admin untuk mengembalikan status kamar.",
                    "Kamar Dalam Perbaikan",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Kamar " + k.getNomor() + " sedang dalam status Perbaikan.\nKembalikan kamar ini ke status Kosong (siap digunakan)?",
                "Selesaikan Perbaikan",
                JOptionPane.YES_NO_OPTION
        );
        if (ok != JOptionPane.YES_OPTION) return;

        boolean berhasil = service.setModePerbaikan(pengguna, k, false);
        perbaruiBannerError();
        refreshSemuaData();
        if (!berhasil) {
            JOptionPane.showMessageDialog(this, service.getLastError(), "Gagal Memperbarui Status", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Perbaikan selesai. Kamar " + k.getNomor() + " kembali berstatus Kosong.",
                    "Mode Perbaikan",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void tampilkanDialogCheckIn(Kamar k) {
        JTextField txtNama = new JTextField(18);
        JTextField txtHp = new JTextField(18);
        JTextField txtId = new JTextField(18);
        JSpinner spMalam = new JSpinner(new SpinnerNumberModel(1, 1, 365, 1));
        JLabel lblEstimasi = new JLabel();

        Theme.applyFocusBorder(txtNama, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));
        Theme.applyFocusBorder(txtHp, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));
        Theme.applyFocusBorder(txtId, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));

        Runnable updateEstimasi = () -> {
            int malam = (Integer) spMalam.getValue();
            long estimasi = k.hitungTotalBiaya(malam);
            lblEstimasi.setText(Theme.formatRupiah(estimasi) + " (" + k.getKeteranganTarif(malam) + ")");
        };
        updateEstimasi.run();
        spMalam.addChangeListener(e -> updateEstimasi.run());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel lNama = new JLabel("Nama Tamu:"); lNama.setLabelFor(txtNama);
        JLabel lHp = new JLabel("No. HP (angka):"); lHp.setLabelFor(txtHp);
        JLabel lId = new JLabel("No. KTP / ID:"); lId.setLabelFor(txtId);
        JLabel lMalam = new JLabel("Lama Inap (malam):"); lMalam.setLabelFor(spMalam);

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Kamar:"), c);
        c.gridx = 1; form.add(new JLabel(k.getNomor() + " (" + k.getTipe() + " | " + Theme.formatRupiah(k.getHargaPerMalam()) + "/malam)"), c);
        c.gridx = 0; c.gridy = 1; form.add(lNama, c);
        c.gridx = 1; form.add(txtNama, c);
        c.gridx = 0; c.gridy = 2; form.add(lHp, c);
        c.gridx = 1; form.add(txtHp, c);
        c.gridx = 0; c.gridy = 3; form.add(lId, c);
        c.gridx = 1; form.add(txtId, c);
        c.gridx = 0; c.gridy = 4; form.add(lMalam, c);
        c.gridx = 1; form.add(spMalam, c);
        c.gridx = 0; c.gridy = 5; form.add(new JLabel("Estimasi Total:"), c);
        c.gridx = 1;
        lblEstimasi.setFont(Theme.font(Font.BOLD, 12));
        lblEstimasi.setForeground(Theme.ESPRESSO_DARK);
        form.add(lblEstimasi, c);

        JPanel dialogContent = new JPanel(new BorderLayout(0, 10));
        JPanel photoWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        photoWrap.setOpaque(false);
        photoWrap.add(RoundedImageLabel.forRoomType(k.getTipe(), 320, 144, 14));
        dialogContent.add(photoWrap, BorderLayout.NORTH);
        dialogContent.add(form, BorderLayout.CENTER);

        while (true) {
            int ok = JOptionPane.showConfirmDialog(this, dialogContent, "Check-In Kamar " + k.getNomor(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) {
                return;
            }
            String nama = txtNama.getText().trim();
            String noHp = txtHp.getText().trim();
            String noId = txtId.getText().trim();
            String err = HotelService.validasiTamu(nama, noHp, noId);
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Validasi Check-In", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            int malam = (Integer) spMalam.getValue();
            try {
                Transaksi trx = service.prosesCheckIn(k, new Tamu(nama, noHp, noId), malam);
                perbaruiBannerError();
                refreshSemuaData();
                tawarkanStrukSetelahAksi(
                        "Check-In Berhasil",
                        "Check-In berhasil (" + trx.getIdTransaksi() + ").\nTotal Tagihan: " + Theme.formatRupiah(trx.getTotalBayar()),
                        trx,
                        service.cariKamarByNomor(k.getNomor())
                );
                return;
            } catch (RuntimeException ex) {
                perbaruiBannerError();
                refreshSemuaData();
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Check-In", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
    }

    private void tampilkanDialogKamarTerisi(Kamar k) {
        Tamu t = k.getTamuAktif();
        if (t == null) return;
        Transaksi aktif = service.getTransaksiAktifByKamar(k.getNomor());
        long total = service.getTagihanAktifKamar(k);
        String idTrx = aktif != null ? aktif.getIdTransaksi() : "-";

        JPanel detailGrid = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 8);
        c.anchor = GridBagConstraints.WEST;

        String[][] barisDetail = {
                {"ID Transaksi:", idTrx},
                {"Kamar:", k.getNomor() + " (" + k.getTipe() + ")"},
                {"Tamu:", t.getNama() + " (" + t.getNoHp() + ")"},
                {"No. ID:", t.getNoIdentitas()},
                {"Lama Inap:", k.getLamaInap() + " malam"},
                {"Total Tagihan:", Theme.formatRupiah(total)}
        };
        for (int i = 0; i < barisDetail.length; i++) {
            JLabel lblKey = new JLabel(barisDetail[i][0]);
            lblKey.setFont(Theme.font(Font.BOLD, 12));
            lblKey.setForeground(Theme.MUTED_BROWN);

            JLabel lblVal = new JLabel(barisDetail[i][1]);
            boolean isTotal = (i == barisDetail.length - 1);
            lblVal.setFont(Theme.font(isTotal ? Font.BOLD : Font.PLAIN, isTotal ? 13 : 12));
            lblVal.setForeground(Theme.ESPRESSO_DARK);

            c.gridx = 0; c.gridy = i; c.weightx = 0;
            detailGrid.add(lblKey, c);
            c.gridx = 1; c.weightx = 1;
            detailGrid.add(lblVal, c);
        }

        JLabel lblPrompt = new JLabel("Pilih tindakan untuk kamar ini:");
        lblPrompt.setFont(Theme.font(Font.PLAIN, 12));
        lblPrompt.setForeground(Theme.MUTED_BROWN);
        lblPrompt.setBorder(new EmptyBorder(6, 4, 0, 4));

        JPanel photoWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        photoWrap.setOpaque(false);
        photoWrap.add(RoundedImageLabel.forRoomType(k.getTipe(), 320, 144, 14));

        JPanel dialogContent = new JPanel(new BorderLayout(0, 10));
        dialogContent.add(photoWrap, BorderLayout.NORTH);
        dialogContent.add(detailGrid, BorderLayout.CENTER);
        dialogContent.add(lblPrompt, BorderLayout.SOUTH);

        Object[] opsi = {"Check-Out", "Perpanjang Inap", "Lihat Struk", "Batal"};
        int pilih = JOptionPane.showOptionDialog(
                this,
                dialogContent,
                "Detail Kamar Terisi " + k.getNomor(),
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                opsi,
                opsi[0]
        );

        if (pilih == 0) {
            prosesCheckOutDenganStruk(k, aktif);
        } else if (pilih == 1) {
            tampilkanDialogPerpanjangInap(k);
        } else if (pilih == 2) {
            if (aktif != null) {
                bukaDialogStruk(aktif, k);
            } else {
                JOptionPane.showMessageDialog(this, "Data transaksi aktif tidak ditemukan.", "Struk", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void prosesCheckOutDenganStruk(Kamar k, Transaksi aktifSebelum) {
        String idTrx = aktifSebelum != null ? aktifSebelum.getIdTransaksi() : null;
        try {
            service.prosesCheckOut(k);
            perbaruiBannerError();
            refreshSemuaData();
            Transaksi selesai = idTrx != null ? service.cariTransaksiById(idTrx) : aktifSebelum;
            tawarkanStrukSetelahAksi(
                    "Check-Out Selesai",
                    "Check-Out Kamar " + k.getNomor() + " selesai.\nStatus kamar kini Perlu Dibersihkan.",
                    selesai,
                    service.cariKamarByNomor(k.getNomor())
            );
        } catch (RuntimeException ex) {
            perbaruiBannerError();
            refreshSemuaData();
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Check-Out", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tampilkanDialogPerpanjangInap(Kamar k) {
        if (k == null || !k.isTerisi() || k.getTamuAktif() == null) {
            JOptionPane.showMessageDialog(this, "Kamar tidak sedang terisi.", "Perpanjang Inap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Transaksi aktif = service.getTransaksiAktifByKamar(k.getNomor());
        int lamaSaatIni = aktif != null ? aktif.getLamaInap() : k.getLamaInap();
        long totalSaatIni = service.getTagihanAktifKamar(k);
        if (lamaSaatIni >= 365) {
            JOptionPane.showMessageDialog(this, "Lama inap sudah mencapai batas maksimal 365 malam.", "Perpanjang Inap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int maxTambahan = Math.min(90, 365 - lamaSaatIni);
        JSpinner spTambahan = new JSpinner(new SpinnerNumberModel(1, 1, maxTambahan, 1));
        JLabel lblLamaBaru = new JLabel();
        JLabel lblTotalBaru = new JLabel();
        JLabel lblSelisih = new JLabel();
        JLabel lblKetTarif = new JLabel();

        lblTotalBaru.setFont(Theme.font(Font.BOLD, 12));
        lblTotalBaru.setForeground(Theme.ESPRESSO_DARK);
        lblSelisih.setFont(Theme.font(Font.BOLD, 12));
        lblSelisih.setForeground(Theme.GREEN_INK);

        Runnable updatePreview = () -> {
            int tambahan = (Integer) spTambahan.getValue();
            int lamaBaru = lamaSaatIni + tambahan;
            long totalBaru = k.hitungTotalBiaya(lamaBaru);
            long selisih = Math.max(0L, totalBaru - totalSaatIni);
            lblLamaBaru.setText(lamaBaru + " malam");
            lblTotalBaru.setText(Theme.formatRupiah(totalBaru));
            lblSelisih.setText("+" + Theme.formatRupiah(selisih));
            lblKetTarif.setText(k.getKeteranganTarif(lamaBaru));
        };
        updatePreview.run();
        spTambahan.addChangeListener(e -> updatePreview.run());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Tamu:"), c);
        c.gridx = 1; form.add(new JLabel(k.getTamuAktif().getNama()), c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Kamar:"), c);
        c.gridx = 1; form.add(new JLabel(k.getNomor() + " (" + k.getTipe() + ")"), c);
        c.gridx = 0; c.gridy = 2; form.add(new JLabel("Lama Inap Saat Ini:"), c);
        c.gridx = 1; form.add(new JLabel(lamaSaatIni + " malam (" + Theme.formatRupiah(totalSaatIni) + ")"), c);
        c.gridx = 0; c.gridy = 3;
        JLabel lTambahan = new JLabel("Tambahan Malam:");
        lTambahan.setLabelFor(spTambahan);
        form.add(lTambahan, c);
        c.gridx = 1; form.add(spTambahan, c);
        c.gridx = 0; c.gridy = 4; form.add(new JLabel("Lama Inap Baru:"), c);
        c.gridx = 1; form.add(lblLamaBaru, c);
        c.gridx = 0; c.gridy = 5; form.add(new JLabel("Total Tagihan Baru:"), c);
        c.gridx = 1; form.add(lblTotalBaru, c);
        c.gridx = 0; c.gridy = 6; form.add(new JLabel("Penambahan Biaya:"), c);
        c.gridx = 1; form.add(lblSelisih, c);
        c.gridx = 0; c.gridy = 7; form.add(new JLabel("Keterangan Tarif:"), c);
        c.gridx = 1; form.add(lblKetTarif, c);

        int ok = JOptionPane.showConfirmDialog(
                this,
                form,
                "Perpanjang Inap - Kamar " + k.getNomor(),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (ok != JOptionPane.OK_OPTION) return;

        int tambahan = (Integer) spTambahan.getValue();
        try {
            Transaksi updated = service.perpanjangInap(k, tambahan);
            perbaruiBannerError();
            refreshSemuaData();
            tawarkanStrukSetelahAksi(
                    "Perpanjang Inap Berhasil",
                    "Inap Kamar " + k.getNomor() + " diperpanjang menjadi " + updated.getLamaInap()
                            + " malam.\nTotal Tagihan Baru: " + Theme.formatRupiah(updated.getTotalBayar()),
                    updated,
                    service.cariKamarByNomor(k.getNomor())
            );
        } catch (RuntimeException ex) {
            perbaruiBannerError();
            refreshSemuaData();
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Perpanjang Inap", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tawarkanStrukSetelahAksi(String judul, String pesan, Transaksi trx, Kamar kamarOpsional) {
        if (trx == null) {
            JOptionPane.showMessageDialog(this, pesan, judul, JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object[] opsi = {"Lihat Struk", "Tutup"};
        int pilih = JOptionPane.showOptionDialog(
                this,
                pesan,
                judul,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                opsi,
                opsi[0]
        );
        if (pilih == 0) {
            bukaDialogStruk(trx, kamarOpsional);
        }
    }

    private void bukaDialogStruk(Transaksi trx, Kamar kamarOpsional) {
        if (trx == null) return;
        Kamar k = kamarOpsional != null ? kamarOpsional : service.cariKamarByNomor(trx.getNomorKamar());
        String ketTarif = k != null ? k.getKeteranganTarif(trx.getLamaInap()) : "Tarif standar";
        long hargaPerMalam = trx.getHargaPerMalamSnapshot() > 0
                ? trx.getHargaPerMalamSnapshot()
                : (k != null ? k.getHargaPerMalam() : 0L);
        StrukDialog dialog = new StrukDialog(this, trx, pengguna.getNamaLengkap(), ketTarif, hargaPerMalam);
        dialog.setVisible(true);
    }

    private void lihatStrukTerpilih() {
        Transaksi trx = getTransaksiTerpilihDiTabel();
        if (trx == null) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi pada tabel laporan terlebih dahulu.", "Lihat Struk", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        bukaDialogStruk(trx, null);
    }

    private void dialogTambahKamar() {
        if (!pengguna.bolehKelolaMasterKamar()) {
            JOptionPane.showMessageDialog(this, "Fitur Tambah Kamar khusus peran Admin.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField txtNo = new JTextField(14);
        JComboBox<String> cbTipe = new JComboBox<>(new String[]{"Standard", "Deluxe", "Suite"});
        JTextField txtHarga = new JTextField("450000", 14);
        Theme.applyFocusBorder(txtNo, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));
        Theme.applyFocusBorder(txtHarga, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("No. Kamar (maks 10):")); form.add(txtNo);
        form.add(new JLabel("Tipe Kamar:")); form.add(cbTipe);
        form.add(new JLabel("Harga / Malam (Rp):")); form.add(txtHarga);

        while (true) {
            int ok = JOptionPane.showConfirmDialog(this, form, "Tambah Kamar Baru", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            String errNo = HotelService.validasiNomorKamar(txtNo.getText());
            if (errNo != null) {
                JOptionPane.showMessageDialog(this, errNo, "Validasi Kamar", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            int harga;
            try {
                harga = Integer.parseInt(txtHarga.getText().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan angka bulat yang valid untuk harga.", "Validasi Kamar", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            String errHarga = HotelService.validasiHarga(harga);
            if (errHarga != null) {
                JOptionPane.showMessageDialog(this, errHarga, "Validasi Kamar", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            boolean berhasil = service.tambahKamar(pengguna, txtNo.getText(), (String) cbTipe.getSelectedItem(), harga);
            perbaruiBannerError();
            if (!berhasil) {
                JOptionPane.showMessageDialog(this, service.getLastError(), "Gagal Tambah Kamar", JOptionPane.WARNING_MESSAGE);
            } else {
                refreshSemuaData();
                return;
            }
        }
    }

    private void dialogEditHargaKamar() {
        if (!pengguna.bolehKelolaMasterKamar()) {
            JOptionPane.showMessageDialog(this, "Fitur Edit Harga khusus peran Admin.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Kamar k = getKamarTerpilihDiTabel();
        if (k == null) {
            JOptionPane.showMessageDialog(this, "Pilih baris kamar terlebih dahulu pada tabel.");
            return;
        }
        String nomor = k.getNomor();

        if (k.isTerisi()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Harga kamar tidak dapat diubah saat Kamar " + nomor + " sedang berstatus Terisi.",
                    "Edit Harga Ditolak",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String input = JOptionPane.showInputDialog(this, "Harga baru per malam untuk Kamar " + nomor + ":", k.getHargaPerMalam());
        if (input != null) {
            String trimmed = input.trim();
            if (trimmed.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Harga baru tidak boleh kosong.", "Validasi Harga", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                int hargaBaru = Integer.parseInt(trimmed);
                if (!service.updateHargaKamar(pengguna, nomor, hargaBaru)) {
                    perbaruiBannerError();
                    JOptionPane.showMessageDialog(this, service.getLastError(), "Gagal Edit Harga", JOptionPane.WARNING_MESSAGE);
                } else {
                    perbaruiBannerError();
                    refreshSemuaData();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Harga harus berupa angka bulat positif.", "Validasi Harga", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void hapusKamarTerpilih() {
        if (!pengguna.bolehKelolaMasterKamar()) {
            JOptionPane.showMessageDialog(this, "Fitur Hapus Kamar khusus peran Admin.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Kamar k = getKamarTerpilihDiTabel();
        if (k == null) {
            JOptionPane.showMessageDialog(this, "Pilih kamar yang ingin dihapus.");
            return;
        }
        String nomor = k.getNomor();
        int ok = JOptionPane.showConfirmDialog(this, "Hapus Kamar " + nomor + "?", "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            if (!service.hapusKamar(pengguna, nomor)) {
                perbaruiBannerError();
                JOptionPane.showMessageDialog(
                        this,
                        service.getLastError().isBlank() ? "Kamar sedang terisi atau sudah memiliki riwayat transaksi." : service.getLastError(),
                        "Gagal Hapus Kamar",
                        JOptionPane.WARNING_MESSAGE
                );
            } else {
                perbaruiBannerError();
                refreshSemuaData();
            }
        }
    }

    private void tandaiKamarSiapDariTabel() {
        Kamar k = getKamarTerpilihDiTabel();
        if (k == null) {
            JOptionPane.showMessageDialog(this, "Pilih kamar yang berstatus Perlu Dibersihkan terlebih dahulu.");
            return;
        }
        if (k.getStatus() == StatusKamar.PERLU_DIBERSIHKAN) {
            konfirmasiTandaiKamarSiap(k);
        } else if (k.getStatus() == StatusKamar.PERBAIKAN) {
            tanganiKlikKamarPerbaikan(k);
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Kamar " + k.getNomor() + " berstatus " + k.getStatus().getLabel() + ", tidak memerlukan konfirmasi siap.",
                    "Status Kamar",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void toggleModePerbaikanTerpilih() {
        if (!pengguna.bolehKelolaMasterKamar()) {
            JOptionPane.showMessageDialog(this, "Fitur Mode Perbaikan khusus peran Admin.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Kamar k = getKamarTerpilihDiTabel();
        if (k == null) {
            JOptionPane.showMessageDialog(this, "Pilih kamar pada tabel terlebih dahulu.");
            return;
        }
        if (k.isTerisi()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Kamar " + k.getNomor() + " sedang terisi dan tidak dapat masuk Mode Perbaikan.",
                    "Mode Perbaikan Ditolak",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        boolean aktifkanPerbaikan = k.getStatus() != StatusKamar.PERBAIKAN;
        String pesan = aktifkanPerbaikan
                ? "Ubah Kamar " + k.getNomor() + " ke status Perbaikan (tidak bisa Check-In)?"
                : "Selesaikan perbaikan dan kembalikan Kamar " + k.getNomor() + " ke status Kosong?";
        int ok = JOptionPane.showConfirmDialog(this, pesan, "Mode Perbaikan", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        boolean berhasil = service.setModePerbaikan(pengguna, k, aktifkanPerbaikan);
        perbaruiBannerError();
        refreshSemuaData();
        if (!berhasil) {
            JOptionPane.showMessageDialog(this, service.getLastError(), "Gagal Mode Perbaikan", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void dialogPerpanjangInapTerpilih() {
        Kamar k = getKamarTamuTerpilihDiTabel();
        if (k == null || !k.isTerisi()) {
            JOptionPane.showMessageDialog(this, "Pilih tamu pada tabel terlebih dahulu.");
            return;
        }
        tampilkanDialogPerpanjangInap(k);
    }

    private void dialogEditTamuTerpilih() {
        Kamar k = getKamarTamuTerpilihDiTabel();
        if (k == null || !k.isTerisi() || k.getTamuAktif() == null) {
            JOptionPane.showMessageDialog(this, "Pilih tamu pada tabel terlebih dahulu.");
            return;
        }
        String nomor = k.getNomor();

        Tamu t = k.getTamuAktif();
        JTextField txtNama = new JTextField(t.getNama(), 18);
        JTextField txtHp = new JTextField(t.getNoHp(), 18);
        JTextField txtId = new JTextField("-".equals(t.getNoIdentitas()) ? "" : t.getNoIdentitas(), 18);
        Theme.applyFocusBorder(txtNama, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));
        Theme.applyFocusBorder(txtHp, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));
        Theme.applyFocusBorder(txtId, Theme.SEARCH_TAUPE, new Insets(4, 8, 4, 8));

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Nama Tamu:")); form.add(txtNama);
        form.add(new JLabel("No. HP (angka):")); form.add(txtHp);
        form.add(new JLabel("No. KTP / ID:")); form.add(txtId);

        while (true) {
            int ok = JOptionPane.showConfirmDialog(this, form, "Edit Kontak Tamu (Kamar " + nomor + ")", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            String err = HotelService.validasiTamu(txtNama.getText(), txtHp.getText(), txtId.getText());
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Validasi Tamu", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            boolean berhasil = service.updateTamuAktif(k, txtNama.getText(), txtHp.getText(), txtId.getText());
            perbaruiBannerError();
            if (!berhasil) {
                JOptionPane.showMessageDialog(this, service.getLastError(), "Gagal Edit Tamu", JOptionPane.ERROR_MESSAGE);
            } else {
                refreshSemuaData();
            }
            return;
        }
    }

    private void checkOutDariTabelTamu() {
        Kamar k = getKamarTamuTerpilihDiTabel();
        if (k == null || !k.isTerisi()) {
            JOptionPane.showMessageDialog(this, "Pilih tamu pada tabel terlebih dahulu.");
            return;
        }
        tampilkanDialogKamarTerisi(k);
    }

    private void tambahTugasBaru() {
        while (true) {
            String judul = JOptionPane.showInputDialog(this, "Masukkan tugas harian baru (maks 255 karakter):");
            if (judul == null) return;
            String err = HotelService.validasiJudulTugas(judul);
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Validasi Tugas", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            boolean ok = service.tambahTugas(judul);
            perbaruiBannerError();
            if (!ok) {
                JOptionPane.showMessageDialog(this, service.getLastError(), "Error Tugas Harian", JOptionPane.ERROR_MESSAGE);
            } else {
                refreshDashboard();
            }
            return;
        }
    }

    private void exportCsv() {
        List<Transaksi> rows = getTransaksiTampilSaatIni();
        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada data transaksi untuk diekspor.", "Export CSV", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Transaksi (.csv)");
        chooser.setSelectedFile(new File("rekap_hotel_nusantara.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }
            if (file.exists()) {
                int replace = JOptionPane.showConfirmDialog(
                        this,
                        "File \"" + file.getName() + "\" sudah ada. Timpa file ini?",
                        "Konfirmasi Timpa File",
                        JOptionPane.YES_NO_OPTION
                );
                if (replace != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            try {
                service.exportLaporanCsv(file, rows);
                JOptionPane.showMessageDialog(
                        this,
                        "Berhasil mengekspor " + rows.size() + " transaksi ke:\n" + file.getAbsolutePath(),
                        "Export CSV Berhasil",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Gagal menyimpan file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private List<Transaksi> getTransaksiTampilSaatIni() {
        if (tblLaporan != null && tblLaporan.getRowCount() > 0) {
            List<Transaksi> ordered = new ArrayList<>();
            for (int viewRow = 0; viewRow < tblLaporan.getRowCount(); viewRow++) {
                int modelRow = tblLaporan.convertRowIndexToModel(viewRow);
                String idTrx = (String) modelLaporan.getValueAt(modelRow, 0);
                Transaksi trx = service.cariTransaksiById(idTrx);
                if (trx != null) {
                    ordered.add(trx);
                }
            }
            if (!ordered.isEmpty()) {
                return ordered;
            }
        }
        return getTransaksiTerfilter();
    }

    private void mulaiJamLive() {
        DateTimeFormatter fmtJam = DateTimeFormatter.ofPattern("HH:mm");
        DateTimeFormatter fmtTgl = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", LOCALE_ID);
        Runnable update = () -> {
            LocalDateTime now = LocalDateTime.now();
            lblClock.setText(now.format(fmtJam));
            lblDate.setText(now.format(fmtTgl));
        };
        update.run();
        clockTimer = new Timer(1000, e -> update.run());
        clockTimer.start();
    }

    private static final class ScrollableTaskPanel extends JPanel implements Scrollable {
        ScrollableTaskPanel() {
            super(new GridBagLayout());
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 48;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
