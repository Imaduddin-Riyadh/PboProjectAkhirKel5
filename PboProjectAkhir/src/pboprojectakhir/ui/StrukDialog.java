package pboprojectakhir.ui;

import pboprojectakhir.model.Transaksi;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Dialog pratinjau struk transaksi inap dengan dukungan cetak PDF bawaan dan ekspor teks UTF-8.
 */
public class StrukDialog extends JDialog {
    private final Transaksi transaksi;
    private final String namaStaf;
    private final String keteranganTarif;
    private final long hargaPerMalam;
    private final JTextPane previewPane;

    public StrukDialog(Window owner, Transaksi trx, String namaStaf, String keteranganTarif, long hargaPerMalam) {
        super(owner, "Struk Transaksi - " + safeValue(trx == null ? null : trx.getIdTransaksi()), ModalityType.APPLICATION_MODAL);
        if (trx == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh null.");
        }
        this.transaksi = trx;
        this.namaStaf = safeValue(namaStaf);
        this.keteranganTarif = isBlank(keteranganTarif) ? "Tarif standar" : keteranganTarif.trim();
        this.hargaPerMalam = hargaPerMalam;

        setSize(580, 685);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Theme.CANVAS_TAUPE);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        RoundedPanel sheetCard = new RoundedPanel(18, Theme.SURFACE_WHITE, Theme.BORDER_SOFT);
        sheetCard.setLayout(new BorderLayout());
        sheetCard.setBorder(new EmptyBorder(6, 8, 6, 8));

        previewPane = new JTextPane();
        previewPane.setContentType("text/html");
        previewPane.setEditable(false);
        previewPane.setBackground(Theme.SURFACE_WHITE);
        previewPane.setBorder(new EmptyBorder(2, 6, 2, 6));
        previewPane.setText(buildHtmlReceipt(this.transaksi, this.namaStaf, this.keteranganTarif, this.hargaPerMalam));
        previewPane.setCaretPosition(0);
        previewPane.getAccessibleContext().setAccessibleName("Pratinjau struk transaksi");

