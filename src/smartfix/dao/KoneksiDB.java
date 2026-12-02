package smartfix.dao;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Penyedia koneksi JDBC ke db_smartfix.
 * Default cocok untuk Laragon (host localhost, user root, tanpa password).
 * Untuk mengubahnya, buat file config.properties di folder project (lihat config.properties.example).
 * File config.properties sudah diabaikan Git sehingga kredensial tidak ikut ter-commit.
 */
public final class KoneksiDB {

    private static final String URL_DEFAULT =
            "jdbc:mysql://localhost:3306/db_smartfix?sslMode=DISABLED&allowPublicKeyRetrieval=true";
    private static final String USER_DEFAULT = "root";
    private static final String PASSWORD_DEFAULT = "";

    private static final Properties CONFIG = muatConfig();

    private KoneksiDB() {
    }

    private static Properties muatConfig() {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("config.properties")) {
            p.load(in);
        } catch (IOException e) {
            // File tidak ada: pakai nilai default.
        }
        return p;
    }

    /** Membuka koneksi baru. Pemanggil wajib menutupnya (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                CONFIG.getProperty("db.url", URL_DEFAULT),
                CONFIG.getProperty("db.user", USER_DEFAULT),
                CONFIG.getProperty("db.password", PASSWORD_DEFAULT));
    }

    /** Uji koneksi: klik kanan file ini di NetBeans lalu Run File. */
    public static void main(String[] args) {
        try (Connection c = getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM suku_cadang")) {
            rs.next();
            System.out.println("Koneksi berhasil. Jumlah baris suku_cadang: " + rs.getInt(1));
        } catch (SQLException e) {
            System.out.println("Koneksi GAGAL: " + e.getMessage());
        }
    }
}
