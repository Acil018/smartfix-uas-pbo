package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.StokTidakCukupException;
import smartfix.model.Admin;
import smartfix.model.Garansi;
import smartfix.model.Pengguna;
import smartfix.model.StatusServis;
import smartfix.model.Teknisi;
import smartfix.model.TiketServis;
import smartfix.service.LayananServis;

/**
 * UC-08 dan UC-10 Status Perbaikan (Admin dan Teknisi).
 * Admin melihat semua tiket, mencatat persetujuan pelanggan atas estimasi (stok berkurang dan status menjadi
 * DIPERBAIKI) atau pembatalan. Teknisi melihat tiket aktif miliknya dan menandai perbaikan selesai
 * (status SELESAI dan garansi dibuat). Form hanya memanggil LayananServis.
 */
public class FrmStatusPerbaikan extends JFrame {

    private static final String SEMUA = "Semua status";

    private final LayananServis layanan = new LayananServis();
    private final Pengguna pengguna;
    private final boolean admin;

    private final JComboBox<String> cmbStatus = new JComboBox<>();
    private final JTextField txtCari = new JTextField(18);
    private final DefaultTableModel mdlTiket =
            UiUtil.modelTabel("No. Tiket", "Pelanggan", "Perangkat", "Teknisi", "Status", "Total", "Masuk");
    private final JTable tblTiket = UiUtil.tabel(mdlTiket);
    private final JTextArea txtRincian = new JTextArea();
    private final JLabel lblHasil = new JLabel(" ");
    private final JButton btnSetujui = UiUtil.tombolUtama("Setujui Estimasi");
    private final JButton btnBatalkan = UiUtil.tombol("Batalkan Tiket");
    private final JButton btnSelesai = UiUtil.tombolUtama("Tandai Selesai");

    private List<TiketServis> daftar = new ArrayList<>();
    private boolean memuat;

