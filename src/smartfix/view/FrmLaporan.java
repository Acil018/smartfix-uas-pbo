package smartfix.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.model.Admin;
import smartfix.model.Pengguna;
import smartfix.model.StatusServis;
import smartfix.model.Teknisi;
import smartfix.model.TiketServis;
import smartfix.service.LayananServis;

/**
 * UC-13 Laporan Servis (khusus Admin). Menampilkan tiket yang masuk pada suatu periode, bisa disaring per
 * teknisi, beserta ringkasan jumlah, pendapatan, dan beban per teknisi. Hasil dapat diekspor ke CSV.
 * Form hanya memanggil LayananServis.
 */
public class FrmLaporan extends JFrame {

    private final LayananServis layanan = new LayananServis();

    private final JTextField txtDari = new JTextField(LocalDate.now().minusDays(30).toString(), 10);
    private final JTextField txtSampai = new JTextField(LocalDate.now().toString(), 10);
    private final JComboBox<String> cmbTeknisi = new JComboBox<>();
    private final DefaultTableModel mdlLaporan = UiUtil.modelTabel("No. Tiket", "Tanggal Masuk", "Pelanggan",
            "Perangkat", "Teknisi", "Status", "Total Biaya", "Pembayaran");
    private final JTable tblLaporan = UiUtil.tabel(mdlLaporan);
    private final JLabel lblJumlah = new JLabel(" ");
    private final JLabel lblPendapatan = new JLabel(" ");
    private final JLabel lblPerStatus = new JLabel(" ");
    private final JLabel lblPerTeknisi = new JLabel(" ");

    private List<Teknisi> teknisi = new ArrayList<>();
    private List<TiketServis> hasil = new ArrayList<>();

    public FrmLaporan(Pengguna pengguna) {
        if (!(pengguna instanceof Admin)) {
            throw new IllegalArgumentException("Laporan hanya dapat dibuka oleh Admin");
        }
        UiUtil.siapkan(this, "Laporan Servis", 1240, 700);
        bangun();
        UiUtil.aman(this, () -> {
            teknisi = layanan.daftarTeknisi();
            cmbTeknisi.addItem("Semua teknisi");
            for (Teknisi t : teknisi) {
                cmbTeknisi.addItem(t.getNama() + " (" + t.getId() + ")");
            }
        });
        tampilkan();
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(UiUtil.header("Laporan Servis", "Tiket berdasarkan tanggal masuk, bisa disaring per teknisi"),
                BorderLayout.NORTH);

        JButton btnTampil = UiUtil.tombolUtama("Tampilkan");
        JButton btnCsv = UiUtil.tombol("Ekspor CSV");
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filter.setOpaque(false);
        filter.add(new JLabel("Dari (yyyy-MM-dd)"));
        filter.add(txtDari);
        filter.add(new JLabel("Sampai"));
        filter.add(txtSampai);
        filter.add(new JLabel("Teknisi"));
        filter.add(cmbTeknisi);
        filter.add(btnTampil);
        filter.add(btnCsv);

        JPanel bagTabel = UiUtil.bagian("Hasil Laporan");
        bagTabel.setLayout(new BorderLayout());
        UiUtil.lebarKolom(tblLaporan, 120, 120, 130, 200, 100, 150, 100, 130);
        bagTabel.add(UiUtil.gulir(tblLaporan), BorderLayout.CENTER);

        JPanel bagRingkasan = UiUtil.bagian("Ringkasan");
        bagRingkasan.setLayout(new java.awt.GridLayout(4, 1, 0, 2));
        bagRingkasan.add(lblJumlah);
        bagRingkasan.add(lblPendapatan);
        bagRingkasan.add(lblPerStatus);
        bagRingkasan.add(lblPerTeknisi);

        JPanel isi = new JPanel(new BorderLayout(0, 10));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        isi.add(filter, BorderLayout.NORTH);
        isi.add(bagTabel, BorderLayout.CENTER);
        isi.add(bagRingkasan, BorderLayout.SOUTH);
        add(isi, BorderLayout.CENTER);

        btnTampil.addActionListener(e -> tampilkan());
        btnCsv.addActionListener(e -> ekspor());
    }

