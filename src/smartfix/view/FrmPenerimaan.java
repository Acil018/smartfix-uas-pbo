package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.model.Admin;
import smartfix.model.KategoriPerangkat;
import smartfix.model.Pelanggan;
import smartfix.model.Pengguna;
import smartfix.model.Perangkat;
import smartfix.model.TiketServis;
import smartfix.service.LayananServis;

/**
 * UC-03 Catat Penerimaan Perangkat (khusus Admin). Alur: cari atau tambah pelanggan (include UC-02),
 * pilih perangkat tersimpan atau isi perangkat baru, isi keluhan, lalu Simpan untuk membuat tiket.
 */
public class FrmPenerimaan extends JFrame {

    private static final String PERANGKAT_BARU = "(Perangkat baru)";

    private final LayananServis layanan = new LayananServis();
    private final Admin admin;

    private final JTextField txtCari = new JTextField(14);
    private final DefaultTableModel modelPelanggan = UiUtil.modelTabel("ID", "Nama", "No. HP", "Alamat");
    private final JTable tblPelanggan = UiUtil.tabel(modelPelanggan);
    private final JLabel lblPelanggan = new JLabel("Belum ada pelanggan dipilih");

    private final JComboBox<String> cmbPerangkat = new JComboBox<>();
    private final JComboBox<KategoriPerangkat> cmbKategori = new JComboBox<>(KategoriPerangkat.values());
    private final JTextField txtMerek = new JTextField();
    private final JTextField txtModel = new JTextField();
    private final JTextField txtSeri = new JTextField();
    private final JTextArea areaKeluhan = new JTextArea(4, 20);

    private final DefaultTableModel modelHariIni = UiUtil.modelTabel("No. Tiket", "Pelanggan", "Perangkat", "Status", "Masuk");

    private List<Pelanggan> hasilCari = new ArrayList<>();
    private List<Perangkat> perangkatPelanggan = new ArrayList<>();
    private Pelanggan terpilih;
    private boolean sedangMengisi;

    public FrmPenerimaan(Pengguna pengguna) {
        if (!(pengguna instanceof Admin a)) {
            throw new IllegalArgumentException("Penerimaan Perangkat hanya dapat dibuka oleh Admin");
        }
        this.admin = a;
        UiUtil.siapkan(this, "Penerimaan Perangkat", 1100, 740);
        bangun();
        cariPelanggan();
        muatHariIni();
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(UiUtil.header("Penerimaan Perangkat", "Catat perangkat dan keluhan pelanggan, sistem membuat nomor tiket"),
                BorderLayout.NORTH);

        JPanel atas = new JPanel(new GridLayout(1, 2, 12, 0));
        atas.setOpaque(false);
        atas.add(buatPanelPelanggan());
        atas.add(buatPanelPerangkat());

        JPanel bagianHariIni = UiUtil.bagian("Tiket Masuk Hari Ini");
        bagianHariIni.setLayout(new BorderLayout());
        JTable tabelHariIni = UiUtil.tabel(modelHariIni);
        UiUtil.lebarKolom(tabelHariIni, 130, 170, 280, 170, 140);
        bagianHariIni.add(UiUtil.gulir(tabelHariIni), BorderLayout.CENTER);
        bagianHariIni.setPreferredSize(new Dimension(100, 200));

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        isi.add(atas, BorderLayout.CENTER);
        isi.add(bagianHariIni, BorderLayout.SOUTH);
        add(isi, BorderLayout.CENTER);
    }