    public FrmStatusPerbaikan(Pengguna pengguna) {
        if (!(pengguna instanceof Admin) && !(pengguna instanceof Teknisi)) {
            throw new IllegalArgumentException("Status Perbaikan hanya untuk Admin atau Teknisi");
        }
        this.pengguna = pengguna;
        this.admin = pengguna instanceof Admin;
        UiUtil.siapkan(this, "Status Perbaikan", 1240, 680);
        bangun();
        muat(null);
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(UiUtil.header("Status Perbaikan", admin
                ? "Admin: catat persetujuan pelanggan atau batalkan tiket"
                : "Teknisi: tandai perbaikan yang sudah selesai"), BorderLayout.NORTH);

        cmbStatus.addItem(SEMUA);
        for (StatusServis s : StatusServis.values()) {
            if (admin || s.isTiketAktif()) {
                cmbStatus.addItem(UiUtil.teksStatus(s));
            }
        }
        JButton btnCari = UiUtil.tombol("Cari");
        JButton btnSegarkan = UiUtil.tombol("Segarkan");
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filter.setOpaque(false);
        filter.add(new JLabel("Status"));
        filter.add(cmbStatus);
        if (admin) {
            filter.add(new JLabel("Cari (no. tiket atau pelanggan)"));
            filter.add(txtCari);
            filter.add(btnCari);
        }
        filter.add(btnSegarkan);

        JPanel bagTabel = UiUtil.bagian("Daftar Tiket");
        bagTabel.setLayout(new BorderLayout());
        UiUtil.lebarKolom(tblTiket, 120, 130, 190, 100, 160, 100, 120);
        bagTabel.add(UiUtil.gulir(tblTiket), BorderLayout.CENTER);

        txtRincian.setEditable(false);
        txtRincian.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        txtRincian.setText("Pilih tiket untuk melihat rinciannya");
        JPanel bagRincian = UiUtil.bagian("Rincian Tiket");
        bagRincian.setLayout(new BorderLayout());
        bagRincian.add(UiUtil.gulir(txtRincian), BorderLayout.CENTER);
        bagRincian.setPreferredSize(new Dimension(430, 100));

        JPanel tengah = new JPanel(new BorderLayout(12, 0));
        tengah.setOpaque(false);
        tengah.add(bagTabel, BorderLayout.CENTER);
        tengah.add(bagRincian, BorderLayout.EAST);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tombol.setOpaque(false);
        if (admin) {
            tombol.add(btnSetujui);
            tombol.add(btnBatalkan);
        } else {
            tombol.add(btnSelesai);
        }
        JPanel bawah = new JPanel(new BorderLayout(0, 6));
        bawah.setOpaque(false);
        bawah.add(tombol, BorderLayout.NORTH);
        lblHasil.setForeground(UiUtil.ABU_TEKS);
        bawah.add(lblHasil, BorderLayout.SOUTH);

        JPanel isi = new JPanel(new BorderLayout(0, 10));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        isi.add(filter, BorderLayout.NORTH);
        isi.add(tengah, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);
        add(isi, BorderLayout.CENTER);

        tblTiket.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !memuat) {
                tampilkanRincian();
            }
        });
        cmbStatus.addActionListener(e -> {
            if (!memuat) {
                muat(null);
            }
        });
        btnCari.addActionListener(e -> muat(null));
        txtCari.addActionListener(e -> muat(null));
        btnSegarkan.addActionListener(e -> muat(nomorTerpilih()));
        btnSetujui.addActionListener(e -> setujui());
        btnBatalkan.addActionListener(e -> batalkan());
        btnSelesai.addActionListener(e -> selesai());
        aturTombol();
    }

    private StatusServis filterStatus() {
        String p = (String) cmbStatus.getSelectedItem();
        if (p == null || SEMUA.equals(p)) {
            return null;
        }
        return StatusServis.valueOf(p.replace(' ', '_'));
    }

    private String nomorTerpilih() {
        int b = tblTiket.getSelectedRow();
        return b >= 0 && b < daftar.size() ? daftar.get(b).getNoTiket() : null;
    }

    private void muat(String pilihNo) {
        UiUtil.aman(this, () -> {
            StatusServis status = filterStatus();
            List<TiketServis> sumber;
            if (admin) {
                String kata = txtCari.getText().trim();
                sumber = kata.isEmpty() ? layanan.daftarTiket(status) : layanan.cariTiket(kata);
            } else {
                sumber = layanan.daftarTiketTeknisi((Teknisi) pengguna);
            }
            memuat = true;
            try {
                daftar = new ArrayList<>();
                mdlTiket.setRowCount(0);
                for (TiketServis t : sumber) {
                    if (status != null && t.getStatus() != status) {
                        continue;
                    }
                    daftar.add(t);
                    mdlTiket.addRow(new Object[]{t.getNoTiket(), t.getPerangkat().getPemilik().getNama(),
                        t.getPerangkat().toString(), t.getTeknisi() == null ? "-" : t.getTeknisi().getNama(),
                        UiUtil.teksStatus(t.getStatus()), LayananServis.rupiah(t.getTotalBiaya()),
                        UiUtil.waktu(t.getTglMasuk())});
                }
            } finally {
                memuat = false;
            }
            for (int i = 0; i < daftar.size(); i++) {
                if (daftar.get(i).getNoTiket().equals(pilihNo)) {
                    tblTiket.setRowSelectionInterval(i, i);
                }
            }
            tampilkanRincian();
        });
    }

    private TiketServis terpilih() {
        int b = tblTiket.getSelectedRow();
        if (b < 0 || b >= daftar.size()) {
            throw new DataTidakValidException("Pilih tiket di tabel terlebih dahulu");
        }
        return daftar.get(b);
    }

    private void tampilkanRincian() {
        int b = tblTiket.getSelectedRow();
        if (b < 0 || b >= daftar.size()) {
            txtRincian.setText("Pilih tiket untuk melihat rinciannya");
        } else {
            try {
                txtRincian.setText(layanan.buatNota(daftar.get(b)));
                txtRincian.setCaretPosition(0);
            } catch (RuntimeException ex) {
                txtRincian.setText("Rincian tidak dapat ditampilkan: " + ex.getMessage());
            }
        }
        aturTombol();
    }

    private void aturTombol() {
        int b = tblTiket.getSelectedRow();
        StatusServis s = b >= 0 && b < daftar.size() ? daftar.get(b).getStatus() : null;
        btnSetujui.setEnabled(s == StatusServis.MENUNGGU_PERSETUJUAN);
        btnBatalkan.setEnabled(s != null && s.bolehKe(StatusServis.DIBATALKAN));
        btnSelesai.setEnabled(s == StatusServis.DIPERBAIKI);
    }

    private void setujui() {
        UiUtil.aman(this, () -> {
            TiketServis t = terpilih();
            if (!UiUtil.konfirmasi(this, "Pelanggan menyetujui estimasi " + LayananServis.rupiah(t.getTotalBiaya())
                    + " untuk tiket " + t.getNoTiket() + "?\nStok suku cadang akan dikurangi.")) {
                return;
            }
            try {
                layanan.setujuiEstimasi(t);
                lblHasil.setText("Tiket " + t.getNoTiket() + " disetujui. Status: " + UiUtil.teksStatus(t.getStatus())
                        + ", stok suku cadang sudah dikurangi.");
            } catch (StokTidakCukupException ex) {
                lblHasil.setText(" ");
                UiUtil.peringatan(this, ex.getMessage());
            }
            muat(t.getNoTiket());
        });
    }

    private void batalkan() {
        UiUtil.aman(this, () -> {
            TiketServis t = terpilih();
            if (!UiUtil.konfirmasi(this, "Batalkan tiket " + t.getNoTiket()
                    + "? Tiket yang dibatalkan tidak dapat dibuka lagi.")) {
                return;
            }
            layanan.batalkan(t);
            lblHasil.setText("Tiket " + t.getNoTiket() + " dibatalkan.");
            muat(t.getNoTiket());
        });
    }

    private void selesai() {
        UiUtil.aman(this, () -> {
            TiketServis t = terpilih();
            if (!UiUtil.konfirmasi(this, "Tandai perbaikan tiket " + t.getNoTiket() + " sudah selesai?")) {
                return;
            }
            Garansi g = layanan.selesaikan(t);
            if (g == null) {
                lblHasil.setText("Tiket klaim garansi " + t.getNoTiket() + " selesai (tanpa garansi baru).");
            } else {
                lblHasil.setText("Tiket " + t.getNoTiket() + " selesai. Garansi berlaku " + g.getTglMulai()
                        + " s.d. " + g.getTglBerakhir() + ".");
            }
            muat(t.getNoTiket());
        });
    }
}
