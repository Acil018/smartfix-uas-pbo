package smartfix.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import smartfix.model.Pelanggan;

/** Akses tabel pelanggan (UC-02). Semua method menerima Connection dari pemanggil. */
public class PelangganDAO {

    /** Membuat ID berikutnya dengan format PLG001, PLG002, dan seterusnya. */
    public String buatIdBaru(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(id_pelanggan, 4) AS UNSIGNED)), 0) + 1 FROM pelanggan";
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return String.format("PLG%03d", rs.getInt(1));
        }
    }

    public void simpan(Connection c, Pelanggan p) throws SQLException {
        String sql = "INSERT INTO pelanggan (id_pelanggan, nama, no_hp, alamat) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getId());
            ps.setString(2, p.getNama());
            ps.setString(3, p.getNoHp());
            DaoUtil.setStringAtauNull(ps, 4, p.getAlamat());
            ps.executeUpdate();
        }
    }

    public void ubah(Connection c, Pelanggan p) throws SQLException {
        String sql = "UPDATE pelanggan SET nama = ?, no_hp = ?, alamat = ? WHERE id_pelanggan = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getNama());
            ps.setString(2, p.getNoHp());
            DaoUtil.setStringAtauNull(ps, 3, p.getAlamat());
            ps.setString(4, p.getId());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Pelanggan " + p.getId() + " tidak ditemukan");
            }
        }
    }

    /** Mengembalikan null jika tidak ada. */
    public Pelanggan cariById(Connection c, String id) throws SQLException {
        String sql = "SELECT id_pelanggan, nama, no_hp, alamat FROM pelanggan WHERE id_pelanggan = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? dariBaris(rs) : null;
            }
        }
    }

    /** Pencarian berdasarkan sebagian ID, nama, atau nomor HP. */
    public List<Pelanggan> cari(Connection c, String kata) throws SQLException {
        String sql = "SELECT id_pelanggan, nama, no_hp, alamat FROM pelanggan "
            + "WHERE id_pelanggan LIKE ? OR nama LIKE ? OR no_hp LIKE ? ORDER BY id_pelanggan DESC";
        String pola = "%" + kata + "%";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);
            try (ResultSet rs = ps.executeQuery()) {
                List<Pelanggan> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(dariBaris(rs));
                }
                return hasil;
            }
        }
    }

    public List<Pelanggan> semua(Connection c) throws SQLException {
        String sql = "SELECT id_pelanggan, nama, no_hp, alamat FROM pelanggan ORDER BY id_pelanggan DESC";
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            List<Pelanggan> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(dariBaris(rs));
            }
            return hasil;
        }
    }

    private static Pelanggan dariBaris(ResultSet rs) throws SQLException {
        return new Pelanggan(rs.getString("id_pelanggan"), rs.getString("nama"),
                rs.getString("no_hp"), rs.getString("alamat"));
    }
}
