package smartfix.exception;

/**
 * Membungkus SQLException dari lapisan DAO agar view cukup menangkap satu exception unchecked
 * dengan pesan yang bisa langsung ditampilkan (misalnya MySQL belum menyala).
 */
public class KesalahanDatabaseException extends RuntimeException {

    public KesalahanDatabaseException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }
}
