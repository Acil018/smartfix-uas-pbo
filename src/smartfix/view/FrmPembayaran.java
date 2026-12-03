package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.print.PrinterException;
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
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.KesalahanDatabaseException;
import smartfix.model.Admin;
import smartfix.model.MetodeBayar;
import smartfix.model.Pengguna;
import smartfix.model.StatusServis;
import smartfix.model.TiketServis;
import smartfix.service.LayananServis;

/**
 * UC-11 Pembayaran dan nota. Hanya untuk Admin (NFR-03).
 * Alur: pilih tiket SELESAI, catat pembayaran, cetak nota, lalu serahkan perangkat (SELESAI menjadi DIAMBIL).
 * Tiket klaim garansi berbiaya Rp0 tidak perlu dibayar dan langsung bisa diserahkan.
 */
public class FrmPembayaran extends JFrame {

    private final LayananServis layanan = new LayananServis();
    private boolean ditolak;

    private List<TiketServis> dataTampil = new ArrayList<>();
    private TiketServis terpilih;

    private final JTextField txtNoTiket = new JTextField(14);
    private final JButton btnCari = new JButton("Cari Tiket");
    private final JButton btnMuatUlang = new JButton("Muat Ulang Daftar");
    private final JLabel lblStatus = new JLabel("Pilih tiket berstatus SELESAI dari daftar, atau cari dengan nomor tiket.");
    private final JLabel lblTotal = new JLabel("Total: -");
    private final JComboBox<MetodeBayar> cmbMetode = new JComboBox<>(MetodeBayar.values());
    private final JButton btnBayar = new JButton("Catat Pembayaran");
    private final JButton btnCetak = new JButton("Cetak Nota");
    private final JButton btnSerahkan = new JButton("Serahkan Perangkat");
    private final JTextArea areaNota = new JTextArea(18, 44);

    private final DefaultTableModel modelTiket = new DefaultTableModel(
            new String[]{"No. Tiket", "Pelanggan", "Perangkat", "Total", "Pembayaran"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblTiket = new JTable(modelTiket);

    public FrmPembayaran(Pengguna pengguna) {
        setTitle("SmartFix - Pembayaran dan Nota");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        if (!(pengguna instanceof Admin)) {
            ditolak = true;
            JOptionPane.showMessageDialog(null, "Form Pembayaran hanya dapat diakses oleh Admin.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            dispose();
            return;
        }

        susunTampilan();
        pasangAksi();
        setMinimumSize(new Dimension(900, 560));
        setSize(1000, 600);
        setLocationRelativeTo(null);
        aturTombol();
        muatDaftar();
    }

    @Override
    public void setVisible(boolean tampil) {
        super.setVisible(tampil && !ditolak);
    }

    // Tampilan

    private void susunTampilan() {
        JPanel isi = new JPanel(new BorderLayout(10, 10));
        isi.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Kiri: cari dan daftar tiket SELESAI
        JPanel cari = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        cari.add(new JLabel("No. Tiket:"));
        cari.add(txtNoTiket);
        cari.add(btnCari);
        cari.add(btnMuatUlang);

        tblTiket.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel kiri = new JPanel(new BorderLayout(0, 6));
        kiri.setBorder(BorderFactory.createTitledBorder("Tiket berstatus SELESAI (menunggu diambil)"));
        kiri.add(cari, BorderLayout.NORTH);
        kiri.add(new JScrollPane(tblTiket), BorderLayout.CENTER);

        // Kanan: nota dan aksi
        areaNota.setEditable(false);
        areaNota.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 15f));

        JPanel bayar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bayar.add(new JLabel("Metode bayar:"));
        bayar.add(cmbMetode);
        bayar.add(btnBayar);

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        aksi.add(btnCetak);
        aksi.add(btnSerahkan);

        JPanel kontrol = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
        kontrol.add(lblTotal);
        kontrol.add(bayar);
        kontrol.add(aksi);

        JPanel kanan = new JPanel(new BorderLayout(0, 8));
        kanan.setBorder(BorderFactory.createTitledBorder("Rincian biaya dan nota"));
        kanan.add(new JScrollPane(areaNota), BorderLayout.CENTER);
        kanan.add(kontrol, BorderLayout.SOUTH);

        JSplitPane pembagi = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, kiri, kanan);
        pembagi.setResizeWeight(0.5);

        isi.add(pembagi, BorderLayout.CENTER);
        isi.add(lblStatus, BorderLayout.SOUTH);
        setContentPane(isi);
    }

    // Aksi

