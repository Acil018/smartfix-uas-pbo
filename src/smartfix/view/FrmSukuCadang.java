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
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.KesalahanDatabaseException;
import smartfix.model.Admin;
import smartfix.model.KategoriPerangkat;
import smartfix.model.Pengguna;
import smartfix.model.SukuCadang;
import smartfix.service.LayananServis;

/**
 * UC-09 Kelola suku cadang: tambah, ubah nama/kategori/harga, dan restock. Hanya untuk Admin (NFR-03).
 * Stok tidak diubah langsung lewat kolom, melainkan lewat tombol Restock.
 */
public class FrmSukuCadang extends JFrame {

    private static final String SEMUA_KATEGORI = "Semua kategori";

    private final LayananServis layanan = new LayananServis();
    private boolean ditolak;

    private List<SukuCadang> dataTampil = new ArrayList<>();
    private SukuCadang terpilih;

    private final JTextField txtKode = new JTextField(10);
    private final JTextField txtNama = new JTextField(20);
    private final JComboBox<KategoriPerangkat> cmbKategori = new JComboBox<>(KategoriPerangkat.values());
    private final JTextField txtHarga = new JTextField(10);
    private final JTextField txtStokAwal = new JTextField(10);
    private final JTextField txtJumlahRestock = new JTextField(6);
    private final JComboBox<Object> cmbFilter = new JComboBox<>();
    private final JButton btnTambah = new JButton("Tambah");
    private final JButton btnUbah = new JButton("Ubah");
    private final JButton btnRestock = new JButton("Restock");
    private final JButton btnBersihkan = new JButton("Bersihkan");
    private final JLabel lblJumlah = new JLabel(" ");

