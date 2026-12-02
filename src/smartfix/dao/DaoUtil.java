package smartfix.dao;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import smartfix.model.KategoriPerangkat;

/** Fungsi bantu kecil yang dipakai bersama oleh kelas DAO. */
final class DaoUtil {

    private DaoUtil() {
    }

    static void setStringAtauNull(PreparedStatement ps, int indeks, String nilai) throws SQLException {
        if (nilai == null) {
            ps.setNull(indeks, Types.VARCHAR);
        } else {
            ps.setString(indeks, nilai);
        }
    }

    static KategoriPerangkat kategoriAtauNull(String teks) {
        return teks == null ? null : KategoriPerangkat.valueOf(teks);
    }
}