    private void pasangAksi() {
        btnCari.addActionListener(e -> cariTiket());
        txtNoTiket.addActionListener(e -> cariTiket());
        btnMuatUlang.addActionListener(e -> muatDaftar());
        btnBayar.addActionListener(e -> bayar());
        btnCetak.addActionListener(e -> cetak());
        btnSerahkan.addActionListener(e -> serahkan());
        tblTiket.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int baris = tblTiket.getSelectedRow();
                if (baris >= 0 && baris < dataTampil.size()) {
                    tampilkanTiket(dataTampil.get(baris));
                }
            }
        });
    }

    private void muatDaftar() {
        try {
            dataTampil = new ArrayList<>(layanan.daftarTiket(StatusServis.SELESAI));
            modelTiket.setRowCount(0);
            for (TiketServis t : dataTampil) {
                modelTiket.addRow(new Object[]{
                    t.getNoTiket(),
                    t.getPerangkat().getPemilik().getNama(),
                    t.getPerangkat().toString(),
                    LayananServis.rupiah(t.getTotalBiaya()),
                    statusBayar(t)});
            }
            kosongkanDetail();
            lblStatus.setText(dataTampil.size() + " tiket berstatus SELESAI.");
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void cariTiket() {
        String no = txtNoTiket.getText().trim();
        if (no.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nomor tiket wajib diisi.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            TiketServis t = layanan.muatTiket(no.toUpperCase());
            if (t == null) {
                JOptionPane.showMessageDialog(this, "Tiket " + no + " tidak ditemukan.",
                        "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            tblTiket.clearSelection();
            tampilkanTiket(t);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    /** Menampilkan nota dan mengatur tombol sesuai status tiket. */
    private void tampilkanTiket(TiketServis t) {
        terpilih = t;
        areaNota.setText(layanan.buatNota(t));
        areaNota.setCaretPosition(0);
        lblTotal.setText("Total: " + LayananServis.rupiah(t.getTotalBiaya()) + "  (" + statusBayar(t) + ")");
        if (t.getMetodeBayar() != null) {
            cmbMetode.setSelectedItem(t.getMetodeBayar());
        }
        lblStatus.setText("Tiket " + t.getNoTiket() + " berstatus " + t.getStatus() + ".");
        aturTombol();
    }

    private void bayar() {
        if (terpilih == null) {
            return;
        }
        MetodeBayar metode = (MetodeBayar) cmbMetode.getSelectedItem();
        int ya = JOptionPane.showConfirmDialog(this,
                "Catat pembayaran " + LayananServis.rupiah(terpilih.getTotalBiaya()) + " via " + metode
                + " untuk tiket " + terpilih.getNoTiket() + "?",
                "Konfirmasi Pembayaran", JOptionPane.YES_NO_OPTION);
        if (ya != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            layanan.catatPembayaran(terpilih, metode);
            tampilkanTiket(terpilih);
            segarkanBarisTabel();
            JOptionPane.showMessageDialog(this, "Pembayaran tercatat. Silakan cetak nota.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void serahkan() {
        if (terpilih == null) {
            return;
        }
        int ya = JOptionPane.showConfirmDialog(this,
                "Serahkan perangkat tiket " + terpilih.getNoTiket() + " kepada pelanggan?",
                "Konfirmasi Penyerahan", JOptionPane.YES_NO_OPTION);
        if (ya != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            layanan.serahkanPerangkat(terpilih);
            JOptionPane.showMessageDialog(this, "Perangkat diserahkan. Status tiket menjadi DIAMBIL.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            muatDaftar();
        } catch (DataTidakValidException ex) {
            tampilkanPeringatan(ex);
        } catch (KesalahanDatabaseException ex) {
            tampilkanError(ex);
        }
    }

    private void cetak() {
        if (terpilih == null) {
            return;
        }
        try {
            areaNota.print();
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Nota tidak dapat dicetak: " + ex.getMessage(),
                    "Kesalahan Cetak", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Bantu

    private static String statusBayar(TiketServis t) {
        if (t.isSudahBayar()) {
            return "Lunas (" + t.getMetodeBayar() + ")";
        }
        return t.getTotalBiaya() > 0 ? "Belum dibayar" : "Tanpa biaya";
    }

    /** Memperbarui kolom pembayaran baris yang sedang dipilih setelah pembayaran dicatat. */
    private void segarkanBarisTabel() {
        int baris = dataTampil.indexOf(terpilih);
        if (baris >= 0) {
            modelTiket.setValueAt(statusBayar(terpilih), baris, 4);
        }
    }

    private void kosongkanDetail() {
        terpilih = null;
        areaNota.setText("");
        lblTotal.setText("Total: -");
        aturTombol();
    }

    /**
     * Bayar: hanya tiket SELESAI, belum dibayar, dan berbiaya lebih dari Rp0.
     * Serahkan: hanya tiket SELESAI yang sudah dibayar atau berbiaya Rp0.
     * Cetak: selama ada tiket ditampilkan.
     */
    private void aturTombol() {
        boolean selesai = terpilih != null && terpilih.getStatus() == StatusServis.SELESAI;
        boolean perluBayar = selesai && !terpilih.isSudahBayar() && terpilih.getTotalBiaya() > 0;
        boolean bolehSerah = selesai && (terpilih.isSudahBayar() || terpilih.getTotalBiaya() <= 0);
        btnBayar.setEnabled(perluBayar);
        cmbMetode.setEnabled(perluBayar);
        btnSerahkan.setEnabled(bolehSerah);
        btnCetak.setEnabled(terpilih != null);
    }

    private void tampilkanPeringatan(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private void tampilkanError(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }
}