        JScrollPane scroll = new JScrollPane(previewPane);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE_WHITE);
        sheetCard.add(scroll, BorderLayout.CENTER);
        root.add(sheetCard, BorderLayout.CENTER);

        RoundedPanel actionBar = new RoundedPanel(14, Theme.CARD_BEIGE, Theme.BORDER_SOFT);
        actionBar.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 8));

        RoundedButton btnCetak = new RoundedButton(
                "Cetak / Simpan PDF", Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 14);
        btnCetak.setPreferredSize(new Dimension(168, 36));
        btnCetak.getAccessibleContext().setAccessibleName("Cetak atau simpan struk ke PDF");
        btnCetak.setToolTipText("Buka dialog cetak sistem atau simpan sebagai PDF");
        btnCetak.addActionListener(e -> cetakStruk());

        RoundedButton btnSimpanTxt = new RoundedButton(
                "Simpan (.txt)", Theme.GREEN_EMPTY, Theme.GREEN_HOVER, Theme.TEXT_LIGHT, 14);
        btnSimpanTxt.setPreferredSize(new Dimension(132, 36));
        btnSimpanTxt.getAccessibleContext().setAccessibleName("Simpan struk sebagai file teks");
        btnSimpanTxt.setToolTipText("Simpan salinan struk dalam format .txt (UTF-8)");
        btnSimpanTxt.addActionListener(e -> simpanTeks());

        RoundedButton btnTutup = new RoundedButton(
                "Tutup", Theme.SURFACE_WHITE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 14);
        btnTutup.setPreferredSize(new Dimension(96, 36));
        btnTutup.getAccessibleContext().setAccessibleName("Tutup dialog struk");
        btnTutup.setToolTipText("Tutup jendela (Esc)");
        btnTutup.addActionListener(e -> dispose());

        actionBar.add(btnCetak);
        actionBar.add(btnSimpanTxt);
        actionBar.add(btnTutup);
        root.add(actionBar, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        setLocationRelativeTo(owner);
    }

    private void cetakStruk() {
        try {
            previewPane.print(null, null, true, null, null, true);
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal mencetak struk: " + ex.getMessage(),
                    "Kesalahan Cetak",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void simpanTeks() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Struk Transaksi");
        chooser.setFileFilter(new FileNameExtensionFilter("File Teks (*.txt)", "txt"));
        String cleanId = safeValue(transaksi.getIdTransaksi()).replaceAll("[^A-Za-z0-9_-]", "_");
        chooser.setSelectedFile(new File("struk_" + cleanId + ".txt"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".txt")) {
            file = new File(file.getParentFile(), file.getName() + ".txt");
        }
        if (file.exists()) {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "File " + file.getName() + " sudah ada. Timpa file ini?",
                    "Konfirmasi Timpa File",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            String content = buildPlainTextReceipt(transaksi, namaStaf, keteranganTarif, hargaPerMalam);
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(
                    this,
                    "Struk berhasil disimpan ke:\n" + file.getAbsolutePath(),
                    "Simpan Berhasil",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal menyimpan file struk: " + ex.getMessage(),
                    "Kesalahan Simpan",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    public static String buildHtmlReceipt(Transaksi trx, String namaStaf, String keteranganTarif, long hargaPerMalam) {
        if (trx == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh null.");
        }
        String idTrx = Theme.escapeHtml(safeValue(trx.getIdTransaksi()));
        String status = Theme.escapeHtml(safeValue(trx.getStatus()));
        String staf = Theme.escapeHtml(safeValue(namaStaf));
        String checkIn = Theme.escapeHtml(safeValue(trx.getWaktuCheckInFormatted()));
        String checkOut = Theme.escapeHtml(safeValue(trx.getWaktuCheckOutFormatted()));
        String namaTamu = Theme.escapeHtml(safeValue(trx.getNamaTamu()));
        String noHp = Theme.escapeHtml(safeValue(trx.getNoHpTamu()));
        String noId = Theme.escapeHtml(safeValue(trx.getNoIdentitasTamu()));
        String kamar = Theme.escapeHtml(safeValue(trx.getNomorKamar()) + " - " + safeValue(trx.getTipeKamar()));
        long effectiveRate = hargaPerMalam > 0 ? hargaPerMalam : trx.getHargaPerMalamSnapshot();
        String tarifMalam = Theme.escapeHtml(formatTarifPerMalam(effectiveRate));
        String lamaInap = Theme.escapeHtml(trx.getLamaInap() + " malam");
        String ketTarif = Theme.escapeHtml(isBlank(keteranganTarif) ? "Tarif standar" : keteranganTarif.trim());
        String total = Theme.escapeHtml(Theme.formatRupiah(trx.getTotalBayar()));
        String statusColor = safeValue(trx.getStatus()).toLowerCase().startsWith("selesai") ? "#1F563A" : "#854D0E";

        return "<html><body style='margin:0;padding:2px;background-color:#FAF7F4;font-family:Segoe UI,Sans-Serif;color:#3E2416;font-size:10pt;'>"
                + "<table width='100%' cellpadding='6' cellspacing='0' style='background-color:#7E563F;color:#FFFFFF;'>"
                + "<tr><td align='center'>"
                + "<div style='font-size:14pt;font-weight:bold;letter-spacing:2px;color:#FFFFFF;'>HOTEL NUSANTARA</div>"
                + "<div style='font-size:9.5pt;color:#FAF5F0;margin-top:1px;'>Bukti Transaksi Inap</div>"
                + "</td></tr></table>"

                + "<table width='100%' cellpadding='2' cellspacing='0' style='margin-top:6px;'>"
                + "<tr><td colspan='2' style='font-size:9.5pt;font-weight:bold;color:#5A3F2E;border-bottom:1px solid #BFAEA0;padding-bottom:2px;'>INFORMASI TRANSAKSI</td></tr>"
                + htmlRow("ID Transaksi", "<b>" + idTrx + "</b>")
                + htmlRow("Status", "<b style='color:" + statusColor + ";'>" + status + "</b>")
                + htmlRow("Staf Bertugas", staf)
                + htmlRow("Waktu Check-In", checkIn)
                + htmlRow("Waktu Check-Out", checkOut)
                + "</table>"

                + "<table width='100%' cellpadding='2' cellspacing='0' style='margin-top:6px;'>"
                + "<tr><td colspan='2' style='font-size:9.5pt;font-weight:bold;color:#5A3F2E;border-bottom:1px solid #BFAEA0;padding-bottom:2px;'>DATA TAMU DAN KAMAR</td></tr>"
                + htmlRow("Nama Tamu", "<b>" + namaTamu + "</b>")
                + htmlRow("No. HP", noHp)
                + htmlRow("No. Identitas", noId)
                + htmlRow("Kamar", kamar)
                + htmlRow("Tarif / Malam", tarifMalam)
                + "</table>"

                + "<table width='100%' cellpadding='2' cellspacing='0' style='margin-top:6px;'>"
                + "<tr><td colspan='2' style='font-size:9.5pt;font-weight:bold;color:#5A3F2E;border-bottom:1px solid #BFAEA0;padding-bottom:2px;'>RINCIAN TAGIHAN</td></tr>"
                + htmlRow("Lama Inap", lamaInap)
                + htmlRow("Keterangan Tarif", ketTarif)
                + "</table>"

                + "<table width='100%' cellpadding='8' cellspacing='0' style='margin-top:8px;background-color:#DBD5D0;border:1px solid #BFAEA0;'>"
                + "<tr>"
                + "<td style='font-size:10.5pt;font-weight:bold;color:#3E2416;'>TOTAL BAYAR</td>"
                + "<td align='right' style='font-size:13.5pt;font-weight:bold;color:#3E2416;'>" + total + "</td>"
                + "</tr></table>"

                + "<div style='margin-top:8px;text-align:center;font-size:9pt;color:#5A3F2E;'>"
                + "Terima kasih telah menginap di Hotel Nusantara.<br/>Simpan bukti ini sebagai referensi transaksi Anda."
                + "</div>"
                + "</body></html>";
    }

    public static String buildPlainTextReceipt(Transaksi trx, String namaStaf, String keteranganTarif, long hargaPerMalam) {
        if (trx == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh null.");
        }
        String line = "================================================";
        String sep = "------------------------------------------------";
        StringBuilder sb = new StringBuilder();
        sb.append(line).append('\n');
        sb.append("                HOTEL NUSANTARA                 \n");
        sb.append("              Bukti Transaksi Inap              \n");
        sb.append(line).append('\n');
        sb.append(textRow("ID Transaksi", safeValue(trx.getIdTransaksi())));
        sb.append(textRow("Status", safeValue(trx.getStatus())));
        sb.append(textRow("Staf Bertugas", safeValue(namaStaf)));
        sb.append(textRow("Waktu Check-In", safeValue(trx.getWaktuCheckInFormatted())));
        sb.append(textRow("Waktu Check-Out", safeValue(trx.getWaktuCheckOutFormatted())));
        sb.append(sep).append('\n');
        sb.append(textRow("Nama Tamu", safeValue(trx.getNamaTamu())));
        sb.append(textRow("No. HP", safeValue(trx.getNoHpTamu())));
        sb.append(textRow("No. Identitas", safeValue(trx.getNoIdentitasTamu())));
        sb.append(textRow("Kamar", safeValue(trx.getNomorKamar()) + " - " + safeValue(trx.getTipeKamar())));
        long effectiveRate = hargaPerMalam > 0 ? hargaPerMalam : trx.getHargaPerMalamSnapshot();
        sb.append(textRow("Tarif / Malam", formatTarifPerMalam(effectiveRate)));
        sb.append(sep).append('\n');
        sb.append(textRow("Lama Inap", trx.getLamaInap() + " malam"));
        sb.append(textRow("Keterangan Tarif", isBlank(keteranganTarif) ? "Tarif standar" : keteranganTarif.trim()));
        sb.append(sep).append('\n');
        sb.append(textRow("TOTAL BAYAR", Theme.formatRupiah(trx.getTotalBayar())));
        sb.append(line).append('\n');
        sb.append("Terima kasih telah menginap di Hotel Nusantara.\n");
        return sb.toString();
    }

    private static String htmlRow(String label, String valueHtml) {
        return "<tr>"
                + "<td width='40%' style='font-size:9.5pt;color:#5A3F2E;vertical-align:top;'>" + Theme.escapeHtml(label) + "</td>"
                + "<td width='60%' align='right' style='font-size:9.5pt;color:#3E2416;vertical-align:top;'>" + valueHtml + "</td>"
                + "</tr>";
    }

    private static String textRow(String label, String value) {
        return String.format("%-18s: %s%n", label, value);
    }

    private static String formatTarifPerMalam(long hargaPerMalam) {
        return hargaPerMalam > 0 ? Theme.formatRupiah(hargaPerMalam) : "-";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String safeValue(String s) {
        return isBlank(s) ? "-" : s.trim();
    }
}
