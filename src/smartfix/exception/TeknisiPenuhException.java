package smartfix.exception;

/**
 * Dilempar saat tidak ada teknisi yang sesuai spesialisasi
 * atau semua teknisi sudah menangani 3 tiket aktif (BR-04).
 * Checked exception.
 */
public class TeknisiPenuhException extends Exception {

    public TeknisiPenuhException(String pesan) {
        super(pesan);
    }
}
