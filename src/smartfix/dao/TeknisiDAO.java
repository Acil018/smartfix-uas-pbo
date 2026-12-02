package smartfix.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import smartfix.exception.DataTidakValidException;
import smartfix.model.KategoriPerangkat;
import smartfix.model.Teknisi;
import smartfix.model.TiketServis;

/**
 * Akses tabel teknisi (UC-04, UC-05). Teknisi yang dimuat sudah terisi daftar tiket aktifnya
 * (diambil dari database), sehingga getBeban() dan bisaMenerima() langsung akurat.
 */
public class TeknisiDAO {

    private static final String SELECT =
            "SELECT id_teknisi, nama, no_hp, spesialisasi, aktif, username, password_hash FROM teknisi ";

    /** Teknisi aktif untuk satu kategori, lengkap dengan bebannya (dipakai penugasan otomatis). */
    public List<Teknisi> ambilTeknisiAktif(Connection c, KategoriPerangkat kategori) throws SQLException {
        List<Teknisi> hasil = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                SELECT + "WHERE aktif = TRUE AND spesialisasi = ? ORDER BY id_teknisi")) {
            ps.setString(1, kategori.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(dariBaris(rs));
                }
            }
        }
        for (Teknisi t : hasil) {
            isiBeban(c, t);
        }
        return hasil;
    }

    /** Semua teknisi (aktif maupun tidak), lengkap dengan bebannya. */
    public List<Teknisi> semua(Connection c) throws SQLException {
        List<Teknisi> hasil = new ArrayList<>();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(SELECT + "ORDER BY id_teknisi")) {
            while (rs.next()) {
                hasil.add(dariBaris(rs));
            }
        }
        for (Teknisi t : hasil) {
            isiBeban(c, t);
        }
        return hasil;
    }

    /** Mengembalikan null jika tidak ada. */
    public Teknisi cariById(Connection c, String id) throws SQLException {
        return cariSatu(c, "WHERE id_teknisi = ?", id);
    }

    /** Dipakai login. Mengembalikan null jika username tidak ada. */
    public Teknisi cariByUsername(Connection c, String username) throws SQLException {
        return cariSatu(c, "WHERE username = ?", username);
    }

    /** Membuat ID berikutnya dengan format TEK01, TEK02, dan seterusnya. */
    public String buatIdBaru(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(id_teknisi, 4) AS UNSIGNED)), 0) + 1 FROM teknisi";
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return String.format("TEK%02d", rs.getInt(1));
        }
    }

    public void simpan(Connection c, Teknisi t) throws SQLException {
        if (t.getUsername() == null || t.getPasswordHash() == null) {
            throw new DataTidakValidException("Username dan password teknisi wajib diisi");
        }
        String sql = "INSERT INTO teknisi (id_teknisi, nama, no_hp, spesialisasi, aktif, username, password_hash) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getId());
            ps.setString(2, t.getNama());
            ps.setString(3, t.getNoHp());
            ps.setString(4, t.getSpesialisasi().name());
            ps.setBoolean(5, t.isAktif());
            ps.setString(6, t.getUsername());
            ps.setString(7, t.getPasswordHash());
            ps.executeUpdate();
        }
    }

    /** Mengubah nama, nomor HP, spesialisasi, dan status aktif. Login tidak diubah di sini. */
    public void ubah(Connection c, Teknisi t) throws SQLException {
        String sql = "UPDATE teknisi SET nama = ?, no_hp = ?, spesialisasi = ?, aktif = ? WHERE id_teknisi = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getNama());
            ps.setString(2, t.getNoHp());
            ps.setString(3, t.getSpesialisasi().name());
            ps.setBoolean(4, t.isAktif());
            ps.setString(5, t.getId());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Teknisi " + t.getId() + " tidak ditemukan");
            }
        }
    }

    private Teknisi cariSatu(Connection c, String kondisi, String nilai) throws SQLException {
        Teknisi t = null;
        try (PreparedStatement ps = c.prepareStatement(SELECT + kondisi)) {
            ps.setString(1, nilai);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    t = dariBaris(rs);
                }
            }
        }
        if (t != null) {
            isiBeban(c, t);
        }
        return t;
    }

    private void isiBeban(Connection c, Teknisi t) throws SQLException {
        for (TiketServis tiket : new TiketServisDAO().daftarAktifTeknisi(c, t)) {
            t.tambahTiket(tiket);
        }
    }

    private static Teknisi dariBaris(ResultSet rs) throws SQLException {
        return new Teknisi(rs.getString("id_teknisi"), rs.getString("nama"), rs.getString("no_hp"),
                KategoriPerangkat.valueOf(rs.getString("spesialisasi")),
                rs.getString("username"), rs.getString("password_hash"), rs.getBoolean("aktif"));
    }
}
