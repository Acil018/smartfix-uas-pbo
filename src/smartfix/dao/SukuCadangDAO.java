package smartfix.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.StokTidakCukupException;
import smartfix.model.KategoriPerangkat;
import smartfix.model.SukuCadang;

/** Akses tabel suku_cadang (UC-09). Pengurangan stok dijaga langsung di SQL agar tidak pernah negatif. */
public class SukuCadangDAO {

    private static final String SELECT = "SELECT kode, nama, kategori, harga, stok FROM suku_cadang ";

    public List<SukuCadang> semua(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(SELECT + "ORDER BY kode")) {
            return dariSemuaBaris(rs);
        }
    }

    /** Daftar suku cadang untuk satu kategori perangkat (dipakai form pemeriksaan). */
    public List<SukuCadang> cariByKategori(Connection c, KategoriPerangkat kategori) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE kategori = ? ORDER BY kode")) {
            ps.setString(1, kategori.name());
            try (ResultSet rs = ps.executeQuery()) {
                return dariSemuaBaris(rs);
            }
        }
    }

    /** Mengembalikan null jika kode tidak ada. */
    public SukuCadang cariByKode(Connection c, String kode) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE kode = ?")) {
            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? dariBaris(rs) : null;
            }
        }
    }

    public void simpan(Connection c, SukuCadang s) throws SQLException {
        String sql = "INSERT INTO suku_cadang (kode, nama, kategori, harga, stok) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getKode());
            ps.setString(2, s.getNama());
            DaoUtil.setStringAtauNull(ps, 3, s.getKategori() == null ? null : s.getKategori().name());
            ps.setDouble(4, s.getHarga());
            ps.setInt(5, s.getStok());
            ps.executeUpdate();
        }
    }

    /** Mengubah nama, kategori, dan harga. Stok diubah lewat tambahStok atau kurangiStok. */
    public void ubah(Connection c, SukuCadang s) throws SQLException {
        String sql = "UPDATE suku_cadang SET nama = ?, kategori = ?, harga = ? WHERE kode = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getNama());
            DaoUtil.setStringAtauNull(ps, 2, s.getKategori() == null ? null : s.getKategori().name());
            ps.setDouble(3, s.getHarga());
            ps.setString(4, s.getKode());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Suku cadang " + s.getKode() + " tidak ditemukan");
            }
        }
    }

    /** Memeriksa ketersediaan stok (BR-07). Mengembalikan data suku cadang bila cukup. */
    public SukuCadang cekStok(Connection c, String kode, int jumlah)
            throws SQLException, StokTidakCukupException {
        SukuCadang s = cariByKode(c, kode);
        if (s == null) {
            throw new DataTidakValidException("Suku cadang " + kode + " tidak ditemukan");
        }
        if (!s.cukup(jumlah)) {
            throw new StokTidakCukupException("Stok " + s.getNama() + " tidak cukup (sisa " + s.getStok() + ")");
        }
        return s;
    }

    /** Mengurangi stok di database. Dipakai saat estimasi disetujui (BR-07). */
    public void kurangiStok(Connection c, String kode, int jumlah)
            throws SQLException, StokTidakCukupException {
        if (jumlah <= 0) {
            throw new DataTidakValidException("Jumlah harus lebih dari 0");
        }
        String sql = "UPDATE suku_cadang SET stok = stok - ? WHERE kode = ? AND stok >= ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, jumlah);
            ps.setString(2, kode);
            ps.setInt(3, jumlah);
            if (ps.executeUpdate() == 0) {
                // Tidak ada baris yang berubah: kode salah atau stok kurang. Cari tahu mana yang terjadi.
                cekStok(c, kode, jumlah);
            }
        }
    }

    /** Restock oleh admin. */
    public void tambahStok(Connection c, String kode, int jumlah) throws SQLException {
        if (jumlah <= 0) {
            throw new DataTidakValidException("Jumlah restock harus lebih dari 0");
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE suku_cadang SET stok = stok + ? WHERE kode = ?")) {
            ps.setInt(1, jumlah);
            ps.setString(2, kode);
            if (ps.executeUpdate() != 1) {
                throw new DataTidakValidException("Suku cadang " + kode + " tidak ditemukan");
            }
        }
    }

    private static List<SukuCadang> dariSemuaBaris(ResultSet rs) throws SQLException {
        List<SukuCadang> hasil = new ArrayList<>();
        while (rs.next()) {
            hasil.add(dariBaris(rs));
        }
        return hasil;
    }

    private static SukuCadang dariBaris(ResultSet rs) throws SQLException {
        return new SukuCadang(rs.getString("kode"), rs.getString("nama"),
                DaoUtil.kategoriAtauNull(rs.getString("kategori")),
                rs.getDouble("harga"), rs.getInt("stok"));
    }
}
