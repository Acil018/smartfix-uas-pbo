package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import smartfix.model.Admin;
import smartfix.model.Pengguna;
import smartfix.model.StatusServis;
import smartfix.model.Teknisi;
import smartfix.service.LayananServis;

/**
 * Halaman utama untuk Admin dan Teknisi: ringkasan jumlah tiket per status dan menu navigasi
 * sesuai peran (NFR-03). Form lain dibuka lewat Navigasi, jadi menu baru cukup ditambahkan
 * pada daftar MENU di bawah ini.
 */
public class FrmDashboard extends JFrame {

    private record Menu(String teks, String keterangan, String form, boolean untukAdmin, boolean untukTeknisi) {
    }

    private static final Menu[] MENU = {
        new Menu("Pelanggan", "Kelola data pelanggan", "FrmPelanggan", true, false),
        new Menu("Penerimaan Perangkat", "Catat perangkat dan keluhan", "FrmPenerimaan", true, false),
        new Menu("Penugasan Teknisi", "Tugaskan tiket ke teknisi", "FrmPenugasan", true, false),
        new Menu("Pemeriksaan", "Input diagnosis dan estimasi", "FrmPemeriksaan", false, true),
        new Menu("Status Perbaikan", "Pantau dan ubah status", "FrmStatusPerbaikan", true, true),
        new Menu("Suku Cadang", "Kelola stok suku cadang", "FrmSukuCadang", true, false),
        new Menu("Pembayaran", "Pembayaran dan nota", "FrmPembayaran", true, false),
        new Menu("Klaim Garansi", "Proses klaim garansi", "FrmGaransi", true, false),
        new Menu("Laporan", "Laporan servis", "FrmLaporan", true, false)
    };

    private final LayananServis layanan = new LayananServis();
    private final Pengguna pengguna;
    private final Map<StatusServis, JLabel> angkaStatus = new EnumMap<>(StatusServis.class);
    private final JLabel lblInfoTeknisi = new JLabel(" ");

    public FrmDashboard(Pengguna pengguna) {
        this.pengguna = pengguna;
        UiUtil.siapkan(this, "Dashboard", 980, 640);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        bangun();
        muatRingkasan();
    }

    private void bangun() {
        setLayout(new BorderLayout());
        add(buatHeader(), BorderLayout.NORTH);

        JPanel isi = new JPanel(new BorderLayout(0, 16));
        isi.setOpaque(false);
        isi.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));
        isi.add(buatRingkasan(), BorderLayout.NORTH);
        isi.add(buatMenu(), BorderLayout.CENTER);
        add(isi, BorderLayout.CENTER);
    }

    private JPanel buatHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UiUtil.BIRU);
        p.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel judul = new JLabel("SmartFix");
        judul.setForeground(Color.WHITE);
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 22f));

        JLabel salam = new JLabel("Halo, " + pengguna.getNama() + "  |  " + pengguna.getPeran());
        salam.setForeground(new Color(0xC9D9EA));

        JPanel kiri = new JPanel(new BorderLayout());
        kiri.setOpaque(false);
        kiri.add(judul, BorderLayout.NORTH);
        kiri.add(salam, BorderLayout.SOUTH);
        p.add(kiri, BorderLayout.WEST);

        JButton btnKeluar = UiUtil.tombol("Keluar");
        btnKeluar.addActionListener(e -> keluar());
        JPanel kanan = new JPanel(new GridLayout(1, 1));
        kanan.setOpaque(false);
        kanan.add(btnKeluar);
        JPanel bungkus = new JPanel(new java.awt.GridBagLayout());
        bungkus.setOpaque(false);
        bungkus.add(kanan);
        p.add(bungkus, BorderLayout.EAST);
        return p;
    }

    private JPanel buatRingkasan() {
        JPanel bagian = UiUtil.bagian("Ringkasan Tiket per Status");
        bagian.setLayout(new BorderLayout(0, 8));

        JPanel grid = new JPanel(new GridLayout(2, 4, 10, 10));
        grid.setOpaque(false);
        for (StatusServis s : StatusServis.values()) {
            JPanel kartu = new JPanel(new BorderLayout());
            kartu.setBackground(UiUtil.BIRU_MUDA);
            kartu.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            JLabel angka = new JLabel("0", SwingConstants.LEFT);
            angka.setFont(angka.getFont().deriveFont(Font.BOLD, 26f));
            angka.setForeground(UiUtil.BIRU);
            JLabel nama = new JLabel(UiUtil.teksStatus(s));
            nama.setForeground(UiUtil.ABU_TEKS);
            nama.setFont(nama.getFont().deriveFont(11f));
            kartu.add(angka, BorderLayout.CENTER);
            kartu.add(nama, BorderLayout.SOUTH);
            angkaStatus.put(s, angka);
            grid.add(kartu);
        }
        bagian.add(grid, BorderLayout.CENTER);

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        lblInfoTeknisi.setForeground(UiUtil.ABU_TEKS);
        JButton btnSegarkan = UiUtil.tombol("Segarkan");
        btnSegarkan.addActionListener(e -> muatRingkasan());
        bawah.add(lblInfoTeknisi, BorderLayout.WEST);
        bawah.add(btnSegarkan, BorderLayout.EAST);
        bagian.add(bawah, BorderLayout.SOUTH);
        return bagian;
    }

    private JPanel buatMenu() {
        JPanel bagian = UiUtil.bagian("Menu");
        bagian.setLayout(new BorderLayout());
        JPanel grid = new JPanel(new GridLayout(0, 3, 10, 10));
        grid.setOpaque(false);
        boolean admin = pengguna instanceof Admin;
        for (Menu m : MENU) {
            if ((admin && !m.untukAdmin()) || (!admin && !m.untukTeknisi())) {
                continue;
            }
            JButton tombol = UiUtil.tombol("<html><div style='padding:6px'><b>" + m.teks() + "</b><br>"
                    + "<span style='color:#5F6B7A'>" + m.keterangan() + "</span></div></html>");
            tombol.setHorizontalAlignment(SwingConstants.LEFT);
            tombol.addActionListener(e -> Navigasi.buka(this, m.form(), pengguna, this::muatRingkasan));
            grid.add(tombol);
        }
        bagian.add(grid, BorderLayout.NORTH);
        return bagian;
    }

    /** Menyegarkan angka ringkasan. Dipanggil saat dibuka, setiap form anak ditutup, dan tombol Segarkan. */
    private void muatRingkasan() {
        UiUtil.aman(this, () -> {
            Map<StatusServis, Integer> ringkasan = layanan.ringkasanPerStatus();
            for (StatusServis s : StatusServis.values()) {
                angkaStatus.get(s).setText(String.valueOf(ringkasan.get(s)));
            }
            if (pengguna instanceof Teknisi t) {
                lblInfoTeknisi.setText("Tiket aktif Anda: " + layanan.daftarTiketTeknisi(t).size() + " dari maksimal 3");
            }
        });
    }

    private void keluar() {
        if (UiUtil.konfirmasi(this, "Keluar dari aplikasi dan kembali ke halaman login?")) {
            dispose();
            new FrmLogin().setVisible(true);
        }
    }
}
