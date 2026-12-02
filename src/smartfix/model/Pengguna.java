package smartfix.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import smartfix.exception.DataTidakValidException;

/**
 * Superclass abstrak untuk Pelanggan, Admin, dan Teknisi.
 * Menerapkan Abstraction (getPeran abstract) dan Encapsulation (atribut private, setNoHp tervalidasi).
 */
public abstract class Pengguna {

    private String id;
    private String nama;
    private String noHp;

    public Pengguna(String id, String nama, String noHp) {
        if (id == null || id.isBlank()) {
            throw new DataTidakValidException("ID tidak boleh kosong");
        }
        if (nama == null || nama.isBlank()) {
            throw new DataTidakValidException("Nama tidak boleh kosong");
        }
        this.id = id;
        this.nama = nama;
        setNoHp(noHp);
    }

    /** BR-02: nomor HP hanya angka, 10 sampai 13 digit. */
    public void setNoHp(String noHp) {
        if (noHp == null || !noHp.matches("\\d{10,13}")) {
            throw new DataTidakValidException("Nomor HP harus 10-13 digit angka");
        }
        this.noHp = noHp;
    }

    public void setNama(String nama) {
        if (nama == null || nama.isBlank()) {
            throw new DataTidakValidException("Nama tidak boleh kosong");
        }
        this.nama = nama;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public String getNoHp() { return noHp; }

    public abstract String getPeran();

    /** Hash SHA-256 (heksadesimal huruf kecil) untuk penyimpanan password (NFR-03). */
    public static String hash(String teks) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hasil = md.digest(teks.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hasil) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    @Override
    public String toString() {
        return nama;
    }
}
