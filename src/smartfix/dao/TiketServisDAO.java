package smartfix.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import smartfix.exception.DataTidakValidException;
import smartfix.model.Admin;
import smartfix.model.Garansi;
import smartfix.model.HasilPemeriksaan;
import smartfix.model.ItemSukuCadang;
import smartfix.model.KategoriPerangkat;
import smartfix.model.MetodeBayar;
import smartfix.model.Pelanggan;
import smartfix.model.Perangkat;
import smartfix.model.StatusServis;
import smartfix.model.SukuCadang;
import smartfix.model.Teknisi;
import smartfix.model.TingkatKerusakan;
import smartfix.model.TiketServis;

/**
 * Akses tabel tiket_servis beserta hasil_pemeriksaan, item_suku_cadang, dan garansi milik tiket.
 * Tiket yang dimuat sudah lengkap (perangkat, pemilik, pencatat, teknisi, pemeriksaan, item, garansi).
 * Semua method menerima Connection agar beberapa operasi bisa digabung dalam satu transaksi.
 */
public class TiketServisDAO {

    private static final String SELECT_DASAR =
            "SELECT t.no_tiket, t.keluhan, t.status, t.tgl_masuk, t.tgl_selesai, t.total_biaya, "
            + "t.id_tiket_asal, t.sudah_bayar, t.metode_bayar, "
            + "p.id_perangkat, p.kategori, p.merek, p.model, p.nomor_seri, "
            + "pl.id_pelanggan, pl.nama AS nama_pelanggan, pl.no_hp AS hp_pelanggan, pl.alamat, "
            + "a.id_admin, a.nama AS nama_admin, a.no_hp AS hp_admin, "
            + "a.username AS user_admin, a.password_hash AS pass_admin, "
            + "tk.id_teknisi, tk.nama AS nama_teknisi, tk.no_hp AS hp_teknisi, tk.spesialisasi, "
            + "tk.aktif, tk.username AS user_teknisi, tk.password_hash AS pass_teknisi "
            + "FROM tiket_servis t "
            + "JOIN perangkat p ON p.id_perangkat = t.id_perangkat "
            + "JOIN pelanggan pl ON pl.id_pelanggan = p.id_pelanggan "
            + "JOIN admin a ON a.id_admin = t.id_admin "
            + "LEFT JOIN teknisi tk ON tk.id_teknisi = t.id_teknisi ";

    private static final String URUTAN = " ORDER BY t.tgl_masuk DESC, t.no_tiket DESC";

