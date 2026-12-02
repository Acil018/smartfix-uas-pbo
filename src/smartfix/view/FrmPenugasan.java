package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.TeknisiPenuhException;
import smartfix.model.Admin;
import smartfix.model.Pengguna;
import smartfix.model.Teknisi;
import smartfix.model.TiketServis;
import smartfix.service.LayananServis;

/**
 * UC-05 Tugaskan Teknisi (khusus Admin). Tiket antre (DITERIMA tanpa teknisi) ditugaskan otomatis
 * berdasarkan spesialisasi dan beban terendah, atau manual ke teknisi yang dipilih (BR-04).
 */
public class FrmPenugasan extends JFrame {

    private final LayananServis layanan = new LayananServis();

    private final DefaultTableModel modelAntre =
            UiUtil.modelTabel("No. Tiket", "Pelanggan", "Perangkat", "Keluhan", "Masuk");
    private final JTable tblAntre = UiUtil.tabel(modelAntre);
    private final DefaultTableModel modelTeknisi =
            UiUtil.modelTabel("ID", "Nama", "Spesialisasi", "Beban", "Status");
    private final JTable tblTeknisi = UiUtil.tabel(modelTeknisi);
    private final JLabel lblHasil = new JLabel(" ");

    private List<TiketServis> antre = new ArrayList<>();
    private List<Teknisi> daftarTeknisi = new ArrayList<>();

    public FrmPenugasan(Pengguna pengguna) {
        if (!(pengguna instanceof Admin)) {
            throw new IllegalArgumentException("Penugasan Teknisi hanya dapat dibuka oleh Admin");
        }
        UiUtil.siapkan(this, "Penugasan Teknisi", 1240, 640);
        bangun();
        muat();
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(UiUtil.header("Penugasan Teknisi", "Tiket antre ditugaskan sesuai spesialisasi dan beban kerja (maksimal 3 tiket aktif)"),
                BorderLayout.NORTH);

        JPanel bagianAntre = UiUtil.bagian("Tiket Antre");
        bagianAntre.setLayout(new BorderLayout());
        UiUtil.lebarKolom(tblAntre, 140, 130, 210, 220, 140);
        bagianAntre.add(UiUtil.gulir(tblAntre), BorderLayout.CENTER);

        JPanel bagianTeknisi = UiUtil.bagian("Teknisi dan Beban Kerja");
        bagianTeknisi.setLayout(new BorderLayout());
        UiUtil.lebarKolom(tblTeknisi, 55, 130, 110, 60, 65);
        bagianTeknisi.add(UiUtil.gulir(tblTeknisi), BorderLayout.CENTER);
        bagianTeknisi.setPreferredSize(new Dimension(460, 100));

        JPanel tengah = new JPanel(new BorderLayout(12, 0));
        tengah.setOpaque(false);
        tengah.add(bagianAntre, BorderLayout.CENTER);
        tengah.add(bagianTeknisi, BorderLayout.EAST);

        JButton btnOtomatis = UiUtil.tombolUtama("Tugaskan Otomatis");
        JButton btnManual = UiUtil.tombol("Tugaskan ke Teknisi Terpilih");
        JButton btnSegarkan = UiUtil.tombol("Segarkan");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tombol.setOpaque(false);
        tombol.add(btnOtomatis);
        tombol.add(btnManual);
        tombol.add(btnSegarkan);

        JPanel bawah = new JPanel(new GridLayout(2, 1, 0, 6));
        bawah.setOpaque(false);
        bawah.add(tombol);
        lblHasil.setForeground(UiUtil.ABU_TEKS);
        bawah.add(lblHasil);

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        isi.add(tengah, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);
        add(isi, BorderLayout.CENTER);

        btnOtomatis.addActionListener(e -> tugaskanOtomatis());
        btnManual.addActionListener(e -> tugaskanManual());
        btnSegarkan.addActionListener(e -> muat());
    }

    private void muat() {
        UiUtil.aman(this, () -> {
            antre = layanan.daftarAntre();
            modelAntre.setRowCount(0);
            for (TiketServis t : antre) {
                modelAntre.addRow(new Object[]{t.getNoTiket(), t.getPerangkat().getPemilik().getNama(),
                    t.getPerangkat().toString(), t.getKeluhan(), UiUtil.waktu(t.getTglMasuk())});
            }
            daftarTeknisi = layanan.daftarTeknisi();
            modelTeknisi.setRowCount(0);
            for (Teknisi t : daftarTeknisi) {
                modelTeknisi.addRow(new Object[]{t.getId(), t.getNama(), t.getSpesialisasi(),
                    t.getBeban() + " / 3", t.isAktif() ? "Aktif" : "Nonaktif"});
            }
        });
    }

    private TiketServis tiketTerpilih() {
        int baris = tblAntre.getSelectedRow();
        if (baris < 0 || baris >= antre.size()) {
            throw new DataTidakValidException("Pilih tiket di tabel Tiket Antre terlebih dahulu");
        }
        return antre.get(baris);
    }

    private void tugaskanOtomatis() {
        UiUtil.aman(this, () -> {
            TiketServis tiket = tiketTerpilih();
            try {
                Teknisi t = layanan.tugaskanTeknisi(tiket);
                lblHasil.setText("Tiket " + tiket.getNoTiket() + " ditugaskan ke " + t.getNama()
                        + " (beban sekarang " + t.getBeban() + " / 3). Status: " + UiUtil.teksStatus(tiket.getStatus()));
            } catch (TeknisiPenuhException ex) {
                lblHasil.setText(" ");
                UiUtil.peringatan(this, ex.getMessage());
            }
            muat();
        });
    }

    private void tugaskanManual() {
        UiUtil.aman(this, () -> {
            TiketServis tiket = tiketTerpilih();
            int baris = tblTeknisi.getSelectedRow();
            if (baris < 0 || baris >= daftarTeknisi.size()) {
                throw new DataTidakValidException("Pilih teknisi di tabel Teknisi terlebih dahulu");
            }
            Teknisi t = layanan.tugaskanTeknisi(tiket, daftarTeknisi.get(baris));
            lblHasil.setText("Tiket " + tiket.getNoTiket() + " ditugaskan manual ke " + t.getNama()
                    + " (beban sekarang " + t.getBeban() + " / 3).");
            muat();
        });
    }
}
