package smartfix.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import smartfix.model.KategoriPerangkat;
import smartfix.model.Pelanggan;
import smartfix.model.Perangkat;

/** Akses tabel perangkat. Pelanggan pemilik harus sudah tersimpan lebih dulu. */
public class PerangkatDAO {

    /** Menyimpan perangkat dan mengisi ID hasil auto increment ke objeknya. */
    public void simpan(Connection c, Perangkat p) throws SQLException {
        String sql = "INSERT INTO perangkat (id_pelanggan, kategori, merek, model, nomor_seri) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getPemilik().getId());
            ps.setString(2, p.getKategori().name());
            ps.setString(3, p.getMerek());
            ps.setString(4, p.getModel());
            DaoUtil.setStringAtauNull(ps, 5, p.getNomorSeri());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setIdPerangkat(keys.getInt(1));
                }
            }
        }
    }

    /** Daftar perangkat milik satu pelanggan. */
    public List<Perangkat> cariByPelanggan(Connection c, Pelanggan pemilik) throws SQLException {
        String sql = "SELECT id_perangkat, kategori, merek, model, nomor_seri FROM perangkat "
                + "WHERE id_pelanggan = ? ORDER BY id_perangkat";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, pemilik.getId());
            try (ResultSet rs = ps.executeQuery()) {
                List<Perangkat> hasil = new ArrayList<>();
                while (rs.next()) {
                    Perangkat p = Perangkat.buat(KategoriPerangkat.valueOf(rs.getString("kategori")),
                            rs.getString("merek"), rs.getString("model"), rs.getString("nomor_seri"), pemilik);
                    p.setIdPerangkat(rs.getInt("id_perangkat"));
                    hasil.add(p);
                }
                return hasil;
            }
        }
    }
}
