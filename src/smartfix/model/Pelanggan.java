package smartfix.model;

/** Pemilik perangkat dan penerima layanan. Tidak login ke sistem. */
public class Pelanggan extends Pengguna {

    private String alamat;

    public Pelanggan(String id, String nama, String noHp, String alamat) {
        super(id, nama, noHp);
        this.alamat = alamat;
    }

    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    @Override
    public String getPeran() { return "Pelanggan"; }
}
