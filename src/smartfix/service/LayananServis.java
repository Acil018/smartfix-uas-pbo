package smartfix.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import smartfix.dao.AdminDAO;
import smartfix.dao.GaransiDAO;
import smartfix.dao.KoneksiDB;
import smartfix.dao.PelangganDAO;
import smartfix.dao.PerangkatDAO;
import smartfix.dao.SukuCadangDAO;
import smartfix.dao.TeknisiDAO;
import smartfix.dao.TiketServisDAO;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.KesalahanDatabaseException;
import smartfix.exception.StokTidakCukupException;
import smartfix.exception.TeknisiPenuhException;
import smartfix.model.Admin;
import smartfix.model.Garansi;
import smartfix.model.HasilPemeriksaan;
import smartfix.model.ItemSukuCadang;
import smartfix.model.KategoriPerangkat;
import smartfix.model.MetodeBayar;
import smartfix.model.Pelanggan;
import smartfix.model.Pengguna;
import smartfix.model.Perangkat;
import smartfix.model.StatusGaransi;
import smartfix.model.StatusServis;
import smartfix.model.SukuCadang;
import smartfix.model.Teknisi;
import smartfix.model.TingkatKerusakan;
import smartfix.model.TiketServis;

/**
 * Lapisan logika bisnis. Form (view) hanya memanggil kelas ini dan tidak menyentuh DAO atau JDBC.
 *
 * Pola kerja setiap method yang mengubah data:
 *  1. validasi aturan bisnis (BR-xx) sebelum menyentuh database,
 *  2. buka koneksi dan mulai transaksi (setAutoCommit(false)),
 *  3. jalankan operasi DAO, lalu commit; bila gagal, rollback (NFR-04),
 *  4. bila transaksi gagal, objek yang dipegang view dikembalikan ke keadaan semula.
 *
 * Exception yang perlu ditangani view:
 *  - DataTidakValidException (unchecked): data atau aturan bisnis dilanggar,
 *  - StokTidakCukupException dan TeknisiPenuhException (checked),
 *  - KesalahanDatabaseException (unchecked): MySQL tidak bisa dihubungi atau query gagal.
 */
public class LayananServis {

    private final AdminDAO adminDAO = new AdminDAO();
    private final PelangganDAO pelangganDAO = new PelangganDAO();
    private final PerangkatDAO perangkatDAO = new PerangkatDAO();
    private final TeknisiDAO teknisiDAO = new TeknisiDAO();
    private final SukuCadangDAO sukuDAO = new SukuCadangDAO();
    private final TiketServisDAO tiketDAO = new TiketServisDAO();
    private final GaransiDAO garansiDAO = new GaransiDAO();

    // Transaksi

    @FunctionalInterface
    private interface Transaksi<T, E extends Exception> {
        T jalankan(Connection c) throws SQLException, E;
    }