    private final DefaultTableModel modelSuku = new DefaultTableModel(
            new String[]{"Kode", "Nama", "Kategori", "Harga", "Stok"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblSuku = new JTable(modelSuku);

    public FrmSukuCadang(Pengguna pengguna) {
        setTitle("SmartFix - Suku Cadang");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        if (!(pengguna instanceof Admin)) {
            ditolak = true;
            JOptionPane.showMessageDialog(null, "Form Suku Cadang hanya dapat diakses oleh Admin.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            dispose();
            return;
        }

        susunTampilan();
        pasangAksi();
        setMinimumSize(new Dimension(860, 560));
        setSize(920, 600);
        setLocationRelativeTo(null);
        aturModeForm();
        muatData();
    }

    @Override
    public void setVisible(boolean tampil) {
        super.setVisible(tampil && !ditolak);
    }

    // Tampilan

    private void susunTampilan() {
        JPanel isi = new JPanel(new BorderLayout(10, 10));
        isi.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filter.add(new JLabel("Tampilkan:"));
        cmbFilter.addItem(SEMUA_KATEGORI);
        for (KategoriPerangkat k : KategoriPerangkat.values()) {
            cmbFilter.addItem(k);
        }
        filter.add(cmbFilter);

        tblSuku.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.RIGHT);
        tblSuku.getColumnModel().getColumn(3).setCellRenderer(kanan);
        tblSuku.getColumnModel().getColumn(4).setCellRenderer(kanan);

        JPanel tengah = new JPanel(new BorderLayout(0, 6));
        tengah.add(filter, BorderLayout.NORTH);
        tengah.add(new JScrollPane(tblSuku), BorderLayout.CENTER);
        tengah.add(lblJumlah, BorderLayout.SOUTH);

        isi.add(susunPanelInput(), BorderLayout.NORTH);
        isi.add(tengah, BorderLayout.CENTER);
        setContentPane(isi);
    }

    private JPanel susunPanelInput() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Data Suku Cadang"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        tambahKolom(p, g, 0, 0, "Kode", txtKode);
        tambahKolom(p, g, 0, 2, "Nama", txtNama);
        tambahKolom(p, g, 1, 0, "Kategori", cmbKategori);
        tambahKolom(p, g, 1, 2, "Harga (Rp)", txtHarga);
        tambahKolom(p, g, 2, 0, "Stok awal", txtStokAwal);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tombol.add(btnTambah);
        tombol.add(btnUbah);
        tombol.add(btnBersihkan);
        g.gridy = 3;
        g.gridx = 0;
        g.gridwidth = 4;
        p.add(tombol, g);

        JPanel restock = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        restock.setBorder(BorderFactory.createTitledBorder("Restock suku cadang terpilih"));
        restock.add(new JLabel("Jumlah tambahan:"));
        restock.add(txtJumlahRestock);
        restock.add(btnRestock);
        g.gridy = 4;
        p.add(restock, g);
        return p;
    }

    private static void tambahKolom(JPanel p, GridBagConstraints g, int baris, int kolom,
                                    String label, java.awt.Component komponen) {
        g.gridy = baris;
        g.gridwidth = 1;
        g.gridx = kolom;
        g.weightx = 0;
        p.add(new JLabel(label), g);
        g.gridx = kolom + 1;
        g.weightx = 1;
        p.add(komponen, g);
    }

    // Aksi

    private void pasangAksi() {
        btnTambah.addActionListener(e -> tambah());
        btnUbah.addActionListener(e -> ubah());
        btnRestock.addActionListener(e -> restock());
        btnBersihkan.addActionListener(e -> bersihkan());
        cmbFilter.addActionListener(e -> {
            bersihkan();
            muatData();
        });
        tblSuku.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pilihBaris();
            }
        });
    }

    private void muatData() {
        try {
            Object filter = cmbFilter.getSelectedItem();
            List<SukuCadang> data = (filter instanceof KategoriPerangkat k)
                    ? layanan.daftarSukuCadang(k)
                    : layanan.daftarSukuCadang();
            dataTampil = new ArrayList<>(data);
            modelSuku.setRowCount(0);
            for (SukuCadang s : dataTampil) {
                modelSuku.addRow(new Object[]{s.getKode(), s.getNama(), s.getKategori(),
                    LayananServis.rupiah(s.getHarga()), s.getStok()});
            }
            terpilih = null;
            aturModeForm();
            lblJumlah.setText(dataTampil.size() + " jenis suku cadang ditampilkan");
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void tambah() {
        try {
            double harga = bacaAngka(txtHarga, "Harga");
            int stok = (int) bacaAngka(txtStokAwal, "Stok awal");
            SukuCadang baru = new SukuCadang(txtKode.getText().trim().toUpperCase(), txtNama.getText().trim(),
                    (KategoriPerangkat) cmbKategori.getSelectedItem(), harga, stok);
            layanan.tambahSukuCadang(baru);
            JOptionPane.showMessageDialog(this, "Suku cadang " + baru.getKode() + " ditambahkan.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            bersihkan();
            muatData();
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void ubah() {
        if (terpilih == null) {
            JOptionPane.showMessageDialog(this, "Pilih suku cadang di tabel terlebih dahulu.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double harga = bacaAngka(txtHarga, "Harga");
            // SukuCadang tidak punya setter, jadi dibuat objek baru dengan kode dan stok yang sama.
            // Stok tidak ikut ditulis oleh ubahSukuCadang; perubahan stok hanya lewat Restock.
            SukuCadang perubahan = new SukuCadang(terpilih.getKode(), txtNama.getText().trim(),
                    (KategoriPerangkat) cmbKategori.getSelectedItem(), harga, terpilih.getStok());
            layanan.ubahSukuCadang(perubahan);
            JOptionPane.showMessageDialog(this, "Suku cadang " + perubahan.getKode() + " diperbarui.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            bersihkan();
            muatData();
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void restock() {
        if (terpilih == null) {
            JOptionPane.showMessageDialog(this, "Pilih suku cadang di tabel terlebih dahulu.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int jumlah = (int) bacaAngka(txtJumlahRestock, "Jumlah restock");
            layanan.tambahStokSukuCadang(terpilih.getKode(), jumlah);
            JOptionPane.showMessageDialog(this,
                    "Stok " + terpilih.getNama() + " bertambah " + jumlah + ".",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            bersihkan();
            muatData();
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    /** Membaca bilangan bulat tidak negatif dari field; titik dianggap pemisah ribuan. */
    private static double bacaAngka(JTextField field, String namaField) {
        String teks = field.getText().trim().replace(".", "");
        if (teks.isEmpty()) {
            throw new DataTidakValidException(namaField + " wajib diisi");
        }
        try {
            return Long.parseLong(teks);
        } catch (NumberFormatException e) {
            throw new DataTidakValidException(namaField + " harus berupa bilangan bulat");
        }
    }

    private void pilihBaris() {
        int baris = tblSuku.getSelectedRow();
        if (baris < 0 || baris >= dataTampil.size()) {
            return;
        }
        terpilih = dataTampil.get(baris);
        txtKode.setText(terpilih.getKode());
        txtNama.setText(terpilih.getNama());
        cmbKategori.setSelectedItem(terpilih.getKategori());
        txtHarga.setText(String.valueOf((long) terpilih.getHarga()));
        txtStokAwal.setText(String.valueOf(terpilih.getStok()));
        aturModeForm();
    }

    private void bersihkan() {
        terpilih = null;
        tblSuku.clearSelection();
        txtKode.setText("");
        txtNama.setText("");
        txtHarga.setText("");
        txtStokAwal.setText("");
        txtJumlahRestock.setText("");
        cmbKategori.setSelectedIndex(0);
        aturModeForm();
    }

    /** Mode tambah: kode dan stok awal bisa diisi. Mode ubah/restock: kode dan stok dikunci. */
    private void aturModeForm() {
        boolean modeUbah = terpilih != null;
        txtKode.setEditable(!modeUbah);
        txtStokAwal.setEditable(!modeUbah);
        btnTambah.setEnabled(!modeUbah);
        btnUbah.setEnabled(modeUbah);
        btnRestock.setEnabled(modeUbah);
        txtJumlahRestock.setEnabled(modeUbah);
    }

    private void tampilkanPeringatan(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private void tampilkanError(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }
}