    private JPanel buatPanelPelanggan() {
        JPanel p = UiUtil.bagian("1. Pelanggan");
        p.setLayout(new BorderLayout(0, 8));

        JPanel cari = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        cari.setOpaque(false);
        cari.add(new JLabel("Cari"));
        cari.add(txtCari);
        JButton btnCari = UiUtil.tombol("Cari");
        JButton btnBaru = UiUtil.tombol("Pelanggan Baru...");
        cari.add(btnCari);
        cari.add(btnBaru);
        p.add(cari, BorderLayout.NORTH);

        UiUtil.lebarKolom(tblPelanggan, 60, 130, 110, 200);
        p.add(UiUtil.gulir(tblPelanggan), BorderLayout.CENTER);
        lblPelanggan.setForeground(UiUtil.ABU_TEKS);
        p.add(lblPelanggan, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> cariPelanggan());
        txtCari.addActionListener(e -> cariPelanggan());
        btnBaru.addActionListener(e -> tambahPelangganBaru());
        tblPelanggan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pelangganDipilih();
            }
        });
        return p;
    }

    private JPanel buatPanelPerangkat() {
        JPanel p = UiUtil.bagian("2. Perangkat dan Keluhan");
        p.setLayout(new BorderLayout(0, 8));

        JPanel form = UiUtil.panelBeralur();
        cmbPerangkat.setModel(new DefaultComboBoxModel<>(new String[]{PERANGKAT_BARU}));
        UiUtil.baris(form, 0, "Perangkat", cmbPerangkat);
        UiUtil.baris(form, 1, "Kategori", cmbKategori);
        UiUtil.baris(form, 2, "Merek", txtMerek);
        UiUtil.baris(form, 3, "Model", txtModel);
        UiUtil.baris(form, 4, "Nomor seri", txtSeri);

        areaKeluhan.setLineWrap(true);
        areaKeluhan.setWrapStyleWord(true);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 5;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(8, 4, 4, 4);
        form.add(new JLabel("Keluhan"), c);
        c.gridx = 1;
        c.weightx = 1;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        form.add(UiUtil.gulir(areaKeluhan), c);
        p.add(form, BorderLayout.CENTER);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tombol.setOpaque(false);
        JButton btnReset = UiUtil.tombol("Reset");
        JButton btnSimpan = UiUtil.tombolUtama("Simpan dan Buat Tiket");
        tombol.add(btnReset);
        tombol.add(btnSimpan);
        p.add(tombol, BorderLayout.SOUTH);

        cmbPerangkat.addActionListener(e -> {
            if (!sedangMengisi) {
                perangkatDipilih();
            }
        });
        btnReset.addActionListener(e -> resetIsian());
        btnSimpan.addActionListener(e -> simpan());
        return p;
    }

    // Pelanggan

    private void cariPelanggan() {
        UiUtil.aman(this, () -> {
            hasilCari = layanan.cariPelanggan(txtCari.getText());
            modelPelanggan.setRowCount(0);
            for (Pelanggan p : hasilCari) {
                modelPelanggan.addRow(new Object[]{p.getId(), p.getNama(), p.getNoHp(), p.getAlamat()});
            }
        });
    }

    private void pelangganDipilih() {
        int baris = tblPelanggan.getSelectedRow();
        if (baris < 0 || baris >= hasilCari.size()) {
            return;
        }
        terpilih = hasilCari.get(baris);
        lblPelanggan.setText("Terpilih: " + terpilih.getNama() + " (" + terpilih.getNoHp() + ")");
        UiUtil.aman(this, () -> {
            perangkatPelanggan = layanan.daftarPerangkat(terpilih);
            isiComboPerangkat();
        });
    }

    /** Dialog kecil untuk menambah pelanggan baru (include UC-02), lalu langsung memilihnya. */
    private void tambahPelangganBaru() {
        JTextField nama = new JTextField(22);
        JTextField noHp = new JTextField(22);
        JTextField alamat = new JTextField(22);
        JPanel form = UiUtil.panelBeralur();
        UiUtil.baris(form, 0, "Nama", nama);
        UiUtil.baris(form, 1, "No. HP (10-13 digit)", noHp);
        UiUtil.baris(form, 2, "Alamat", alamat);
        int pilihan = JOptionPane.showConfirmDialog(this, form, "Pelanggan Baru",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) {
            return;
        }
        UiUtil.aman(this, () -> {
            Pelanggan baru = layanan.tambahPelanggan(nama.getText().trim(), noHp.getText().trim(), alamat.getText().trim());
            txtCari.setText(baru.getNama());
            cariPelanggan();
            for (int i = 0; i < hasilCari.size(); i++) {
                if (hasilCari.get(i).getId().equals(baru.getId())) {
                    tblPelanggan.setRowSelectionInterval(i, i);
                    break;
                }
            }
        });
    }

    // Perangkat

    private void isiComboPerangkat() {
        sedangMengisi = true;
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement(PERANGKAT_BARU);
        for (Perangkat p : perangkatPelanggan) {
            String seri = p.getNomorSeri() == null || p.getNomorSeri().isBlank() ? "" : " [" + p.getNomorSeri() + "]";
            model.addElement(p + seri);
        }
        cmbPerangkat.setModel(model);
        sedangMengisi = false;
        aturInputPerangkatBaru(true);
    }

    private void perangkatDipilih() {
        int indeks = cmbPerangkat.getSelectedIndex();
        if (indeks <= 0) {
            aturInputPerangkatBaru(true);
            return;
        }
        Perangkat p = perangkatPelanggan.get(indeks - 1);
        cmbKategori.setSelectedItem(p.getKategori());
        txtMerek.setText(p.getMerek());
        txtModel.setText(p.getModel());
        txtSeri.setText(p.getNomorSeri() == null ? "" : p.getNomorSeri());
        aturInputPerangkatBaru(false);
    }

    /** Isian perangkat hanya bisa diubah untuk perangkat baru; perangkat tersimpan dipakai apa adanya. */
    private void aturInputPerangkatBaru(boolean baru) {
        if (baru) {
            txtMerek.setText("");
            txtModel.setText("");
            txtSeri.setText("");
        }
        cmbKategori.setEnabled(baru);
        txtMerek.setEnabled(baru);
        txtModel.setEnabled(baru);
        txtSeri.setEnabled(baru);
    }

    private void resetIsian() {
        if (cmbPerangkat.getItemCount() > 0) {
            cmbPerangkat.setSelectedIndex(0);
        }
        aturInputPerangkatBaru(true);
        areaKeluhan.setText("");
    }

    // Simpan

    private void simpan() {
        UiUtil.aman(this, () -> {
            if (terpilih == null) {
                throw new DataTidakValidException("Pilih atau tambahkan pelanggan terlebih dahulu");
            }
            int indeks = cmbPerangkat.getSelectedIndex();
            Perangkat perangkat;
            if (indeks > 0) {
                perangkat = perangkatPelanggan.get(indeks - 1);
            } else {
                String seri = txtSeri.getText().trim();
                perangkat = Perangkat.buat((KategoriPerangkat) cmbKategori.getSelectedItem(),
                        txtMerek.getText().trim(), txtModel.getText().trim(), seri.isEmpty() ? null : seri, terpilih);
            }
            TiketServis tiket = layanan.buatTiket(admin, perangkat, areaKeluhan.getText().trim());
            UiUtil.info(this, "Tiket berhasil dibuat.\n\nNomor tiket : " + tiket.getNoTiket()
                    + "\nStatus      : " + UiUtil.teksStatus(tiket.getStatus()));
            areaKeluhan.setText("");
            perangkatPelanggan = layanan.daftarPerangkat(terpilih);
            isiComboPerangkat();
            muatHariIni();
        });
    }

    private void muatHariIni() {
        UiUtil.aman(this, () -> {
            modelHariIni.setRowCount(0);
            for (TiketServis t : layanan.laporan(LocalDate.now(), LocalDate.now(), null)) {
                modelHariIni.addRow(new Object[]{t.getNoTiket(), t.getPerangkat().getPemilik().getNama(),
                    t.getPerangkat().toString(), UiUtil.teksStatus(t.getStatus()), UiUtil.waktu(t.getTglMasuk())});
            }
        });
    }
}