    /**
     * Membuat nomor tiket berikutnya dengan format TKT-yyMMdd-NNN, misalnya TKT-261201-001.
     * Panjangnya 14 karakter sehingga muat di kolom VARCHAR(15).
     */
    public String buatNomorBaru(Connection c) throws SQLException {
        String awalan = "TKT-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd")) + "-";
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(no_tiket, 12) AS UNSIGNED)), 0) + 1 "
                + "FROM tiket_servis WHERE no_tiket LIKE ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, awalan + "%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return awalan + String.format("%03d", rs.getInt(1));
            }
        }
    }

    /**
     * Menyimpan tiket baru. Perangkat ikut disimpan jika belum punya ID.
     * Pelanggan pemilik dan admin pencatat harus sudah ada di database.
     */
    public void simpan(Connection c, TiketServis tiket) throws SQLException {
        if (tiket.getPencatat() == null) {
            throw new DataTidakValidException("Admin pencatat wajib diisi");
        }
        Perangkat perangkat = tiket.getPerangkat();
        if (perangkat.getIdPerangkat() == 0) {
            new PerangkatDAO().simpan(c, perangkat);
        }
        String sql = "INSERT INTO tiket_servis (no_tiket, id_perangkat, id_admin, id_teknisi, keluhan, status, "
                + "tgl_masuk, tgl_selesai, total_biaya, id_tiket_asal, sudah_bayar, metode_bayar) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tiket.getNoTiket());
            ps.setInt(2, perangkat.getIdPerangkat());
            ps.setString(3, tiket.getPencatat().getId());
            DaoUtil.setStringAtauNull(ps, 4, tiket.getTeknisi() == null ? null : tiket.getTeknisi().getId());
            ps.setString(5, tiket.getKeluhan());
            ps.setString(6, tiket.getStatus().name());
            ps.setTimestamp(7, Timestamp.valueOf(tiket.getTglMasuk()));
            setWaktuAtauNull(ps, 8, tiket.getTglSelesai());
            ps.setDouble(9, tiket.getTotalBiaya());
            DaoUtil.setStringAtauNull(ps, 10, tiket.getIdTiketAsal());
            ps.setBoolean(11, tiket.isSudahBayar());
            DaoUtil.setStringAtauNull(ps, 12, tiket.getMetodeBayar() == null ? null : tiket.getMetodeBayar().name());
            ps.executeUpdate();
        }
    }

    /** Memperbarui teknisi, status, tanggal selesai, total biaya, dan pembayaran milik tiket. */
    public void perbarui(Connection c, TiketServis tiket) throws SQLException {
        String sql = "UPDATE tiket_servis SET id_teknisi = ?, status = ?, tgl_selesai = ?, total_biaya = ?, "
                + "sudah_bayar = ?, metode_bayar = ? WHERE no_tiket = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            DaoUtil.setStringAtauNull(ps, 1, tiket.getTeknisi() == null ? null : tiket.getTeknisi().getId());
            ps.setString(2, tiket.getStatus().name());
            setWaktuAtauNull(ps, 3, tiket.getTglSelesai());
            ps.setDouble(4, tiket.getTotalBiaya());
            ps.setBoolean(5, tiket.isSudahBayar());
            DaoUtil.setStringAtauNull(ps, 6, tiket.getMetodeBayar() == null ? null : tiket.getMetodeBayar().name());
            ps.setString(7, tiket.getNoTiket());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Tiket " + tiket.getNoTiket() + " tidak ditemukan");
            }
        }
    }

    /** Menyimpan hasil pemeriksaan (menimpa jika sudah ada, karena relasinya satu ke satu). */
    public void simpanPemeriksaan(Connection c, TiketServis tiket) throws SQLException {
        HasilPemeriksaan h = tiket.getPemeriksaan();
        if (h == null) {
            throw new DataTidakValidException("Hasil pemeriksaan belum diinput");
        }
        String sql = "INSERT INTO hasil_pemeriksaan (no_tiket, diagnosis, tingkat_kerusakan, biaya_jasa) "
                + "VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE diagnosis = VALUES(diagnosis), "
                + "tingkat_kerusakan = VALUES(tingkat_kerusakan), biaya_jasa = VALUES(biaya_jasa)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tiket.getNoTiket());
            ps.setString(2, h.getDiagnosis());
            ps.setString(3, h.getTingkat().name());
            ps.setDouble(4, tiket.hitungBiayaJasa());
            ps.executeUpdate();
        }
    }

    /** Menyimpan daftar item suku cadang milik tiket (menggantikan daftar lama). Stok tidak diubah di sini. */
    public void simpanItem(Connection c, TiketServis tiket) throws SQLException {
        try (PreparedStatement hapus = c.prepareStatement("DELETE FROM item_suku_cadang WHERE no_tiket = ?")) {
            hapus.setString(1, tiket.getNoTiket());
            hapus.executeUpdate();
        }
        String sql = "INSERT INTO item_suku_cadang (no_tiket, kode_suku_cadang, jumlah, harga_satuan) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (ItemSukuCadang i : tiket.getItems()) {
                ps.setString(1, tiket.getNoTiket());
                ps.setString(2, i.getSukuCadang().getKode());
                ps.setInt(3, i.getJumlah());
                ps.setDouble(4, i.getHargaSatuan());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Mengembalikan null jika nomor tiket tidak ada. */
    public TiketServis cariByNo(Connection c, String noTiket) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(noTiket);
        List<TiketServis> hasil = ambilDaftar(c, "WHERE t.no_tiket = ?", p, null);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    /** Pencarian berdasarkan sebagian nomor tiket atau nama pelanggan. */
    public List<TiketServis> cari(Connection c, String kata) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add("%" + kata + "%");
        p.add("%" + kata + "%");
        return ambilDaftar(c, "WHERE t.no_tiket LIKE ? OR pl.nama LIKE ?", p, null);
    }

    /** Semua tiket, atau hanya satu status jika status tidak null. */
    public List<TiketServis> daftar(Connection c, StatusServis status) throws SQLException {
        if (status == null) {
            return ambilDaftar(c, "", new ArrayList<>(), null);
        }
        List<Object> p = new ArrayList<>();
        p.add(status.name());
        return ambilDaftar(c, "WHERE t.status = ?", p, null);
    }

    /** Tiket antre untuk penugasan: berstatus DITERIMA dan belum punya teknisi (UC-05). */
    public List<TiketServis> daftarAntre(Connection c) throws SQLException {
        return ambilDaftar(c, "WHERE t.status = 'DITERIMA' AND t.id_teknisi IS NULL", new ArrayList<>(), null);
    }

    /** Tiket aktif milik satu teknisi (menentukan bebannya, BR-04). */
    public List<TiketServis> daftarAktifTeknisi(Connection c, Teknisi teknisi) throws SQLException {
        StringBuilder in = new StringBuilder();
        for (StatusServis s : StatusServis.values()) {
            if (s.isTiketAktif()) {
                if (in.length() > 0) {
                    in.append(", ");
                }
                in.append('\'').append(s.name()).append('\'');
            }
        }
        List<Object> p = new ArrayList<>();
        p.add(teknisi.getId());
        return ambilDaftar(c, "WHERE t.id_teknisi = ? AND t.status IN (" + in + ")", p, teknisi);
    }

    /** Jumlah tiket per status untuk dashboard. Semua status selalu ada, nilai 0 bila kosong. */
    public Map<StatusServis, Integer> ringkasanPerStatus(Connection c) throws SQLException {
        Map<StatusServis, Integer> hasil = new EnumMap<>(StatusServis.class);
        for (StatusServis s : StatusServis.values()) {
            hasil.put(s, 0);
        }
        String sql = "SELECT status, COUNT(*) AS jumlah FROM tiket_servis GROUP BY status";
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                hasil.put(StatusServis.valueOf(rs.getString("status")), rs.getInt("jumlah"));
            }
        }
        return hasil;
    }

    /**
     * Laporan servis (UC-13): tiket yang masuk antara dua tanggal (keduanya ikut dihitung).
     * Isi idTeknisi untuk laporan per teknisi, atau null untuk semua teknisi.
     */
    public List<TiketServis> laporan(Connection c, LocalDate dari, LocalDate sampai, String idTeknisi)
            throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(Timestamp.valueOf(dari.atStartOfDay()));
        p.add(Timestamp.valueOf(sampai.plusDays(1).atStartOfDay()));
        String kondisi = "WHERE t.tgl_masuk >= ? AND t.tgl_masuk < ?";
        if (idTeknisi != null) {
            kondisi += " AND t.id_teknisi = ?";
            p.add(idTeknisi);
        }
        return ambilDaftar(c, kondisi, p, null);
    }

    // Pembantu internal

    private List<TiketServis> ambilDaftar(Connection c, String kondisi, List<Object> params, Teknisi teknisiTetap)
            throws SQLException {
        List<TiketServis> hasil = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT_DASAR + kondisi + URUTAN)) {
            for (int i = 0; i < params.size(); i++) {
                Object v = params.get(i);
                if (v instanceof Timestamp ts) {
                    ps.setTimestamp(i + 1, ts);
                } else {
                    ps.setString(i + 1, String.valueOf(v));
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(muat(rs, teknisiTetap));
                }
            }
        }
        for (TiketServis t : hasil) {
            lengkapi(c, t);
        }
        return hasil;
    }

    private static TiketServis muat(ResultSet rs, Teknisi teknisiTetap) throws SQLException {
        Pelanggan pemilik = new Pelanggan(rs.getString("id_pelanggan"), rs.getString("nama_pelanggan"),
                rs.getString("hp_pelanggan"), rs.getString("alamat"));
        Perangkat perangkat = Perangkat.buat(KategoriPerangkat.valueOf(rs.getString("kategori")),
                rs.getString("merek"), rs.getString("model"), rs.getString("nomor_seri"), pemilik);
        perangkat.setIdPerangkat(rs.getInt("id_perangkat"));

        TiketServis tiket = new TiketServis(rs.getString("no_tiket"), perangkat, rs.getString("keluhan"));
        tiket.pulihkanStatus(StatusServis.valueOf(rs.getString("status")));
        tiket.setTglMasuk(rs.getTimestamp("tgl_masuk").toLocalDateTime());
        Timestamp selesai = rs.getTimestamp("tgl_selesai");
        tiket.setTglSelesai(selesai == null ? null : selesai.toLocalDateTime());
        tiket.setTotalBiaya(rs.getDouble("total_biaya"));
        tiket.setIdTiketAsal(rs.getString("id_tiket_asal"));
        String metode = rs.getString("metode_bayar");
        tiket.pulihkanPembayaran(rs.getBoolean("sudah_bayar"), metode == null ? null : MetodeBayar.valueOf(metode));
        tiket.setPencatat(new Admin(rs.getString("id_admin"), rs.getString("nama_admin"),
                rs.getString("hp_admin"), rs.getString("user_admin"), rs.getString("pass_admin")));

        if (teknisiTetap != null) {
            tiket.setTeknisi(teknisiTetap);
        } else if (rs.getString("id_teknisi") != null) {
            tiket.setTeknisi(new Teknisi(rs.getString("id_teknisi"), rs.getString("nama_teknisi"),
                    rs.getString("hp_teknisi"), KategoriPerangkat.valueOf(rs.getString("spesialisasi")),
                    rs.getString("user_teknisi"), rs.getString("pass_teknisi"), rs.getBoolean("aktif")));
        }
        return tiket;
    }

    /** Memuat bagian yang disimpan di tabel lain: pemeriksaan, item suku cadang, dan garansi. */
    private static void lengkapi(Connection c, TiketServis tiket) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT diagnosis, tingkat_kerusakan FROM hasil_pemeriksaan WHERE no_tiket = ?")) {
            ps.setString(1, tiket.getNoTiket());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tiket.setPemeriksaan(new HasilPemeriksaan(rs.getString("diagnosis"),
                            TingkatKerusakan.valueOf(rs.getString("tingkat_kerusakan"))));
                }
            }
        }
        String sqlItem = "SELECT i.jumlah, i.harga_satuan, s.kode, s.nama, s.kategori, s.harga, s.stok "
                + "FROM item_suku_cadang i JOIN suku_cadang s ON s.kode = i.kode_suku_cadang "
                + "WHERE i.no_tiket = ? ORDER BY i.id";
        try (PreparedStatement ps = c.prepareStatement(sqlItem)) {
            ps.setString(1, tiket.getNoTiket());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SukuCadang s = new SukuCadang(rs.getString("kode"), rs.getString("nama"),
                            DaoUtil.kategoriAtauNull(rs.getString("kategori")),
                            rs.getDouble("harga"), rs.getInt("stok"));
                    tiket.tambahItem(new ItemSukuCadang(s, rs.getInt("jumlah"), rs.getDouble("harga_satuan")));
                }
            }
        }
        Garansi g = new GaransiDAO().cariByTiket(c, tiket.getNoTiket());
        tiket.setGaransi(g);
    }

    private static void setWaktuAtauNull(PreparedStatement ps, int indeks, LocalDateTime waktu)
            throws SQLException {
        if (waktu == null) {
            ps.setNull(indeks, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(indeks, Timestamp.valueOf(waktu));
        }
    }
}
