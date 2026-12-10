package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.StokTidakCukupException;
import smartfix.model.ItemSukuCadang;
import smartfix.model.Pengguna;
import smartfix.model.StatusServis;
import smartfix.model.SukuCadang;
import smartfix.model.Teknisi;
import smartfix.model.TiketServis;
import smartfix.model.TingkatKerusakan;
import smartfix.service.LayananServis;

/**
 * UC-06 dan UC-07 Pemeriksaan dan Estimasi (khusus Teknisi). Teknisi memilih tiket miliknya yang berstatus
 * DIPERIKSA (atau MENUNGGU_SUKU_CADANG untuk hitung ulang setelah restock), mengisi diagnosis, tingkat kerusakan,
 * dan suku cadang yang dibutuhkan, lalu sistem menghitung estimasi (BR-05). Form hanya memanggil LayananServis.
 */
public class FrmPemeriksaan extends JFrame {

    private final LayananServis layanan = new LayananServis();
    private final Teknisi teknisi;

    private final DefaultTableModel mdlTiket = UiUtil.modelTabel("No. Tiket", "Perangkat", "Keluhan", "Status");
    private final JTable tblTiket = UiUtil.tabel(mdlTiket);
    private final JLabel lblInfo = new JLabel("Pilih tiket di tabel sebelah kiri");
    private final JTextArea txtDiagnosis = new JTextArea(3, 30);
    private final JComboBox<TingkatKerusakan> cmbTingkat = new JComboBox<>(TingkatKerusakan.values());
    private final JComboBox<SukuCadang> cmbSuku = new JComboBox<>();
    private final JSpinner spnJumlah = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final DefaultTableModel mdlItem =
            UiUtil.modelTabel("Kode", "Suku Cadang", "Jumlah", "Harga Satuan", "Subtotal", "Stok Tersedia");
    private final JTable tblItem = UiUtil.tabel(mdlItem);
    private final JLabel lblEstimasi = new JLabel(" ");
    private final JLabel lblPeringatan = new JLabel(" ");
    private final JButton btnTambah = UiUtil.tombol("Tambah Suku Cadang");
    private final JButton btnHapus = UiUtil.tombol("Hapus Terpilih");
    private final JButton btnHitung = UiUtil.tombolUtama("Hitung dan Simpan Estimasi");

    private List<TiketServis> daftar = new ArrayList<>();
    private final List<ItemSukuCadang> kerja = new ArrayList<>();
    private final Map<String, SukuCadang> stokTerkini = new HashMap<>();
    private TiketServis aktif;
    private boolean memuat;

    public FrmPemeriksaan(Pengguna pengguna) {
        if (!(pengguna instanceof Teknisi t)) {
            throw new IllegalArgumentException("Pemeriksaan hanya dapat dibuka oleh Teknisi");
        }
        this.teknisi = t;
        UiUtil.siapkan(this, "Pemeriksaan dan Estimasi", 1240, 740);
        bangun();
        muat(null);
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(UiUtil.header("Pemeriksaan dan Estimasi",
                "Teknisi: " + teknisi.getNama() + " (" + teknisi.getSpesialisasi() + ")"), BorderLayout.NORTH);

        // Kiri: tiket yang perlu diperiksa
        JPanel kiri = UiUtil.bagian("Tiket Perlu Diperiksa");
        kiri.setLayout(new BorderLayout());
        UiUtil.lebarKolom(tblTiket, 120, 170, 160, 120);
        kiri.add(UiUtil.gulir(tblTiket), BorderLayout.CENTER);
        kiri.setPreferredSize(new Dimension(520, 100));
        JButton btnSegarkan = UiUtil.tombol("Segarkan");
        JPanel bawahKiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        bawahKiri.setOpaque(false);
        bawahKiri.add(btnSegarkan);
        kiri.add(bawahKiri, BorderLayout.SOUTH);

        // Kanan: form pemeriksaan
        JPanel kanan = new JPanel(new GridBagLayout());
        kanan.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 8, 0);

