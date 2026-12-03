package smartfix.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.model.Admin;
import smartfix.model.Garansi;
import smartfix.model.Pengguna;
import smartfix.model.TiketServis;
import smartfix.service.LayananServis;

/**
 * UC-12 Klaim Garansi (khusus Admin). Admin memilih tiket yang punya garansi lalu memproses klaim (BR-09):
 * di luar masa garansi atau sudah pernah diklaim ditolak; kerusakan sama menghasilkan tiket klaim berbiaya Rp0;
 * kerusakan berbeda menghasilkan tiket servis baru berbayar. Tanggal klaim boleh diubah untuk simulasi
 * (misalnya mendemokan garansi yang sudah berakhir). Form hanya memanggil LayananServis.
 */
public class FrmGaransi extends JFrame {

    private final LayananServis layanan = new LayananServis();
    private final Admin admin;

    private final JTextField txtCari = new JTextField(18);
    private final DefaultTableModel mdlGaransi = UiUtil.modelTabel("No. Tiket", "Pelanggan", "Perangkat",
            "Selesai", "Garansi Berakhir", "Status Garansi", "Sisa Hari");
    private final JTable tblGaransi = UiUtil.tabel(mdlGaransi);
    private final JTextArea txtKeluhan = new JTextArea(3, 30);
    private final JCheckBox chkSama = new JCheckBox("Kerusakan sama dengan perbaikan sebelumnya", true);
    private final JTextField txtTanggal = new JTextField(LocalDate.now().toString(), 10);
    private final JLabel lblHasil = new JLabel(" ");

    private List<TiketServis> daftar = new ArrayList<>();

    public FrmGaransi(Pengguna pengguna) {
        if (!(pengguna instanceof Admin a)) {
            throw new IllegalArgumentException("Klaim Garansi hanya dapat dibuka oleh Admin");
        }
        this.admin = a;
        UiUtil.siapkan(this, "Klaim Garansi", 1100, 660);
        bangun();
        muat();
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(UiUtil.header("Klaim Garansi", "Garansi dibuat otomatis saat perbaikan selesai: smartphone 30, laptop 60, televisi 90 hari"),
                BorderLayout.NORTH);

        JButton btnCari = UiUtil.tombol("Cari");
        JButton btnSegarkan = UiUtil.tombol("Tampilkan Semua");
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filter.setOpaque(false);
        filter.add(new JLabel("Cari (no. tiket atau pelanggan)"));
        filter.add(txtCari);
        filter.add(btnCari);
        filter.add(btnSegarkan);

        JPanel bagTabel = UiUtil.bagian("Tiket Bergaransi");
        bagTabel.setLayout(new BorderLayout());
        UiUtil.lebarKolom(tblGaransi, 120, 130, 200, 120, 120, 110, 70);
        bagTabel.add(UiUtil.gulir(tblGaransi), BorderLayout.CENTER);

        JPanel bagKlaim = UiUtil.bagian("Data Klaim");
        bagKlaim.setLayout(new java.awt.GridBagLayout());
        txtKeluhan.setLineWrap(true);
        txtKeluhan.setWrapStyleWord(true);
        UiUtil.baris(bagKlaim, 0, "Keluhan baru", UiUtil.gulir(txtKeluhan));
        UiUtil.baris(bagKlaim, 1, "", chkSama);
        UiUtil.baris(bagKlaim, 2, "Tanggal klaim (yyyy-MM-dd)", txtTanggal);
        JButton btnKlaim = UiUtil.tombolUtama("Proses Klaim");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tombol.setOpaque(false);
        tombol.add(btnKlaim);
        UiUtil.baris(bagKlaim, 3, "", tombol);

        lblHasil.setForeground(UiUtil.ABU_TEKS);
        JPanel bawah = new JPanel(new BorderLayout(0, 6));
        bawah.setOpaque(false);
        bawah.add(bagKlaim, BorderLayout.CENTER);
        bawah.add(lblHasil, BorderLayout.SOUTH);

        JPanel isi = new JPanel(new BorderLayout(0, 10));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        isi.add(filter, BorderLayout.NORTH);
        isi.add(bagTabel, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);
        add(isi, BorderLayout.CENTER);

        btnCari.addActionListener(e -> muat());
        txtCari.addActionListener(e -> muat());
        btnSegarkan.addActionListener(e -> {
            txtCari.setText("");
            muat();
        });
        btnKlaim.addActionListener(e -> proses());
    }

    private void muat() {
        UiUtil.aman(this, () -> {
            layanan.perbaruiGaransiKedaluwarsa();
            String kata = txtCari.getText().trim();
            List<TiketServis> sumber = kata.isEmpty() ? layanan.daftarTiket(null) : layanan.cariTiket(kata);
            daftar = new ArrayList<>();
            mdlGaransi.setRowCount(0);
            LocalDate hariIni = LocalDate.now();
            for (TiketServis t : sumber) {
                Garansi g = t.getGaransi();
                if (g == null) {
                    continue;
                }
                daftar.add(t);
                long sisa = ChronoUnit.DAYS.between(hariIni, g.getTglBerakhir());
                mdlGaransi.addRow(new Object[]{t.getNoTiket(), t.getPerangkat().getPemilik().getNama(),
                    t.getPerangkat().toString(), g.getTglMulai(), g.getTglBerakhir(), g.getStatus(),
                    sisa < 0 ? "-" : String.valueOf(sisa)});
            }
        });
    }

    private LocalDate tanggalKlaim() {
        try {
            return LocalDate.parse(txtTanggal.getText().trim());
        } catch (DateTimeParseException ex) {
            throw new DataTidakValidException("Tanggal klaim harus berformat yyyy-MM-dd, misalnya "
                    + LocalDate.now());
        }
    }

    private void proses() {
        UiUtil.aman(this, () -> {
            int b = tblGaransi.getSelectedRow();
            if (b < 0 || b >= daftar.size()) {
                throw new DataTidakValidException("Pilih tiket bergaransi di tabel terlebih dahulu");
            }
            String keluhan = txtKeluhan.getText().trim();
            if (keluhan.isEmpty()) {
                throw new DataTidakValidException("Keluhan baru wajib diisi");
            }
            TiketServis asal = daftar.get(b);
            boolean sama = chkSama.isSelected();
            TiketServis baru = layanan.klaimGaransi(admin, asal, keluhan, sama, tanggalKlaim());
            String jenis = baru.isKlaimGaransi()
                    ? "Klaim diterima, tiket klaim berbiaya Rp0"
                    : "Kerusakan berbeda, dibuat tiket servis baru yang berbayar";
            lblHasil.setText(jenis + ": " + baru.getNoTiket() + ". Lanjutkan ke menu Penugasan Teknisi.");
            UiUtil.info(this, jenis + ".\nNomor tiket baru: " + baru.getNoTiket()
                    + "\nStatus: " + UiUtil.teksStatus(baru.getStatus()));
            txtKeluhan.setText("");
            muat();
        });
    }
}
