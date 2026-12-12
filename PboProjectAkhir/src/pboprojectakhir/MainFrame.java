package pboprojectakhir;

import pboprojectakhir.model.Kamar;
import pboprojectakhir.model.Tamu;
import pboprojectakhir.model.Transaksi;
import pboprojectakhir.model.TugasHarian;
import pboprojectakhir.service.HotelService;
import pboprojectakhir.ui.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainFrame extends JFrame {
    private final HotelService service = new HotelService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final JLabel lblKeterangan = new JLabel();
    private final JTextField txtSearch = new JTextField(16);
    private final JPanel bottomButtonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));

    private final List<RoundedButton> navButtons = new ArrayList<>();
    private String activeCardKey = "DASHBOARD";
    private String filterStatusMatriks = "SEMUA";

    private final JLabel lblKpiTotal = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKpiKosong = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKpiTerisi = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKpiPersen = new JLabel("Okupansi: 0%");
    private final JProgressBar pbOkupansi = new JProgressBar(0, 100);
    private final JLabel lblClock = new JLabel("10:10", SwingConstants.CENTER);
    private final JLabel lblDate = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblDashPendapatan = new JLabel("Rp 0", SwingConstants.CENTER);
    private final JPanel taskListPanel = new JPanel();
    private final JTextArea txtDashJournal = new JTextArea();

    private final JPanel matrixContainer = new JPanel(new BorderLayout());
    private final JPanel matrixGrid = new JPanel(new GridLayout(0, 4, 14, 14));
    private final JTextArea txtFullJournal = new JTextArea();
    private final JLabel lblTotalPendapatan = new JLabel("Total Pendapatan: Rp 0");

    private final DefaultTableModel modelKamar = buatModelTabel(
        new String[]{"No. Kamar", "Tipe", "Fasilitas", "Harga / Malam", "Status", "Tamu Saat Ini"}
    );
    private final DefaultTableModel modelTamu = buatModelTabel(
        new String[]{"Nama Tamu", "No. HP", "No. Identitas", "Kamar", "Lama Inap", "Total Biaya"}
    );
    private final DefaultTableModel modelLaporan = buatModelTabel(
        new String[]{"ID", "Kamar", "Tipe", "Tamu", "Check-In", "Malam", "Total Bayar", "Status"}
    );

    private JTable tblKamar;
    private JTable tblTamu;
    private Timer clockTimer;

    public MainFrame(String username) {
        super("Sistem Manajemen Hotel | Hotel Nusantara");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1160, 700);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buatSidebar(username), BorderLayout.WEST);
        root.add(buatAreaUtama(), BorderLayout.CENTER);
        setContentPane(root);

        mulaiJamLive();
        tampilkanHalaman("DASHBOARD");
    }

    private static DefaultTableModel buatModelTabel(String[] kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    private JPanel buatSidebar(String username) {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR_BROWN);
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBorder(new EmptyBorder(24, 18, 18, 18));

        JLabel lblHotel = new JLabel(Theme.spacedUpper("HOTEL"));
        lblHotel.setFont(Theme.font(Font.BOLD, 16));
        lblHotel.setForeground(Theme.TEXT_LIGHT);
        lblHotel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSubHotel = new JLabel(Theme.spacedUpper("NUSANTARA"));
        lblSubHotel.setFont(Theme.font(Font.PLAIN, 12));
        lblSubHotel.setForeground(Theme.TEXT_MUTED);
        lblSubHotel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblUser = new JLabel("Admin: " + username);
        lblUser.setFont(Theme.font(Font.ITALIC, 11));
        lblUser.setForeground(Theme.TEXT_MUTED);
        lblUser.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(lblHotel);
        sidebar.add(Box.createVerticalStrut(2));
        sidebar.add(lblSubHotel);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(lblUser);
        sidebar.add(Box.createVerticalStrut(24));

        tambahTombolNav(sidebar, "Dashboard", "DASHBOARD");
        tambahTombolNav(sidebar, "Matriks Kamar", "MATRIKS");
        tambahTombolNav(sidebar, "Data Kamar", "KAMAR");
        tambahTombolNav(sidebar, "Data Tamu", "TAMU");
        tambahTombolNav(sidebar, "Laporan & Rekap", "LAPORAN");
        tambahTombolNav(sidebar, "Catatan Shift", "CATATAN");

        sidebar.add(Box.createVerticalGlue());

        RoundedPanel dbBadge = new RoundedPanel(14, service.isDbConnected() ? Theme.GREEN_EMPTY : Theme.ESPRESSO_DARK);
        dbBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 5));
        dbBadge.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel lblDb = new JLabel("DB: " + service.getStatusKoneksi());
        lblDb.setFont(Theme.font(Font.BOLD, 10));
        lblDb.setForeground(Theme.TEXT_LIGHT);
        dbBadge.add(lblDb);
        sidebar.add(dbBadge);
        sidebar.add(Box.createVerticalStrut(10));

        RoundedButton btnLogout = new RoundedButton("Logout", Theme.RED_OCCUPIED, Theme.RED_HOVER, Theme.TEXT_LIGHT, 22);
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnLogout.setPreferredSize(new Dimension(190, 38));
        btnLogout.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLogout.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this, "Keluar ke halaman login?", "Logout", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                if (clockTimer != null) clockTimer.stop();
                dispose();
                new LoginFrame().setVisible(true);
            }
        });
        sidebar.add(btnLogout);

        return sidebar;
    }

    private void tambahTombolNav(JPanel sidebar, String label, String cardKey) {
        RoundedButton btn = new RoundedButton(label, Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 22);
        btn.putClientProperty("cardKey", cardKey);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(190, 38));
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

        lblKeterangan.setFont(Theme.font(Font.BOLD, 13));
        lblKeterangan.setForeground(Theme.ESPRESSO_DARK);
        topBar.add(lblKeterangan, BorderLayout.CENTER);

        RoundedPanel searchWrap = new RoundedPanel(20, Theme.SEARCH_TAUPE, Theme.ESPRESSO_DARK);
        searchWrap.setLayout(new BorderLayout(6, 0));
        searchWrap.setBorder(new EmptyBorder(4, 12, 4, 12));
        searchWrap.setPreferredSize(new Dimension(235, 32));

        JLabel lblSearchIcon = new JLabel("Cari:");
        lblSearchIcon.setFont(Theme.font(Font.BOLD, 11));
        lblSearchIcon.setForeground(Theme.TEXT_LIGHT);
        lblSearchIcon.setLabelFor(txtSearch);

        txtSearch.setOpaque(false);
        txtSearch.setBorder(BorderFactory.createEmptyBorder());
        txtSearch.setForeground(Theme.TEXT_LIGHT);
        txtSearch.setCaretColor(Theme.TEXT_LIGHT);
        txtSearch.setFont(Theme.font(Font.PLAIN, 12));
        txtSearch.setToolTipText("Cari nomor kamar, tipe, atau nama tamu (tekan Esc untuk reset)");
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshSemuaData(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshSemuaData(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshSemuaData(); }
        });
        txtSearch.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    txtSearch.setText("");
                }
            }
        });

        searchWrap.add(lblSearchIcon, BorderLayout.WEST);
        searchWrap.add(txtSearch, BorderLayout.CENTER);
        topBar.add(searchWrap, BorderLayout.EAST);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.setBorder(new EmptyBorder(16, 18, 16, 18));

        cardPanel.setOpaque(false);
        cardPanel.add(buatPanelDashboard(), "DASHBOARD");
        cardPanel.add(buatPanelMatriks(), "MATRIKS");
        cardPanel.add(buatPanelKamar(), "KAMAR");
        cardPanel.add(buatPanelTamu(), "TAMU");
        cardPanel.add(buatPanelLaporan(), "LAPORAN");
        cardPanel.add(buatPanelCatatan(), "CATATAN");
        centerWrapper.add(cardPanel, BorderLayout.CENTER);

        bottomButtonBar.setBackground(Theme.CARD_BEIGE);
        bottomButtonBar.setBorder(new EmptyBorder(4, 14, 4, 14));

        main.add(topBar, BorderLayout.NORTH);
        main.add(centerWrapper, BorderLayout.CENTER);
        main.add(bottomButtonBar, BorderLayout.SOUTH);
        return main;
    }

    private JPanel buatPanelDashboard() {
        JPanel dash = new JPanel(new GridBagLayout());
        dash.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.insets = new Insets(6, 6, 6, 6);
        g.weighty = 1.0;

        JPanel leftCol = new JPanel(new BorderLayout(0, 12));
        leftCol.setOpaque(false);

        RoundedPanel kpiCard = new RoundedPanel(22, Theme.CARD_BEIGE);
        kpiCard.setLayout(new BorderLayout(0, 10));
        kpiCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel lblKpiHeader = new JLabel(Theme.spacedUpper("RINGKASAN KAMAR"));
        lblKpiHeader.setFont(Theme.font(Font.BOLD, 12));
        lblKpiHeader.setForeground(Theme.ESPRESSO_DARK);
        kpiCard.add(lblKpiHeader, BorderLayout.NORTH);

        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 10, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(buatMiniKpi("TOTAL", lblKpiTotal, Theme.ESPRESSO_DARK));
        kpiRow.add(buatMiniKpi("KOSONG", lblKpiKosong, Theme.GREEN_EMPTY));
        kpiRow.add(buatMiniKpi("TERISI", lblKpiTerisi, Theme.RED_OCCUPIED));
        kpiCard.add(kpiRow, BorderLayout.CENTER);

        JPanel progWrap = new JPanel(new BorderLayout(0, 4));
        progWrap.setOpaque(false);
        lblKpiPersen.setFont(Theme.font(Font.BOLD, 11));
        lblKpiPersen.setForeground(Theme.ESPRESSO_DARK);
        pbOkupansi.setForeground(Theme.SIDEBAR_BROWN);
        pbOkupansi.setBackground(Theme.SURFACE_WHITE);
        pbOkupansi.setBorderPainted(false);
        pbOkupansi.setPreferredSize(new Dimension(0, 8));
        progWrap.add(lblKpiPersen, BorderLayout.NORTH);
        progWrap.add(pbOkupansi, BorderLayout.SOUTH);
        kpiCard.add(progWrap, BorderLayout.SOUTH);

        leftCol.add(kpiCard, BorderLayout.NORTH);

        JPanel leftBottom = new JPanel(new GridLayout(1, 2, 12, 0));
        leftBottom.setOpaque(false);

        RoundedPanel journalCard = new RoundedPanel(22, Theme.SIDEBAR_BROWN);
        journalCard.setLayout(new BorderLayout(0, 8));
        journalCard.setBorder(new EmptyBorder(14, 14, 14, 14));
        JLabel lblJournal = new JLabel(Theme.spacedUpper("JOURNAL"), SwingConstants.CENTER);
        lblJournal.setFont(Theme.font(Font.BOLD, 13));
        lblJournal.setForeground(Theme.TEXT_LIGHT);
        journalCard.add(lblJournal, BorderLayout.NORTH);

        txtDashJournal.setLineWrap(true);
        txtDashJournal.setWrapStyleWord(true);
        txtDashJournal.setEditable(false);
        txtDashJournal.setOpaque(false);
        txtDashJournal.setForeground(Theme.TEXT_MUTED);
        txtDashJournal.setFont(Theme.font(Font.PLAIN, 12));
        JScrollPane spJournal = new JScrollPane(txtDashJournal);
        spJournal.setOpaque(false);
        spJournal.getViewport().setOpaque(false);
        spJournal.setBorder(BorderFactory.createEmptyBorder());
        journalCard.add(spJournal, BorderLayout.CENTER);

        RoundedButton btnBukaJournal = new RoundedButton("Edit Catatan", Theme.ESPRESSO_DARK, Theme.CANVAS_TAUPE, Theme.TEXT_LIGHT, 14);
        btnBukaJournal.setFont(Theme.font(Font.BOLD, 11));
        btnBukaJournal.addActionListener(e -> tampilkanHalaman("CATATAN"));
        journalCard.add(btnBukaJournal, BorderLayout.SOUTH);

        RoundedPanel clockCard = new RoundedPanel(22, Theme.CARD_BEIGE);
        clockCard.setLayout(new BorderLayout(0, 6));
        clockCard.setBorder(new EmptyBorder(16, 12, 16, 12));
        lblClock.setFont(Theme.font(Font.BOLD, 34));
        lblClock.setForeground(Theme.SIDEBAR_BROWN);
        lblDate.setFont(Theme.font(Font.BOLD, 12));
        lblDate.setForeground(Theme.ESPRESSO_DARK);
        JLabel lblLoc = new JLabel("Front Desk", SwingConstants.CENTER);
        lblLoc.setFont(Theme.font(Font.BOLD, 11));
        lblLoc.setForeground(Theme.ESPRESSO_DARK);
        clockCard.add(lblLoc, BorderLayout.NORTH);
        clockCard.add(lblClock, BorderLayout.CENTER);
        clockCard.add(lblDate, BorderLayout.SOUTH);

        leftBottom.add(journalCard);
        leftBottom.add(clockCard);
        leftCol.add(leftBottom, BorderLayout.CENTER);

        JPanel centerCol = new JPanel(new BorderLayout(0, 12));
        centerCol.setOpaque(false);

        RoundedPanel taskCard = new RoundedPanel(22, Theme.SIDEBAR_BROWN);
        taskCard.setLayout(new BorderLayout(0, 10));
        taskCard.setBorder(new EmptyBorder(16, 16, 14, 16));

        JLabel lblTaskTitle = new JLabel(Theme.spacedUpper("TODAY TASK"), SwingConstants.CENTER);
        lblTaskTitle.setFont(Theme.font(Font.BOLD, 14));
        lblTaskTitle.setForeground(Theme.TEXT_LIGHT);
        taskCard.add(lblTaskTitle, BorderLayout.NORTH);

        taskListPanel.setOpaque(false);
        taskListPanel.setLayout(new BoxLayout(taskListPanel, BoxLayout.Y_AXIS));
        JScrollPane spTask = new JScrollPane(taskListPanel);
        spTask.setOpaque(false);
        spTask.getViewport().setOpaque(false);
        spTask.setBorder(BorderFactory.createEmptyBorder());
        taskCard.add(spTask, BorderLayout.CENTER);

        RoundedButton btnAddTask = new RoundedButton("+ Tambah Tugas", Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 14);
        btnAddTask.setFont(Theme.font(Font.BOLD, 11));
        btnAddTask.addActionListener(e -> tambahTugasBaru());
        taskCard.add(btnAddTask, BorderLayout.SOUTH);

        centerCol.add(taskCard, BorderLayout.CENTER);

        RoundedPanel folderCard = new RoundedPanel(22, Theme.CARD_BEIGE);
        folderCard.setLayout(new FlowLayout(FlowLayout.CENTER, 14, 10));
        folderCard.setBorder(new EmptyBorder(6, 10, 6, 10));

        FolderIconButton fMatriks = new FolderIconButton("Matriks");
        fMatriks.addActionListener(e -> tampilkanHalaman("MATRIKS"));
        FolderIconButton fTamu = new FolderIconButton("Data Tamu");
        fTamu.addActionListener(e -> tampilkanHalaman("TAMU"));
        FolderIconButton fLaporan = new FolderIconButton("Laporan");
        fLaporan.addActionListener(e -> tampilkanHalaman("LAPORAN"));

        folderCard.add(fMatriks);
        folderCard.add(fTamu);
        folderCard.add(fLaporan);
        centerCol.add(folderCard, BorderLayout.SOUTH);

        RoundedPanel rightCol = new RoundedPanel(22, Theme.CARD_BEIGE);
        rightCol.setLayout(new BorderLayout(0, 14));
        rightCol.setBorder(new EmptyBorder(16, 16, 16, 16));

        RoundedPanel revBox = new RoundedPanel(18, Theme.SIDEBAR_BROWN);
        revBox.setLayout(new BorderLayout(0, 4));
        revBox.setBorder(new EmptyBorder(16, 14, 16, 14));
        JLabel lblRevTitle = new JLabel(Theme.spacedUpper("PENDAPATAN"), SwingConstants.CENTER);
        lblRevTitle.setFont(Theme.font(Font.BOLD, 11));
        lblRevTitle.setForeground(Theme.TEXT_MUTED);
        lblDashPendapatan.setFont(Theme.font(Font.BOLD, 20));
        lblDashPendapatan.setForeground(Theme.TEXT_LIGHT);
        revBox.add(lblRevTitle, BorderLayout.NORTH);
        revBox.add(lblDashPendapatan, BorderLayout.CENTER);

        rightCol.add(revBox, BorderLayout.NORTH);
        rightCol.add(new CalendarWidget(), BorderLayout.CENTER);

        g.gridx = 0; g.weightx = 0.36; dash.add(leftCol, g);
        g.gridx = 1; g.weightx = 0.34; dash.add(centerCol, g);
        g.gridx = 2; g.weightx = 0.30; dash.add(rightCol, g);

        return dash;
    }

    private JPanel buatMiniKpi(String judul, JLabel lblAngka, Color warnaAngka) {
        RoundedPanel p = new RoundedPanel(14, Theme.SURFACE_WHITE);
        p.setLayout(new BorderLayout(0, 2));
        p.setBorder(new EmptyBorder(8, 6, 8, 6));

        JLabel lblT = new JLabel(judul, SwingConstants.CENTER);
        lblT.setFont(Theme.font(Font.BOLD, 10));
        lblT.setForeground(Theme.ESPRESSO_DARK);

        lblAngka.setFont(Theme.font(Font.BOLD, 20));
        lblAngka.setForeground(warnaAngka);

        p.add(lblT, BorderLayout.NORTH);
        p.add(lblAngka, BorderLayout.CENTER);
        return p;
    }

    private JPanel buatPanelMatriks() {
        matrixContainer.setOpaque(false);
        matrixGrid.setOpaque(false);
        return matrixContainer;
    }

    private JPanel buatPanelKamar() {
        tblKamar = buatTabelStyled(modelKamar);
        return bungkusTabel(tblKamar);
    }

    private JPanel buatPanelTamu() {
        tblTamu = buatTabelStyled(modelTamu);
        return bungkusTabel(tblTamu);
    }

    private JPanel buatPanelLaporan() {
        JTable tblLaporan = buatTabelStyled(modelLaporan);
        RoundedPanel panel = bungkusTabel(tblLaporan);

        JPanel info = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        info.setBackground(Theme.CARD_BEIGE);
        lblTotalPendapatan.setFont(Theme.font(Font.BOLD, 14));
        lblTotalPendapatan.setForeground(Theme.ESPRESSO_DARK);
        info.add(lblTotalPendapatan);
        panel.add(info, BorderLayout.SOUTH);
        return panel;
    }

    private JTable buatTabelStyled(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.CARD_BEIGE);
        table.setSelectionBackground(Theme.CARD_BEIGE);
        table.setSelectionForeground(Theme.ESPRESSO_DARK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.font(Font.BOLD, 12));
        header.setBackground(Theme.CARD_BEIGE);
        header.setForeground(Theme.ESPRESSO_DARK);
        header.setPreferredSize(new Dimension(0, 36));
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

        JLabel lbl = new JLabel(Theme.spacedUpper("CATATAN SHIFT RESEPSIONIS"));
        lbl.setFont(Theme.font(Font.BOLD, 14));
        lbl.setForeground(Theme.ESPRESSO_DARK);
        card.add(lbl, BorderLayout.NORTH);

        txtFullJournal.setFont(Theme.font(Font.PLAIN, 14));
        txtFullJournal.setForeground(Theme.ESPRESSO_DARK);
        txtFullJournal.setBackground(Theme.SURFACE_WHITE);
        txtFullJournal.setLineWrap(true);
        txtFullJournal.setWrapStyleWord(true);
        txtFullJournal.setBorder(new EmptyBorder(12, 14, 12, 14));
        txtFullJournal.setText(service.getCatatanShift());

        JScrollPane sp = new JScrollPane(txtFullJournal);
        sp.setBorder(BorderFactory.createLineBorder(Theme.SEARCH_TAUPE, 1, true));
        card.add(sp, BorderLayout.CENTER);

        return card;
    }

    private void tampilkanHalaman(String key) {
        activeCardKey = key;
        service.reloadData();
        refreshSemuaData();
        cardLayout.show(cardPanel, key);

        for (RoundedButton b : navButtons) {
            boolean aktif = key.equals(b.getClientProperty("cardKey"));
            b.setColors(aktif ? Theme.SURFACE_WHITE : Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK);
        }

        bottomButtonBar.removeAll();
        switch (key) {
            case "DASHBOARD":
                lblKeterangan.setText("DASHBOARD   |   Ringkasan operasional Hotel Nusantara hari ini");
                tambahTombolBawah("Check-In Cepat", e -> tampilkanHalaman("MATRIKS"));
                tambahTombolBawah("Tambah Tugas", e -> tambahTugasBaru());
                break;
            case "MATRIKS":
                lblKeterangan.setText("MATRIKS KAMAR   |   Hijau: Kosong (Check-In)  •  Merah: Terisi (Check-Out)");
                tambahTombolBawah("Semua", e -> { filterStatusMatriks = "SEMUA"; refreshMatriks(); });
                tambahTombolBawah("Kosong", e -> { filterStatusMatriks = "KOSONG"; refreshMatriks(); });
                tambahTombolBawah("Terisi", e -> { filterStatusMatriks = "TERISI"; refreshMatriks(); });
                break;
            case "KAMAR":
                lblKeterangan.setText("DATA KAMAR   |   Kelola nomor, tipe, fasilitas, dan tarif kamar");
                tambahTombolBawah("Tambah Kamar", e -> dialogTambahKamar());
                tambahTombolBawah("Edit Harga", e -> dialogEditHargaKamar());
                tambahTombolBawah("Hapus Kamar", e -> hapusKamarTerpilih());
                break;
            case "TAMU":
                lblKeterangan.setText("DATA TAMU AKTIF   |   Daftar tamu yang sedang menginap saat ini");
                tambahTombolBawah("Check-Out Terpilih", e -> checkOutDariTabelTamu());
                break;
            case "LAPORAN":
                lblKeterangan.setText("LAPORAN & REKAP   |   Riwayat transaksi check-in, check-out, dan pendapatan");
                tambahTombolBawah("Export CSV", e -> exportCsv());
                break;
            case "CATATAN":
                lblKeterangan.setText("CATATAN SHIFT   |   Log serah terima resepsionis & permintaan tamu");
                txtFullJournal.setText(service.getCatatanShift());
                tambahTombolBawah("Simpan Catatan", e -> {
                    service.setCatatanShift(txtFullJournal.getText());
                    refreshDashboard();
                    JOptionPane.showMessageDialog(this, "Catatan shift berhasil disimpan.");
                });
                break;
        }
        bottomButtonBar.revalidate();
        bottomButtonBar.repaint();
    }

    private void tambahTombolBawah(String teks, ActionListener aksi) {
        RoundedButton btn = new RoundedButton(teks, Theme.SIDEBAR_BROWN, Theme.ESPRESSO_DARK, Theme.TEXT_LIGHT, 16);
        btn.setFont(Theme.font(Font.BOLD, 11));
        btn.setPreferredSize(new Dimension(138, 32));
        btn.addActionListener(aksi);
        bottomButtonBar.add(btn);
    }

    private void refreshSemuaData() {
        String q = txtSearch.getText().trim().toLowerCase();

        refreshDashboard();
        refreshMatriks();

        modelKamar.setRowCount(0);
        modelTamu.setRowCount(0);
        for (Kamar k : service.getDaftarKamar()) {
            String namaTamu = k.isTerisi() ? k.getTamuAktif().getNama() : "-";
            boolean matchKamar = q.isEmpty()
                    || k.getNomor().toLowerCase().contains(q)
                    || k.getTipe().toLowerCase().contains(q)
                    || namaTamu.toLowerCase().contains(q);
            if (matchKamar) {
                modelKamar.addRow(new Object[]{
                    k.getNomor(), k.getTipe(), k.getFasilitas(),
                    Theme.formatRupiah(k.getHargaPerMalam()),
                    k.isTerisi() ? "Terisi" : "Kosong",
                    namaTamu
                });
            }

            if (k.isTerisi()) {
                Tamu t = k.getTamuAktif();
                boolean matchTamu = q.isEmpty()
                        || t.getNama().toLowerCase().contains(q)
                        || t.getNoHp().toLowerCase().contains(q)
                        || k.getNomor().toLowerCase().contains(q);
                if (matchTamu) {
                    modelTamu.addRow(new Object[]{
                        t.getNama(), t.getNoHp(), t.getNoIdentitas(),
                        k.getNomor(), k.getLamaInap() + " malam",
                        Theme.formatRupiah(k.hitungTotalBiaya(k.getLamaInap()))
                    });
                }
            }
        }

        modelLaporan.setRowCount(0);
        for (Transaksi trx : service.getDaftarTransaksi()) {
            boolean matchTrx = q.isEmpty()
                    || trx.getIdTransaksi().toLowerCase().contains(q)
                    || trx.getNomorKamar().toLowerCase().contains(q)
                    || trx.getNamaTamu().toLowerCase().contains(q)
                    || trx.getStatus().toLowerCase().contains(q);
            if (matchTrx) {
                modelLaporan.addRow(new Object[]{
                    trx.getIdTransaksi(), trx.getNomorKamar(), trx.getTipeKamar(),
                    trx.getNamaTamu(), trx.getWaktuCheckInFormatted(),
                    trx.getLamaInap(), Theme.formatRupiah(trx.getTotalBayar()),
                    trx.getStatus()
                });
            }
        }
        lblTotalPendapatan.setText("Total Pendapatan: " + Theme.formatRupiah(service.getTotalPendapatan()));
    }

    private void refreshDashboard() {
        int total = service.getDaftarKamar().size();
        int terisi = service.hitungKamarTerisi();
        int kosong = service.hitungKamarKosong();
        int persen = total == 0 ? 0 : (terisi * 100 / total);

        lblKpiTotal.setText(String.valueOf(total));
        lblKpiKosong.setText(String.valueOf(kosong));
        lblKpiTerisi.setText(String.valueOf(terisi));
        lblKpiPersen.setText("Okupansi: " + persen + "% (" + terisi + "/" + total + " kamar)");
        pbOkupansi.setValue(persen);
        lblDashPendapatan.setText(Theme.formatRupiah(service.getTotalPendapatan()));
        txtDashJournal.setText(service.getCatatanShift());

        taskListPanel.removeAll();
        for (TugasHarian tugas : service.getDaftarTugas()) {
            JCheckBox cb = new JCheckBox(tugas.getJudul(), tugas.isSelesai());
            cb.setOpaque(false);
            cb.setForeground(Theme.TEXT_LIGHT);
            cb.setFont(Theme.font(tugas.isSelesai() ? Font.ITALIC : Font.PLAIN, 12));
            cb.setFocusPainted(false);
            cb.addActionListener(e -> {
                service.toggleTugas(tugas, cb.isSelected());
                cb.setFont(Theme.font(tugas.isSelesai() ? Font.ITALIC : Font.PLAIN, 12));
            });
            taskListPanel.add(cb);
            taskListPanel.add(Box.createVerticalStrut(6));
        }
        taskListPanel.revalidate();
        taskListPanel.repaint();
    }

    private void refreshMatriks() {
        String q = txtSearch.getText().trim().toLowerCase();
        matrixGrid.removeAll();
        matrixContainer.removeAll();

        int shown = 0;
        for (Kamar k : service.getDaftarKamar()) {
            if ("KOSONG".equals(filterStatusMatriks) && k.isTerisi()) continue;
            if ("TERISI".equals(filterStatusMatriks) && !k.isTerisi()) continue;

            String tamu = k.isTerisi() ? k.getTamuAktif().getNama() : "";
            if (!q.isEmpty()
                    && !k.getNomor().toLowerCase().contains(q)
                    && !k.getTipe().toLowerCase().contains(q)
                    && !tamu.toLowerCase().contains(q)) {
                continue;
            }

            String status = k.isTerisi() ? "TERISI (" + tamu + ")" : "KOSONG • " + Theme.formatRupiah(k.getHargaPerMalam());
            String html = "<html><center><span style='font-size:15px'><b>Kamar " + k.getNomor() + "</b></span><br>"
                        + "<span style='font-size:11px'>" + k.getTipe() + "</span><br>"
                        + "<span style='font-size:10px'>" + status + "</span></center></html>";

            Color bg = k.isTerisi() ? Theme.RED_OCCUPIED : Theme.GREEN_EMPTY;
            Color hover = k.isTerisi() ? Theme.RED_HOVER : Theme.GREEN_HOVER;
            RoundedButton btn = new RoundedButton(html, bg, hover, Theme.TEXT_LIGHT, 20);
            btn.setPreferredSize(new Dimension(180, 115));
            btn.addActionListener(e -> klikKamar(k));
            matrixGrid.add(btn);
            shown++;
        }

        if (shown == 0) {
            RoundedPanel emptyCard = new RoundedPanel(20, Theme.CARD_BEIGE);
            emptyCard.setLayout(new GridBagLayout());
            JPanel inner = new JPanel();
            inner.setOpaque(false);
            inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

            String msg = q.isEmpty()
                    ? "Belum ada kamar pada filter \"" + filterStatusMatriks + "\"."
                    : "Tidak ada kamar yang cocok dengan pencarian \"" + txtSearch.getText().trim() + "\".";
            JLabel lblEmpty = new JLabel(msg);
            lblEmpty.setFont(Theme.font(Font.BOLD, 14));
            lblEmpty.setForeground(Theme.ESPRESSO_DARK);
            lblEmpty.setAlignmentX(Component.CENTER_ALIGNMENT);

            RoundedButton btnReset = new RoundedButton("Reset Filter", Theme.SIDEBAR_BROWN, Theme.ESPRESSO_DARK, Theme.TEXT_LIGHT, 16);
            btnReset.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnReset.setPreferredSize(new Dimension(130, 34));
            btnReset.addActionListener(e -> {
                filterStatusMatriks = "SEMUA";
                txtSearch.setText("");
                refreshMatriks();
            });

            inner.add(lblEmpty);
            inner.add(Box.createVerticalStrut(12));
            inner.add(btnReset);
            emptyCard.add(inner);
            matrixContainer.add(emptyCard, BorderLayout.CENTER);
        } else {
            JScrollPane scroll = new JScrollPane(matrixGrid);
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
        if (!k.isTerisi()) {
            JTextField txtNama = new JTextField(16);
            JTextField txtHp = new JTextField(16);
            JTextField txtId = new JTextField(16);
            JSpinner spMalam = new JSpinner(new SpinnerNumberModel(1, 1, 30, 1));

            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(5, 5, 5, 5);
            c.anchor = GridBagConstraints.WEST;

            c.gridx = 0; c.gridy = 0; form.add(new JLabel("Kamar:"), c);
            c.gridx = 1; form.add(new JLabel(k.getNomor() + " (" + k.getTipe() + " - " + Theme.formatRupiah(k.getHargaPerMalam()) + "/malam)"), c);
            c.gridx = 0; c.gridy = 1; form.add(new JLabel("Nama Tamu:"), c);
            c.gridx = 1; form.add(txtNama, c);
            c.gridx = 0; c.gridy = 2; form.add(new JLabel("No. HP:"), c);
            c.gridx = 1; form.add(txtHp, c);
            c.gridx = 0; c.gridy = 3; form.add(new JLabel("No. KTP / ID:"), c);
            c.gridx = 1; form.add(txtId, c);
            c.gridx = 0; c.gridy = 4; form.add(new JLabel("Lama Inap (malam):"), c);
            c.gridx = 1; form.add(spMalam, c);

            int ok = JOptionPane.showConfirmDialog(this, form, "Check-In Kamar " + k.getNomor(), JOptionPane.OK_CANCEL_OPTION);
            if (ok == JOptionPane.OK_OPTION) {
                String nama = txtNama.getText().trim();
                if (nama.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Nama tamu wajib diisi.");
                    return;
                }
                int malam = (Integer) spMalam.getValue();
                try {
                    service.prosesCheckIn(k, new Tamu(nama, txtHp.getText().trim(), txtId.getText().trim()), malam);
                    refreshSemuaData();
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            Tamu t = k.getTamuAktif();
            long total = k.hitungTotalBiaya(k.getLamaInap());
            String pesan = "Kamar: " + k.getNomor() + " (" + k.getTipe() + ")\n"
                         + "Tamu: " + t.getNama() + " (" + t.getNoHp() + ")\n"
                         + "No. ID: " + t.getNoIdentitas() + "\n"
                         + "Lama Inap: " + k.getLamaInap() + " malam\n"
                         + "Total Tagihan: " + Theme.formatRupiah(total) + "\n\n"
                         + "Proses Check-Out sekarang?";
            int ok = JOptionPane.showConfirmDialog(this, pesan, "Detail & Check-Out Kamar " + k.getNomor(), JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                try {
                    service.prosesCheckOut(k);
                    refreshSemuaData();
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void dialogTambahKamar() {
        JTextField txtNo = new JTextField(12);
        JComboBox<String> cbTipe = new JComboBox<>(new String[]{"Standard", "Deluxe", "Suite"});
        JTextField txtHarga = new JTextField("450000", 12);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("No. Kamar:")); form.add(txtNo);
        form.add(new JLabel("Tipe Kamar:")); form.add(cbTipe);
        form.add(new JLabel("Harga / Malam (Rp):")); form.add(txtHarga);

        int ok = JOptionPane.showConfirmDialog(this, form, "Tambah Kamar Baru", JOptionPane.OK_CANCEL_OPTION);
        if (ok == JOptionPane.OK_OPTION) {
            try {
                int harga = Integer.parseInt(txtHarga.getText().trim());
                boolean berhasil = service.tambahKamar(txtNo.getText(), (String) cbTipe.getSelectedItem(), harga);
                if (!berhasil) {
                    JOptionPane.showMessageDialog(this, "Nomor kamar kosong, sudah terdaftar, atau harga tidak valid.");
                } else {
                    refreshSemuaData();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan angka bulat yang valid untuk harga.");
            }
        }
    }

    private void dialogEditHargaKamar() {
        int row = tblKamar.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris kamar terlebih dahulu pada tabel.");
            return;
        }
        String nomor = (String) modelKamar.getValueAt(row, 0);
        Kamar k = service.cariKamarByNomor(nomor);
        if (k == null) return;

        String input = JOptionPane.showInputDialog(this, "Harga baru per malam untuk Kamar " + nomor + ":", k.getHargaPerMalam());
        if (input != null && !input.trim().isEmpty()) {
            try {
                int hargaBaru = Integer.parseInt(input.trim());
                if (!service.updateHargaKamar(nomor, hargaBaru)) {
                    JOptionPane.showMessageDialog(this, "Gagal memperbarui harga kamar.");
                } else {
                    refreshSemuaData();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Harga harus berupa angka positif.");
            }
        }
    }

    private void hapusKamarTerpilih() {
        int row = tblKamar.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih kamar yang ingin dihapus.");
            return;
        }
        String nomor = (String) modelKamar.getValueAt(row, 0);
        int ok = JOptionPane.showConfirmDialog(this, "Hapus Kamar " + nomor + "?", "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            if (!service.hapusKamar(nomor)) {
                JOptionPane.showMessageDialog(this, "Kamar tidak dapat dihapus karena sedang terisi.");
            } else {
                refreshSemuaData();
            }
        }
    }

    private void checkOutDariTabelTamu() {
        int row = tblTamu.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih tamu pada tabel terlebih dahulu.");
            return;
        }
        String nomor = (String) modelTamu.getValueAt(row, 3);
        Kamar k = service.cariKamarByNomor(nomor);
        if (k != null && k.isTerisi()) {
            klikKamar(k);
        }
    }

    private void tambahTugasBaru() {
        String judul = JOptionPane.showInputDialog(this, "Masukkan tugas harian baru:");
        if (judul != null && !judul.trim().isEmpty()) {
            service.tambahTugas(judul.trim());
            refreshDashboard();
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Transaksi (.csv)");
        chooser.setSelectedFile(new File("rekap_hotel_nusantara.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }
            try {
                service.exportLaporanCsv(file);
                JOptionPane.showMessageDialog(this, "Laporan berhasil diekspor ke:\n" + file.getAbsolutePath());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Gagal menyimpan file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void mulaiJamLive() {
        DateTimeFormatter fmtJam = DateTimeFormatter.ofPattern("HH:mm");
        DateTimeFormatter fmtTgl = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", new Locale("id", "ID"));
        Runnable update = () -> {
            LocalDateTime now = LocalDateTime.now();
            lblClock.setText(now.format(fmtJam));
            lblDate.setText(now.format(fmtTgl));
        };
        update.run();
        clockTimer = new Timer(1000, e -> update.run());
        clockTimer.start();
    }
}