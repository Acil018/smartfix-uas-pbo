package smartfix.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import smartfix.model.Admin;

/** Akses tabel admin, terutama untuk login (UC-01). */
public class AdminDAO {

    /** Mengembalikan null jika username tidak ada. */
    public Admin cariByUsername(Connection c, String username) throws SQLException {
        String sql = "SELECT id_admin, nama, no_hp, username, password_hash FROM admin WHERE username = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Admin(rs.getString("id_admin"), rs.getString("nama"), rs.getString("no_hp"),
                        rs.getString("username"), rs.getString("password_hash"));
            }
        }
    }
}