        JPanel bagInfo = UiUtil.bagian("Tiket Terpilih");
        bagInfo.setLayout(new BorderLayout());
        lblInfo.setVerticalAlignment(JLabel.TOP);
        bagInfo.add(lblInfo, BorderLayout.CENTER);
        c.gridy = 0;
        kanan.add(bagInfo, c);

        JPanel bagHasil = UiUtil.bagian("Hasil Pemeriksaan");
        bagHasil.setLayout(new GridBagLayout());
        txtDiagnosis.setLineWrap(true);
        txtDiagnosis.setWrapStyleWord(true);
        javax.swing.JScrollPane gulirDiagnosis = UiUtil.gulir(txtDiagnosis);
        gulirDiagnosis.setPreferredSize(new Dimension(300, 72));
        gulirDiagnosis.setMinimumSize(new Dimension(300, 72));
        UiUtil.baris(bagHasil, 0, "Diagnosis", gulirDiagnosis);
        UiUtil.baris(bagHasil, 1, "Tingkat Kerusakan", cmbTingkat);
        c.gridy = 1;
        kanan.add(bagHasil, c);

        JPanel bagSuku = UiUtil.bagian("Suku Cadang yang Dibutuhkan");
        bagSuku.setLayout(new BorderLayout(0, 6));
        JPanel pilih = new JPanel(new BorderLayout(8, 0));
        pilih.setOpaque(false);
        cmbSuku.setPreferredSize(new Dimension(200, 28));
        cmbSuku.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean fokus) {
                Component k = super.getListCellRendererComponent(list, value, index, selected, fokus);
                if (value instanceof SukuCadang s) {
                    setText(s.getKode() + " - " + s.getNama() + "  (" + LayananServis.rupiah(s.getHarga())
                            + ", stok " + s.getStok() + ")");
                }
                return k;
            }
        });
        JPanel kananPilih = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        kananPilih.setOpaque(false);
        kananPilih.add(new JLabel("Jumlah"));
        kananPilih.add(spnJumlah);
        kananPilih.add(btnTambah);
        pilih.add(new JLabel("Suku cadang"), BorderLayout.WEST);
        pilih.add(cmbSuku, BorderLayout.CENTER);
        pilih.add(kananPilih, BorderLayout.EAST);
        bagSuku.add(pilih, BorderLayout.NORTH);
        UiUtil.lebarKolom(tblItem, 70, 220, 60, 110, 110, 100);
        bagSuku.add(UiUtil.gulir(tblItem), BorderLayout.CENTER);
        JPanel bawahItem = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bawahItem.setOpaque(false);
        bawahItem.add(btnHapus);
        bagSuku.add(bawahItem, BorderLayout.SOUTH);
        c.gridy = 2;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        kanan.add(bagSuku, c);

        JPanel bawah = new JPanel(new BorderLayout(0, 4));
        bawah.setOpaque(false);
        lblEstimasi.setFont(lblEstimasi.getFont().deriveFont(java.awt.Font.BOLD, 14f));
        lblPeringatan.setForeground(UiUtil.MERAH);
        JPanel teks = new JPanel(new BorderLayout());
        teks.setOpaque(false);
        teks.add(lblEstimasi, BorderLayout.NORTH);
        teks.add(lblPeringatan, BorderLayout.SOUTH);
        bawah.add(teks, BorderLayout.CENTER);
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tombol.setOpaque(false);
        tombol.add(btnHitung);
        bawah.add(tombol, BorderLayout.SOUTH);
        c.gridy = 3;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, 0);
        kanan.add(bawah, c);

        JPanel isi = new JPanel(new BorderLayout(12, 0));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        isi.add(kiri, BorderLayout.WEST);
        isi.add(kanan, BorderLayout.CENTER);
        add(isi, BorderLayout.CENTER);

        tblTiket.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !memuat) {
                pilihTiket();
            }
        });
        btnSegarkan.addActionListener(e -> muat(aktif == null ? null : aktif.getNoTiket()));
        btnTambah.addActionListener(e -> tambahItem());
        btnHapus.addActionListener(e -> hapusItem());
        btnHitung.addActionListener(e -> hitung());
        cmbTingkat.addActionListener(e -> segarkanEstimasi());
        setFormAktif(false);
    }

    private void muat(String pilihNo) {
        UiUtil.aman(this, () -> {
            memuat = true;
            try {
                daftar = new ArrayList<>();
                for (TiketServis t : layanan.daftarTiketTeknisi(teknisi)) {
                    if (t.getStatus() == StatusServis.DIPERIKSA || t.getStatus() == StatusServis.MENUNGGU_SUKU_CADANG) {
                        daftar.add(t);
                    }
                }
                mdlTiket.setRowCount(0);
                for (TiketServis t : daftar) {
                    mdlTiket.addRow(new Object[]{t.getNoTiket(), t.getPerangkat().toString(), t.getKeluhan(),
                        UiUtil.teksStatus(t.getStatus())});
                }
                stokTerkini.clear();
                for (SukuCadang s : layanan.daftarSukuCadang()) {
                    stokTerkini.put(s.getKode(), s);
                }
            } finally {
                memuat = false;
            }
            int baris = -1;
            for (int i = 0; i < daftar.size(); i++) {
                if (daftar.get(i).getNoTiket().equals(pilihNo)) {
                    baris = i;
                }
            }
            if (baris >= 0) {
                tblTiket.setRowSelectionInterval(baris, baris);
            } else {
                tblTiket.clearSelection();
                kosongkan();
            }
        });
    }

    private void kosongkan() {
        aktif = null;
        kerja.clear();
        lblInfo.setText(daftar.isEmpty() ? "Tidak ada tiket yang perlu diperiksa saat ini"
                : "Pilih tiket di tabel sebelah kiri");
        txtDiagnosis.setText("");
        cmbTingkat.setSelectedItem(TingkatKerusakan.RINGAN);
        cmbSuku.removeAllItems();
        segarkanItem();
        setFormAktif(false);
    }

    private void pilihTiket() {
        int baris = tblTiket.getSelectedRow();
        if (baris < 0 || baris >= daftar.size()) {
            kosongkan();
            return;
        }
        aktif = daftar.get(baris);
        UiUtil.aman(this, () -> {
            lblInfo.setText("<html><b>" + aktif.getNoTiket() + "</b> &nbsp; " + aktif.getPerangkat()
                    + "<br>Pemilik: " + aktif.getPerangkat().getPemilik().getNama()
                    + "<br>Keluhan: " + aktif.getKeluhan()
                    + "<br>Jasa dasar " + aktif.getPerangkat().getKategori() + ": "
                    + LayananServis.rupiah(aktif.getPerangkat().getBiayaJasaDasar())
                    + " &nbsp; Status: " + UiUtil.teksStatus(aktif.getStatus()) + "</html>");
            if (aktif.getPemeriksaan() != null) {
                txtDiagnosis.setText(aktif.getPemeriksaan().getDiagnosis());
                cmbTingkat.setSelectedItem(aktif.getPemeriksaan().getTingkat());
            } else {
                txtDiagnosis.setText("");
                cmbTingkat.setSelectedItem(TingkatKerusakan.RINGAN);
            }
            kerja.clear();
            kerja.addAll(aktif.getItems());
            cmbSuku.removeAllItems();
            for (SukuCadang s : layanan.daftarSukuCadang(aktif.getPerangkat().getKategori())) {
                cmbSuku.addItem(s);
            }
            segarkanItem();
            setFormAktif(true);
        });
    }

    private void setFormAktif(boolean aktifkan) {
        txtDiagnosis.setEnabled(aktifkan);
        cmbTingkat.setEnabled(aktifkan);
        cmbSuku.setEnabled(aktifkan);
        spnJumlah.setEnabled(aktifkan);
        btnTambah.setEnabled(aktifkan);
        btnHapus.setEnabled(aktifkan);
        btnHitung.setEnabled(aktifkan);
    }

    private void tambahItem() {
        UiUtil.aman(this, () -> {
            SukuCadang s = (SukuCadang) cmbSuku.getSelectedItem();
            if (s == null) {
                throw new DataTidakValidException("Pilih suku cadang terlebih dahulu");
            }
            int jumlah = (Integer) spnJumlah.getValue();
            for (int i = 0; i < kerja.size(); i++) {
                if (kerja.get(i).getSukuCadang().getKode().equals(s.getKode())) {
                    jumlah += kerja.get(i).getJumlah();
                    kerja.remove(i);
                    break;
                }
            }
            kerja.add(new ItemSukuCadang(s, jumlah));
            spnJumlah.setValue(1);
            segarkanItem();
        });
    }

    private void hapusItem() {
        int baris = tblItem.getSelectedRow();
        if (baris < 0 || baris >= kerja.size()) {
            UiUtil.peringatan(this, "Pilih baris suku cadang yang akan dihapus");
            return;
        }
        kerja.remove(baris);
        segarkanItem();
    }

    private void segarkanItem() {
        mdlItem.setRowCount(0);
        boolean kurang = false;
        for (ItemSukuCadang i : kerja) {
            SukuCadang s = stokTerkini.getOrDefault(i.getSukuCadang().getKode(), i.getSukuCadang());
            if (i.getJumlah() > s.getStok()) {
                kurang = true;
            }
            mdlItem.addRow(new Object[]{s.getKode(), s.getNama(), i.getJumlah(),
                LayananServis.rupiah(i.getHargaSatuan()), LayananServis.rupiah(i.getSubtotal()), s.getStok()});
        }
        lblPeringatan.setText(kurang
                ? "Stok kurang: tiket akan berstatus MENUNGGU SUKU CADANG sampai stok ditambah."
                : " ");
        segarkanEstimasi();
    }

    private void segarkanEstimasi() {
        if (aktif == null) {
            lblEstimasi.setText(" ");
            return;
        }
        TingkatKerusakan tk = (TingkatKerusakan) cmbTingkat.getSelectedItem();
        double jasa = aktif.getPerangkat().getBiayaJasaDasar() * tk.getFaktor();
        double suku = 0;
        for (ItemSukuCadang i : kerja) {
            suku += i.getSubtotal();
        }
        lblEstimasi.setText("Estimasi: jasa " + LayananServis.rupiah(jasa) + " (faktor " + tk.getFaktor()
                + ") + suku cadang " + LayananServis.rupiah(suku) + " = " + LayananServis.rupiah(jasa + suku));
    }

    private void hitung() {
        if (aktif == null) {
            UiUtil.peringatan(this, "Pilih tiket terlebih dahulu");
            return;
        }
        String no = aktif.getNoTiket();
        UiUtil.aman(this, () -> {
            try {
                double total = layanan.hitungEstimasi(aktif, txtDiagnosis.getText(),
                        (TingkatKerusakan) cmbTingkat.getSelectedItem(), new ArrayList<>(kerja));
                UiUtil.info(this, "Estimasi tiket " + no + " tersimpan: " + LayananServis.rupiah(total)
                        + "\nStatus tiket: MENUNGGU PERSETUJUAN. Pelanggan dapat disetujui oleh Admin di menu Status Perbaikan.");
            } catch (StokTidakCukupException ex) {
                UiUtil.peringatan(this, ex.getMessage() + "\n\nHasil pemeriksaan tersimpan dan status tiket menjadi "
                        + "MENUNGGU SUKU CADANG. Setelah Admin menambah stok, buka tiket ini lagi lalu hitung ulang.");
            }
            muat(null);
        });
    }
}
