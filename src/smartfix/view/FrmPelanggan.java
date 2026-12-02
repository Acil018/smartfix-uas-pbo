package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.KesalahanDatabaseException;
import smartfix.model.Admin;
import smartfix.model.Pelanggan;
import smartfix.model.Pengguna;
import smartfix.model.Perangkat;
import smartfix.service.LayananServis;

/**
 * UC-02 Kelola pelanggan. Hanya untuk Admin (NFR-03).
 * Form hanya memanggil LayananServis, tidak menyentuh DAO atau JDBC.
 */
public class FrmPelanggan extends JFrame {

    private final LayananServis layanan = new LayananServis();
    private boolean ditolak;

    /** Pelanggan yang sedang tampil di tabel, urutannya sama dengan baris tabel. */
    private List<Pelanggan> dataTampil = new ArrayList<>();
    private Pelanggan terpilih;

    private final JTextField txtId = new JTextField();
    private final JTextField txtNama = new JTextField();
    private final JTextField txtNoHp = new JTextField();
    private final JTextArea areaAlamat = new JTextArea(3, 20);
    private final JTextField txtCari = new JTextField(18);
    private final JButton btnCari = new JButton("Cari");
    private final JButton btnTampilSemua = new JButton("Tampilkan Semua");
    private final JButton btnTambah = new JButton("Tambah");
    private final JButton btnUbah = new JButton("Ubah");
    private final JButton btnBersihkan = new JButton("Bersihkan");
    private final JLabel lblJumlah = new JLabel(" ");

