package smartfix.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.ResultSet;
import smartfix.model.Garansi;
import smartfix.model.StatusGaransi;

/** Akses tabel garansi (UC-12). Satu tiket memiliki paling banyak satu garansi. */
public class GaransiDAO {

    public void simpan(Connection c, String noTiket, Garansi g) throws SQLException {
        String sql = "INSERT INTO garansi (no_tiket, tgl_mulai, tgl_berakhir, status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, noTiket);
            ps.setDate(2, Date.valueOf(g.getTglMulai()));
            ps.setDate(3, Date.valueOf(g.getTglBerakhir()));
            ps.setString(4, g.getStatus().name());
            ps.executeUpdate();
        }
    }

    /** Mengembalikan null jika tiket belum memiliki garansi. */
    public Garansi cariByTiket(Connection c, String noTiket) throws SQLException {
        String sql = "SELECT tgl_mulai, tgl_berakhir, status FROM garansi WHERE no_tiket = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, noTiket);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Garansi(rs.getDate("tgl_mulai").toLocalDate(),
                        rs.getDate("tgl_berakhir").toLocalDate(),
                        StatusGaransi.valueOf(rs.getString("status")));
            }
        }
    }

    public void ubahStatus(Connection c, String noTiket, StatusGaransi status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE garansi SET status = ? WHERE no_tiket = ?")) {
            ps.setString(1, status.name());
            ps.setString(2, noTiket);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Garansi untuk tiket " + noTiket + " tidak ditemukan");
            }
        }
    }

    /** Menandai garansi AKTIF yang sudah lewat tanggal berakhir sebagai KEDALUWARSA. Mengembalikan jumlah baris. */
    public int kedaluwarsakan(Connection c) throws SQLException {
        String sql = "UPDATE garansi SET status = 'KEDALUWARSA' WHERE status = 'AKTIF' AND tgl_berakhir < CURDATE()";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }
}
