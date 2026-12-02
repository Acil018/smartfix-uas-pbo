package smartfix.exception;

/**
 * Dilempar saat jumlah suku cadang yang dibutuhkan melebihi stok (BR-07).
 * Checked exception, jadi pemanggil wajib menangani.
 */
public class StokTidakCukupException extends Exception {

    public StokTidakCukupException(String pesan) {
        super(pesan);
    }
}