    /** Menjalankan satu unit kerja dalam satu transaksi: commit bila sukses, rollback bila gagal. */
    private <T, E extends Exception> T dalamTransaksi(Transaksi<T, E> kerja) throws E {
        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                T hasil = kerja.jalankan(c);
                c.commit();
                return hasil;
            } catch (SQLException e) {
                rollbackAman(c);
                throw new KesalahanDatabaseException("Operasi database gagal: " + e.getMessage(), e);
            } catch (Exception e) {
                rollbackAman(c);
                throw e;
            }
        } catch (SQLException e) {
            throw new KesalahanDatabaseException(
                    "Tidak dapat terhubung ke database. Pastikan MySQL sudah menyala. (" + e.getMessage() + ")", e);
        }
    }

    private static void rollbackAman(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignored) {
            // Koneksi sudah bermasalah; penutupan koneksi akan membatalkan transaksi yang menggantung.
        }
    }

    private static void wajibStatus(TiketServis tiket, StatusServis... diizinkan) {
        if (tiket == null) {
            throw new DataTidakValidException("Tiket wajib dipilih");
        }
        for (StatusServis s : diizinkan) {
            if (tiket.getStatus() == s) {
                return;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (StatusServis s : diizinkan) {
            if (sb.length() > 0) {
                sb.append(" atau ");
            }
            sb.append(s);
        }
        throw new DataTidakValidException(
                "Tiket " + tiket.getNoTiket() + " berstatus " + tiket.getStatus() + ", harus " + sb);
    }

    // UC-01 Login

    /**
     * Login Admin atau Teknisi. Mengembalikan objek Admin atau Teknisi (cek getPeran() atau instanceof).
     * Pesan kesalahan sama untuk username salah dan password salah agar tidak membocorkan username.
     */
    public Pengguna login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new DataTidakValidException("Username dan password wajib diisi");
        }
        String user = username.trim();
        return dalamTransaksi(c -> {
            Admin a = adminDAO.cariByUsername(c, user);
            if (a != null && a.verifikasiLogin(user, password)) {
                return a;
            }
            Teknisi t = teknisiDAO.cariByUsername(c, user);
            if (t != null && t.isAktif() && t.verifikasiLogin(user, password)) {
                return t;
            }
            throw new DataTidakValidException("Username atau password salah");
        });
    }

    // UC-02 Pelanggan

    public Pelanggan tambahPelanggan(String nama, String noHp, String alamat) {
        return dalamTransaksi(c -> {
            Pelanggan p = new Pelanggan(pelangganDAO.buatIdBaru(c), nama, noHp, alamat);
            pelangganDAO.simpan(c, p);
            return p;
        });
    }

    public void ubahPelanggan(Pelanggan pelanggan) {
        dalamTransaksi(c -> {
            pelangganDAO.ubah(c, pelanggan);
            return null;
        });
    }

    public List<Pelanggan> cariPelanggan(String kata) {
        return dalamTransaksi(c -> pelangganDAO.cari(c, kata == null ? "" : kata.trim()));
    }

    public List<Pelanggan> daftarPelanggan() {
        return dalamTransaksi(c -> pelangganDAO.semua(c));
    }

    public List<Perangkat> daftarPerangkat(Pelanggan pemilik) {
        return dalamTransaksi(c -> perangkatDAO.cariByPelanggan(c, pemilik));
    }

    // UC-03 Penerimaan perangkat

    /**
     * Membuat tiket baru berstatus DITERIMA (BR-01, BR-02).
     * Pelanggan pemilik ikut disimpan jika belum ada di database. Bila validasi gagal,
     * tidak ada data yang tersimpan (DataTidakValidException).
     */
    public TiketServis buatTiket(Admin pencatat, Perangkat perangkat, String keluhan) {
        if (pencatat == null) {
            throw new DataTidakValidException("Admin pencatat wajib diisi");
        }
        if (perangkat == null) {
            throw new DataTidakValidException("Data perangkat wajib diisi");
        }
        int idAwal = perangkat.getIdPerangkat();
        try {
            return dalamTransaksi(c -> {
                Pelanggan pemilik = perangkat.getPemilik();
                if (pelangganDAO.cariById(c, pemilik.getId()) == null) {
                    pelangganDAO.simpan(c, pemilik);
                }
                TiketServis tiket = new TiketServis(tiketDAO.buatNomorBaru(c), perangkat, keluhan);
                tiket.setPencatat(pencatat);
                tiketDAO.simpan(c, tiket);
                return tiket;
            });
        } catch (RuntimeException e) {
            perangkat.setIdPerangkat(idAwal);
            throw e;
        }
    }

    // UC-04 Teknisi

    public Teknisi tambahTeknisi(String nama, String noHp, KategoriPerangkat spesialisasi,
                                 String username, String password) {
        if (spesialisasi == null) {
            throw new DataTidakValidException("Spesialisasi wajib dipilih");
        }
        if (username == null || username.isBlank()) {
            throw new DataTidakValidException("Username wajib diisi");
        }
        if (password == null || password.length() < 6) {
            throw new DataTidakValidException("Password minimal 6 karakter");
        }
        String user = username.trim();
        return dalamTransaksi(c -> {
            if (adminDAO.cariByUsername(c, user) != null || teknisiDAO.cariByUsername(c, user) != null) {
                throw new DataTidakValidException("Username " + user + " sudah dipakai");
            }
            Teknisi t = new Teknisi(teknisiDAO.buatIdBaru(c), nama, noHp, spesialisasi,
                    user, Pengguna.hash(password), true);
            teknisiDAO.simpan(c, t);
            return t;
        });
    }

    public void ubahTeknisi(Teknisi teknisi) {
        dalamTransaksi(c -> {
            teknisiDAO.ubah(c, teknisi);
            return null;
        });
    }

    /** Semua teknisi beserta beban tiket aktifnya. */
    public List<Teknisi> daftarTeknisi() {
        return dalamTransaksi(c -> teknisiDAO.semua(c));
    }

    // UC-05 Penugasan teknisi

    /**
     * Penugasan otomatis (BR-04): memilih teknisi aktif sesuai spesialisasi dengan tiket aktif paling sedikit
     * (kurang dari 3). Bila sama, teknisi dengan ID lebih kecil dipilih. Tiket menjadi DIPERIKSA.
     *
     * @throws TeknisiPenuhException bila tidak ada yang tersedia; tiket tetap DITERIMA (antre)
     */
    public Teknisi tugaskanTeknisi(TiketServis tiket) throws TeknisiPenuhException {
        wajibStatus(tiket, StatusServis.DITERIMA);
        if (tiket.getTeknisi() != null) {
            throw new DataTidakValidException("Tiket sudah memiliki teknisi");
        }
        KategoriPerangkat k = tiket.getPerangkat().getKategori();
        return dalamTransaksi(c -> {
            Teknisi terbaik = null;
            for (Teknisi t : teknisiDAO.ambilTeknisiAktif(c, k)) {
                if (t.bisaMenerima(k) && (terbaik == null || t.getBeban() < terbaik.getBeban())) {
                    terbaik = t;
                }
            }
            if (terbaik == null) {
                throw new TeknisiPenuhException("Tidak ada teknisi tersedia untuk " + k
                        + " (semua sudah menangani 3 tiket atau tidak ada yang aktif). Tiket tetap antre.");
            }
            return terapkanPenugasan(c, tiket, terbaik);
        });
    }

    /** Penugasan manual (alur alternatif 4b): tetap tunduk pada BR-04. */
    public Teknisi tugaskanTeknisi(TiketServis tiket, Teknisi pilihan) throws TeknisiPenuhException {
        wajibStatus(tiket, StatusServis.DITERIMA);
        if (pilihan == null) {
            throw new DataTidakValidException("Teknisi wajib dipilih");
        }
        if (tiket.getTeknisi() != null) {
            throw new DataTidakValidException("Tiket sudah memiliki teknisi");
        }
        KategoriPerangkat k = tiket.getPerangkat().getKategori();
        return dalamTransaksi(c -> {
            Teknisi segar = teknisiDAO.cariById(c, pilihan.getId());
            if (segar == null) {
                throw new DataTidakValidException("Teknisi tidak ditemukan");
            }
            if (!segar.bisaMenerima(k)) {
                throw new TeknisiPenuhException(segar.getNama() + " tidak dapat menerima tiket " + k
                        + " (spesialisasi tidak sesuai, tidak aktif, atau sudah menangani 3 tiket)");
            }
            return terapkanPenugasan(c, tiket, segar);
        });
    }

    private Teknisi terapkanPenugasan(Connection c, TiketServis tiket, Teknisi teknisi) throws SQLException {
        Teknisi teknisiLama = tiket.getTeknisi();
        StatusServis statusLama = tiket.getStatus();
        try {
            tiket.setTeknisi(teknisi);
            tiket.ubahStatus(StatusServis.DIPERIKSA);
            tiketDAO.perbarui(c, tiket);
        } catch (SQLException | RuntimeException e) {
            tiket.setTeknisi(teknisiLama);
            tiket.pulihkanStatus(statusLama);
            throw e;
        }
        teknisi.tambahTiket(tiket);
        return teknisi;
    }

    // UC-06 dan UC-07 Pemeriksaan dan estimasi

    /**
     * Mencatat hasil pemeriksaan dan menghitung estimasi (BR-05):
     * estimasi = (jasa dasar kategori x faktor kerusakan) + total harga suku cadang.
     * Tiket harus DIPERIKSA, atau MENUNGGU_SUKU_CADANG bila ini hitung ulang setelah restock.
     *
     * Bila stok tidak cukup, status tiket disimpan sebagai MENUNGGU_SUKU_CADANG lalu
     * StokTidakCukupException dilempar. Bila cukup, status menjadi MENUNGGU_PERSETUJUAN dan
     * estimasi tersimpan sebagai total biaya tiket. Stok belum berkurang (BR-07).
     * Harga suku cadang diambil ulang dari database sehingga selalu terkini.
     *
     * @param items boleh kosong atau null bila tidak butuh suku cadang
     * @return total estimasi
     */
    public double hitungEstimasi(TiketServis tiket, String diagnosis, TingkatKerusakan tingkat,
                                 List<ItemSukuCadang> items) throws StokTidakCukupException {
        wajibStatus(tiket, StatusServis.DIPERIKSA, StatusServis.MENUNGGU_SUKU_CADANG);
        HasilPemeriksaan hasil = new HasilPemeriksaan(diagnosis, tingkat);
        List<ItemSukuCadang> daftar = items == null ? List.of() : items;

        HasilPemeriksaan pemeriksaanLama = tiket.getPemeriksaan();
        List<ItemSukuCadang> itemLama = new ArrayList<>(tiket.getItems());
        StatusServis statusLama = tiket.getStatus();
        double totalLama = tiket.getTotalBiaya();

        HasilHitung h;
        try {
            h = dalamTransaksi(c -> {
                tiket.setPemeriksaan(hasil);
                tiket.kosongkanItem();
                Map<String, Integer> kebutuhan = new LinkedHashMap<>();
                for (ItemSukuCadang i : daftar) {
                    String kode = i.getSukuCadang().getKode();
                    SukuCadang terkini = sukuDAO.cariByKode(c, kode);
                    if (terkini == null) {
                        throw new DataTidakValidException("Suku cadang " + kode + " tidak ditemukan");
                    }
                    tiket.tambahItem(new ItemSukuCadang(terkini, i.getJumlah()));
                    kebutuhan.merge(kode, i.getJumlah(), Integer::sum);
                }
                tiketDAO.simpanPemeriksaan(c, tiket);
                tiketDAO.simpanItem(c, tiket);

                String kekurangan = cariKekurangan(c, kebutuhan);
                if (kekurangan != null) {
                    if (tiket.getStatus() != StatusServis.MENUNGGU_SUKU_CADANG) {
                        tiket.ubahStatus(StatusServis.MENUNGGU_SUKU_CADANG);
                    }
                    tiketDAO.perbarui(c, tiket);
                    return new HasilHitung(0, kekurangan);
                }
                double total = tiket.hitungEstimasi();
                tiket.setTotalBiaya(total);
                tiket.ubahStatus(StatusServis.MENUNGGU_PERSETUJUAN);
                tiketDAO.perbarui(c, tiket);
                return new HasilHitung(total, null);
            });
        } catch (RuntimeException e) {
            tiket.setPemeriksaan(pemeriksaanLama);
            tiket.kosongkanItem();
            for (ItemSukuCadang i : itemLama) {
                tiket.tambahItem(i);
            }
            tiket.pulihkanStatus(statusLama);
            tiket.setTotalBiaya(totalLama);
            throw e;
        }
        if (h.kekurangan() != null) {
            throw new StokTidakCukupException(h.kekurangan());
        }
        return h.total();
    }

    private record HasilHitung(double total, String kekurangan) {
    }

    /** Mengembalikan pesan kekurangan stok untuk semua suku cadang yang kurang, atau null bila semua cukup. */
    private String cariKekurangan(Connection c, Map<String, Integer> kebutuhan) throws SQLException {
        List<String> pesan = new ArrayList<>();
        for (Map.Entry<String, Integer> e : kebutuhan.entrySet()) {
            SukuCadang s = sukuDAO.cariByKode(c, e.getKey());
            if (!s.cukup(e.getValue())) {
                pesan.add("Stok " + s.getNama() + " tidak cukup (butuh " + e.getValue() + ", sisa " + s.getStok() + ")");
            }
        }
        return pesan.isEmpty() ? null : String.join("; ", pesan);
    }

    // UC-08 Persetujuan estimasi

    /**
     * Pelanggan menyetujui estimasi (BR-06, BR-07). Dalam SATU transaksi: stok semua item dikurangi
     * lalu status menjadi DIPERBAIKI. Bila salah satu stok ternyata kurang, semua perubahan dibatalkan.
     */
    public void setujuiEstimasi(TiketServis tiket) throws StokTidakCukupException {
        wajibStatus(tiket, StatusServis.MENUNGGU_PERSETUJUAN);
        StatusServis statusLama = tiket.getStatus();
        try {
            dalamTransaksi(c -> {
                for (ItemSukuCadang i : tiket.getItems()) {
                    sukuDAO.kurangiStok(c, i.getSukuCadang().getKode(), i.getJumlah());
                }
                tiket.ubahStatus(StatusServis.DIPERBAIKI);
                tiketDAO.perbarui(c, tiket);
                return null;
            });
        } catch (StokTidakCukupException | RuntimeException e) {
            tiket.pulihkanStatus(statusLama);
            throw e;
        }
    }

    /**
     * Membatalkan tiket: pelanggan menolak estimasi atau tiket dibatalkan sebelum DIPERBAIKI (BR-03).
     * Stok tidak berubah karena stok baru berkurang saat estimasi disetujui.
     */
    public void batalkan(TiketServis tiket) {
        if (tiket == null) {
            throw new DataTidakValidException("Tiket wajib dipilih");
        }
        StatusServis statusLama = tiket.getStatus();
        try {
            dalamTransaksi(c -> {
                tiket.ubahStatus(StatusServis.DIBATALKAN);
                tiketDAO.perbarui(c, tiket);
                return null;
            });
        } catch (RuntimeException e) {
            tiket.pulihkanStatus(statusLama);
            throw e;
        }
    }

    // UC-10 Perbarui status perbaikan

    /**
     * Teknisi menyelesaikan perbaikan: DIPERBAIKI menjadi SELESAI dan garansi dibuat (BR-08):
     * smartphone 30 hari, laptop 60 hari, televisi 90 hari, dihitung dari tanggal selesai.
     * Tiket klaim garansi tidak membuat garansi baru (mengembalikan null).
     */
    public Garansi selesaikan(TiketServis tiket) {
        wajibStatus(tiket, StatusServis.DIPERBAIKI);
        StatusServis statusLama = tiket.getStatus();
        LocalDateTime selesaiLama = tiket.getTglSelesai();
        Garansi g;
        try {
            g = dalamTransaksi(c -> {
                tiket.ubahStatus(StatusServis.SELESAI);
                tiketDAO.perbarui(c, tiket);
                if (tiket.isKlaimGaransi()) {
                    return null;
                }
                Garansi baru = Garansi.dariPenyelesaian(tiket.getTglSelesai().toLocalDate(),
                        tiket.getPerangkat().getMasaGaransiHari());
                garansiDAO.simpan(c, tiket.getNoTiket(), baru);
                return baru;
            });
        } catch (RuntimeException e) {
            tiket.pulihkanStatus(statusLama);
            tiket.setTglSelesai(selesaiLama);
            throw e;
        }
        tiket.setGaransi(g);
        if (tiket.getTeknisi() != null) {
            tiket.getTeknisi().selesaikanTiket(tiket);
        }
        return g;
    }

    // UC-11 Pembayaran dan nota

    /** Mencatat pembayaran (tunai atau transfer) untuk tiket SELESAI. */
    public void catatPembayaran(TiketServis tiket, MetodeBayar metode) {
        if (tiket == null) {
            throw new DataTidakValidException("Tiket wajib dipilih");
        }
        boolean bayarLama = tiket.isSudahBayar();
        MetodeBayar metodeLama = tiket.getMetodeBayar();
        try {
            dalamTransaksi(c -> {
                tiket.catatPembayaran(metode);
                tiketDAO.perbarui(c, tiket);
                return null;
            });
        } catch (RuntimeException e) {
            tiket.pulihkanPembayaran(bayarLama, metodeLama);
            throw e;
        }
    }

    /** Pelanggan mengambil perangkat: SELESAI menjadi DIAMBIL. Harus sudah dibayar, kecuali biaya Rp0 (klaim garansi). */
    public void serahkanPerangkat(TiketServis tiket) {
        wajibStatus(tiket, StatusServis.SELESAI);
        if (!tiket.isSudahBayar() && tiket.getTotalBiaya() > 0) {
            throw new DataTidakValidException("Tiket " + tiket.getNoTiket() + " belum dibayar");
        }
        StatusServis statusLama = tiket.getStatus();
        try {
            dalamTransaksi(c -> {
                tiket.ubahStatus(StatusServis.DIAMBIL);
                tiketDAO.perbarui(c, tiket);
                return null;
            });
        } catch (RuntimeException e) {
            tiket.pulihkanStatus(statusLama);
            throw e;
        }
    }

    /** Teks nota untuk ditampilkan atau dicetak di FrmPembayaran. */
    public String buatNota(TiketServis tiket) {
        if (tiket == null) {
            throw new DataTidakValidException("Tiket wajib dipilih");
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append("========== NOTA SERVIS SMARTFIX ==========\n");
        sb.append("No. Tiket   : ").append(tiket.getNoTiket()).append('\n');
        sb.append("Tgl Masuk   : ").append(tiket.getTglMasuk().format(fmt)).append('\n');
        if (tiket.getTglSelesai() != null) {
            sb.append("Tgl Selesai : ").append(tiket.getTglSelesai().format(fmt)).append('\n');
        }
        Pelanggan p = tiket.getPerangkat().getPemilik();
        sb.append("Pelanggan   : ").append(p.getNama()).append(" (").append(p.getNoHp()).append(")\n");
        sb.append("Perangkat   : ").append(tiket.getPerangkat()).append('\n');
        if (tiket.getTeknisi() != null) {
            sb.append("Teknisi     : ").append(tiket.getTeknisi().getNama()).append('\n');
        }
        sb.append("Keluhan     : ").append(tiket.getKeluhan()).append('\n');
        if (tiket.getPemeriksaan() != null) {
            sb.append("Diagnosis   : ").append(tiket.getPemeriksaan().getDiagnosis())
                    .append(" (").append(tiket.getPemeriksaan().getTingkat()).append(")\n");
        }
        sb.append("------------------------------------------\n");
        if (tiket.isKlaimGaransi()) {
            sb.append("Klaim garansi dari tiket ").append(tiket.getIdTiketAsal()).append(", biaya Rp0\n");
        } else if (tiket.getPemeriksaan() != null) {
            sb.append(String.format("%-28s %12s%n", "Biaya jasa", rupiah(tiket.hitungBiayaJasa())));
        }
        for (ItemSukuCadang i : tiket.getItems()) {
            String uraian = i.getSukuCadang().getNama() + " x" + i.getJumlah();
            sb.append(String.format("%-28s %12s%n", uraian, rupiah(i.getSubtotal())));
        }
        sb.append("------------------------------------------\n");
        sb.append(String.format("%-28s %12s%n", "TOTAL", rupiah(tiket.getTotalBiaya())));
        sb.append("Pembayaran  : ").append(tiket.isSudahBayar() ? "LUNAS (" + tiket.getMetodeBayar() + ")" : "BELUM DIBAYAR")
                .append('\n');
        if (tiket.getGaransi() != null) {
            sb.append("Garansi     : ").append(tiket.getGaransi().getTglMulai()).append(" s.d. ")
                    .append(tiket.getGaransi().getTglBerakhir()).append(" (")
                    .append(tiket.getGaransi().getStatus()).append(")\n");
        }
        sb.append("==========================================\n");
        return sb.toString();
    }

    /** Format Rupiah dengan pemisah ribuan titik, tanpa bergantung pada data locale JDK. */
    public static String rupiah(double nilai) {
        return "Rp" + String.format(Locale.ROOT, "%,.0f", nilai).replace(',', '.');
    }

    // UC-12 Klaim garansi

    /** Klaim garansi dengan tanggal klaim hari ini. Lihat versi lengkap di bawah. */
    public TiketServis klaimGaransi(Admin pencatat, TiketServis asal, String keluhanBaru, boolean kerusakanSama) {
        return klaimGaransi(pencatat, asal, keluhanBaru, kerusakanSama, LocalDate.now());
    }

    /**
     * Memproses klaim garansi (BR-09).
     *  - Di luar masa garansi atau garansi sudah diklaim: DataTidakValidException (klaim ditolak,
     *    tawarkan tiket servis baru berbayar lewat buatTiket).
     *  - Dalam masa garansi dan kerusakan sama: dibuat tiket klaim berbiaya Rp0 yang menunjuk tiket asal,
     *    status garansi asal menjadi DIKLAIM.
     *  - Dalam masa garansi tetapi kerusakan berbeda: dibuat tiket servis baru berbayar biasa.
     *
     * @param tanggalKlaim tanggal acuan, berguna untuk pengujian (T-12, T-13)
     */
    public TiketServis klaimGaransi(Admin pencatat, TiketServis asal, String keluhanBaru,
                                    boolean kerusakanSama, LocalDate tanggalKlaim) {
        if (pencatat == null) {
            throw new DataTidakValidException("Admin pencatat wajib diisi");
        }
        if (asal == null || asal.getGaransi() == null) {
            throw new DataTidakValidException("Tiket ini tidak memiliki garansi");
        }
        Garansi g = asal.getGaransi();
        if (g.getStatus() == StatusGaransi.DIKLAIM) {
            throw new DataTidakValidException("Garansi tiket " + asal.getNoTiket() + " sudah pernah diklaim");
        }
        if (!g.masihBerlaku(tanggalKlaim)) {
            throw new DataTidakValidException("Masa garansi sudah berakhir pada " + g.getTglBerakhir()
                    + ". Klaim ditolak, silakan buat tiket servis baru (berbayar).");
        }
        if (!kerusakanSama) {
            return buatTiket(pencatat, asal.getPerangkat(), keluhanBaru);
        }
        TiketServis klaim = dalamTransaksi(c -> {
            TiketServis t = new TiketServis(tiketDAO.buatNomorBaru(c), asal.getPerangkat(), keluhanBaru);
            t.setPencatat(pencatat);
            t.setIdTiketAsal(asal.getNoTiket());
            tiketDAO.simpan(c, t);
            garansiDAO.ubahStatus(c, asal.getNoTiket(), StatusGaransi.DIKLAIM);
            return t;
        });
        g.tandaiDiklaim();
        return klaim;
    }

    /** Menandai garansi AKTIF yang sudah lewat masa berlaku sebagai KEDALUWARSA. Mengembalikan jumlahnya. */
    public int perbaruiGaransiKedaluwarsa() {
        return dalamTransaksi(c -> garansiDAO.kedaluwarsakan(c));
    }

    // UC-09 Suku cadang

    public List<SukuCadang> daftarSukuCadang() {
        return dalamTransaksi(c -> sukuDAO.semua(c));
    }

    public List<SukuCadang> daftarSukuCadang(KategoriPerangkat kategori) {
        return dalamTransaksi(c -> sukuDAO.cariByKategori(c, kategori));
    }

    /** Mengembalikan null bila kode tidak ada. */
    public SukuCadang cariSukuCadang(String kode) {
        return dalamTransaksi(c -> sukuDAO.cariByKode(c, kode));
    }

    public void tambahSukuCadang(SukuCadang s) {
        dalamTransaksi(c -> {
            if (sukuDAO.cariByKode(c, s.getKode()) != null) {
                throw new DataTidakValidException("Kode suku cadang " + s.getKode() + " sudah dipakai");
            }
            sukuDAO.simpan(c, s);
            return null;
        });
    }

    /** Mengubah nama, kategori, dan harga. Stok diubah lewat restock. */
    public void ubahSukuCadang(SukuCadang s) {
        dalamTransaksi(c -> {
            sukuDAO.ubah(c, s);
            return null;
        });
    }

    public void tambahStokSukuCadang(String kode, int jumlah) {
        dalamTransaksi(c -> {
            sukuDAO.tambahStok(c, kode, jumlah);
            return null;
        });
    }

    // Pencarian, dashboard, dan laporan

    /** Mengembalikan null bila nomor tiket tidak ada. Dipakai untuk memuat ulang tiket dari database. */
    public TiketServis muatTiket(String noTiket) {
        return dalamTransaksi(c -> tiketDAO.cariByNo(c, noTiket));
    }

    /** Pencarian berdasarkan sebagian nomor tiket atau nama pelanggan. */
    public List<TiketServis> cariTiket(String kata) {
        return dalamTransaksi(c -> tiketDAO.cari(c, kata == null ? "" : kata.trim()));
    }

    /** Semua tiket, atau hanya satu status bila status tidak null. */
    public List<TiketServis> daftarTiket(StatusServis status) {
        return dalamTransaksi(c -> tiketDAO.daftar(c, status));
    }

    /** Tiket antre untuk FrmPenugasan: DITERIMA dan belum punya teknisi. */
    public List<TiketServis> daftarAntre() {
        return dalamTransaksi(c -> tiketDAO.daftarAntre(c));
    }

    /** Tiket aktif milik teknisi (untuk tampilan teknisi yang login). */
    public List<TiketServis> daftarTiketTeknisi(Teknisi teknisi) {
        return dalamTransaksi(c -> tiketDAO.daftarAktifTeknisi(c, teknisi));
    }

    /** Jumlah tiket per status untuk FrmDashboard. */
    public Map<StatusServis, Integer> ringkasanPerStatus() {
        return dalamTransaksi(c -> tiketDAO.ringkasanPerStatus(c));
    }

    /** Laporan servis (UC-13) per periode; isi idTeknisi untuk laporan per teknisi, atau null untuk semua. */
    public List<TiketServis> laporan(LocalDate dari, LocalDate sampai, String idTeknisi) {
        if (dari == null || sampai == null || sampai.isBefore(dari)) {
            throw new DataTidakValidException("Periode laporan tidak valid");
        }
        return dalamTransaksi(c -> tiketDAO.laporan(c, dari, sampai, idTeknisi));
    }
}