    private LocalDate baca(JTextField f, String nama) {
        try {
            return LocalDate.parse(f.getText().trim());
        } catch (DateTimeParseException ex) {
            throw new DataTidakValidException("Tanggal " + nama + " harus berformat yyyy-MM-dd, misalnya "
                    + LocalDate.now());
        }
    }

    private void tampilkan() {
        UiUtil.aman(this, () -> {
            LocalDate dari = baca(txtDari, "awal");
            LocalDate sampai = baca(txtSampai, "akhir");
            int idx = cmbTeknisi.getSelectedIndex();
            String idTeknisi = idx > 0 && idx - 1 < teknisi.size() ? teknisi.get(idx - 1).getId() : null;
            hasil = layanan.laporan(dari, sampai, idTeknisi);

            mdlLaporan.setRowCount(0);
            double pendapatan = 0;
            Map<StatusServis, Integer> perStatus = new LinkedHashMap<>();
            Map<String, Integer> perTeknisi = new LinkedHashMap<>();
            for (TiketServis t : hasil) {
                String bayar = t.isSudahBayar() ? "Lunas (" + t.getMetodeBayar() + ")"
                        : t.getTotalBiaya() == 0 ? "-" : "Belum bayar";
                mdlLaporan.addRow(new Object[]{t.getNoTiket(), UiUtil.waktu(t.getTglMasuk()),
                    t.getPerangkat().getPemilik().getNama(), t.getPerangkat().toString(),
                    t.getTeknisi() == null ? "-" : t.getTeknisi().getNama(), UiUtil.teksStatus(t.getStatus()),
                    LayananServis.rupiah(t.getTotalBiaya()), bayar});
                if (t.isSudahBayar()) {
                    pendapatan += t.getTotalBiaya();
                }
                perStatus.merge(t.getStatus(), 1, Integer::sum);
                perTeknisi.merge(t.getTeknisi() == null ? "Belum ditugaskan" : t.getTeknisi().getNama(), 1,
                        Integer::sum);
            }
            lblJumlah.setText("Jumlah tiket: " + hasil.size() + " (" + dari + " s.d. " + sampai + ")");
            lblPendapatan.setText("Pendapatan (tiket sudah dibayar): " + LayananServis.rupiah(pendapatan));
            lblPerStatus.setText("Per status: " + gabung(perStatus));
            lblPerTeknisi.setText("Per teknisi: " + gabung(perTeknisi));
        });
    }

    private static <K> String gabung(Map<K, Integer> peta) {
        if (peta.isEmpty()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<K, Integer> e : peta.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            K k = e.getKey();
            sb.append(k instanceof Enum<?> en ? UiUtil.teksStatus(en) : String.valueOf(k)).append(' ')
                    .append(e.getValue());
        }
        return sb.toString();
    }

    private static String csv(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void ekspor() {
        if (hasil.isEmpty()) {
            UiUtil.peringatan(this, "Tidak ada data laporan untuk diekspor");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("laporan-servis.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        UiUtil.aman(this, () -> {
            StringBuilder sb = new StringBuilder("﻿");
            for (int k = 0; k < mdlLaporan.getColumnCount(); k++) {
                sb.append(k == 0 ? "" : ",").append(csv(mdlLaporan.getColumnName(k)));
            }
            sb.append("\r\n");
            for (int r = 0; r < mdlLaporan.getRowCount(); r++) {
                for (int k = 0; k < mdlLaporan.getColumnCount(); k++) {
                    sb.append(k == 0 ? "" : ",").append(csv(String.valueOf(mdlLaporan.getValueAt(r, k))));
                }
                sb.append("\r\n");
            }
            try {
                Files.writeString(fc.getSelectedFile().toPath(), sb.toString(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new DataTidakValidException("Gagal menyimpan file: " + ex.getMessage());
            }
            UiUtil.info(this, "Laporan disimpan ke " + fc.getSelectedFile().getAbsolutePath());
        });
    }
}
