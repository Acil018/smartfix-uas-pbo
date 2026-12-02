package smartfix.exception;

/**
 * Dilempar saat data masukan melanggar aturan bisnis (BR-01, BR-02, BR-03).
 * Unchecked (RuntimeException) karena dipakai di setter dan constructor
 * yang tidak mendeklarasikan throws.
 */
public class DataTidakValidException extends RuntimeException {

    public DataTidakValidException(String pesan) {
        super(pesan);
    }
}