    private final DefaultTableModel modelPelanggan = new DefaultTableModel(
            new String[]{"ID", "Nama", "No. HP", "Alamat"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel modelPerangkat = new DefaultTableModel(
            new String[]{"Kategori", "Merek", "Model", "Nomor Seri"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblPelanggan = new JTable(modelPelanggan);
    private final JTable tblPerangkat = new JTable(modelPerangkat);

    public FrmPelanggan(Pengguna pengguna) {
        setTitle("SmartFix - Data Pelanggan");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        if (!(pengguna instanceof Admin)) {
            ditolak = true;
            JOptionPane.showMessageDialog(null, "Form Pelanggan hanya dapat diakses oleh Admin.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            dispose();
            return;
        }

        susunTampilan();
        pasangAksi();
        setUkuranDanPosisi();
        aturModeForm();
        muatSemua();
    }

    /** Form yang ditolak (bukan Admin) tidak pernah ditampilkan, walau pemanggil memanggil setVisible(true). */
    @Override
    public void setVisible(boolean tampil) {
        super.setVisible(tampil && !ditolak);
    }

    private void setUkuranDanPosisi() {
        setMinimumSize(new Dimension(820, 560));
        setSize(900, 640);
        setLocationRelativeTo(null);
    }

    // Tampilan

    private void susunTampilan() {
        JPanel isi = new JPanel(new BorderLayout(10, 10));
        isi.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel panelAtas = new JPanel(new BorderLayout(10, 0));
        panelAtas.add(susunPanelInput(), BorderLayout.CENTER);

        JPanel panelCari = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panelCari.setBorder(BorderFactory.createTitledBorder("Pencarian (nama atau nomor HP)"));
        panelCari.add(txtCari);
        panelCari.add(btnCari);
        panelCari.add(btnTampilSemua);

        JPanel bagianTengah = new JPanel(new BorderLayout(0, 8));
        bagianTengah.add(panelCari, BorderLayout.NORTH);
        tblPelanggan.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblPelanggan.setAutoCreateRowSorter(false);
        bagianTengah.add(new JScrollPane(tblPelanggan), BorderLayout.CENTER);

        JPanel panelPerangkat = new JPanel(new BorderLayout());
        panelPerangkat.setBorder(BorderFactory.createTitledBorder("Perangkat milik pelanggan terpilih"));
        panelPerangkat.add(new JScrollPane(tblPerangkat), BorderLayout.CENTER);
        panelPerangkat.setPreferredSize(new Dimension(100, 150));

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.add(panelPerangkat, BorderLayout.CENTER);
        bawah.add(lblJumlah, BorderLayout.SOUTH);

        isi.add(panelAtas, BorderLayout.NORTH);
        isi.add(bagianTengah, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);
        setContentPane(isi);
    }

    private JPanel susunPanelInput() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Data Pelanggan"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;

        txtId.setEditable(false);
        txtId.setColumns(10);
        areaAlamat.setLineWrap(true);
        areaAlamat.setWrapStyleWord(true);

        tambahBaris(p, g, 0, "ID", txtId);
        tambahBaris(p, g, 1, "Nama", txtNama);
        tambahBaris(p, g, 2, "No. HP", txtNoHp);
        g.gridy = 3;
        g.gridx = 0;
        g.fill = GridBagConstraints.NONE;
        g.weightx = 0;
        g.anchor = GridBagConstraints.NORTHWEST;
        p.add(new JLabel("Alamat"), g);
        g.gridx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        p.add(new JScrollPane(areaAlamat), g);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tombol.add(btnTambah);
        tombol.add(btnUbah);
        tombol.add(btnBersihkan);
        g.gridy = 4;
        g.gridx = 1;
        g.anchor = GridBagConstraints.WEST;
        p.add(tombol, g);
        return p;
    }

    private static void tambahBaris(JPanel p, GridBagConstraints g, int baris, String label, JTextField field) {
        g.gridy = baris;
        g.gridx = 0;
        g.fill = GridBagConstraints.NONE;
        g.weightx = 0;
        p.add(new JLabel(label), g);
        g.gridx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        p.add(field, g);
    }

    // Aksi

    private void pasangAksi() {
        btnCari.addActionListener(e -> cari());
        txtCari.addActionListener(e -> cari());
        btnTampilSemua.addActionListener(e -> {
            txtCari.setText("");
            muatSemua();
        });
        btnTambah.addActionListener(e -> tambah());
        btnUbah.addActionListener(e -> ubah());
        btnBersihkan.addActionListener(e -> bersihkan());
        tblPelanggan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pilihBaris();
            }
        });
    }

    private void muatSemua() {
        try {
            tampilkan(layanan.daftarPelanggan());
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void cari() {
        try {
            tampilkan(layanan.cariPelanggan(txtCari.getText()));
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void tambah() {
        try {
            Pelanggan baru = layanan.tambahPelanggan(
                    txtNama.getText().trim(), txtNoHp.getText().trim(), areaAlamat.getText().trim());
            JOptionPane.showMessageDialog(this, "Pelanggan " + baru.getNama() + " tersimpan dengan ID " + baru.getId() + ".",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            bersihkan();
            muatSemua();
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void ubah() {
        if (terpilih == null) {
            JOptionPane.showMessageDialog(this, "Pilih pelanggan di tabel terlebih dahulu.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            // Objek salinan dipakai agar objek di tabel tidak setengah berubah bila validasi gagal.
            Pelanggan salinan = new Pelanggan(terpilih.getId(), txtNama.getText().trim(),
                    txtNoHp.getText().trim(), areaAlamat.getText().trim());
            layanan.ubahPelanggan(salinan);
            JOptionPane.showMessageDialog(this, "Data pelanggan " + salinan.getId() + " diperbarui.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            String kata = txtCari.getText().trim();
            bersihkan();
            if (kata.isEmpty()) {
                muatSemua();
            } else {
                cari();
            }
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void tampilkan(List<Pelanggan> data) {
        dataTampil = new ArrayList<>(data);
        modelPelanggan.setRowCount(0);
        for (Pelanggan p : dataTampil) {
            modelPelanggan.addRow(new Object[]{p.getId(), p.getNama(), p.getNoHp(), p.getAlamat()});
        }
        terpilih = null;
        modelPerangkat.setRowCount(0);
        aturModeForm();
        lblJumlah.setText(dataTampil.size() + " pelanggan ditampilkan");
    }

    private void pilihBaris() {
        int baris = tblPelanggan.getSelectedRow();
        if (baris < 0 || baris >= dataTampil.size()) {
            return;
        }
        terpilih = dataTampil.get(baris);
        txtId.setText(terpilih.getId());
        txtNama.setText(terpilih.getNama());
        txtNoHp.setText(terpilih.getNoHp());
        areaAlamat.setText(terpilih.getAlamat() == null ? "" : terpilih.getAlamat());
        aturModeForm();
        muatPerangkat();
    }

    private void muatPerangkat() {
        modelPerangkat.setRowCount(0);
        try {
            for (Perangkat pr : layanan.daftarPerangkat(terpilih)) {
                modelPerangkat.addRow(new Object[]{pr.getKategori(), pr.getMerek(), pr.getModel(), pr.getNomorSeri()});
            }
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void bersihkan() {
        terpilih = null;
        tblPelanggan.clearSelection();
        txtId.setText("");
        txtNama.setText("");
        txtNoHp.setText("");
        areaAlamat.setText("");
        modelPerangkat.setRowCount(0);
        aturModeForm();
        txtNama.requestFocusInWindow();
    }

    /** Tambah aktif saat tidak ada pelanggan terpilih, Ubah aktif saat ada. */
    private void aturModeForm() {
        btnTambah.setEnabled(terpilih == null);
        btnUbah.setEnabled(terpilih != null);
    }

    private void tampilkanPeringatan(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private void tampilkanError(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }
}
