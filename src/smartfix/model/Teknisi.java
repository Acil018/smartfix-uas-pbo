package smartfix.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pelaksana perbaikan. Memiliki spesialisasi dan beban maksimal 3 tiket aktif (BR-04).
 * Hubungan dengan TiketServis adalah Aggregation: tiket tetap ada tanpa teknisi tertentu.
 */
public class Teknisi extends Pengguna {

    private static final int BATAS_TIKET = 3;

    private KategoriPerangkat spesialisasi;
    private List<TiketServis> tiketAktif = new ArrayList<>();
    private boolean aktif = true;
    private String username;
    private String passwordHash;

    public Teknisi(String id, String nama, String noHp, KategoriPerangkat spesialisasi) {
        super(id, nama, noHp);
        this.spesialisasi = spesialisasi;
    }

    /** Constructor lengkap, dipakai DAO saat memuat data dari database. */
    public Teknisi(String id, String nama, String noHp, KategoriPerangkat spesialisasi,
                   String username, String passwordHash, boolean aktif) {
        this(id, nama, noHp, spesialisasi);
        this.username = username;
        this.passwordHash = passwordHash;
        this.aktif = aktif;
    }

    public boolean bisaMenerima(KategoriPerangkat k) {
        return aktif && spesialisasi == k && tiketAktif.size() < BATAS_TIKET;
    }

    public int getBeban() { return tiketAktif.size(); }

    public void tambahTiket(TiketServis t) { tiketAktif.add(t); }

    public void selesaikanTiket(TiketServis t) { tiketAktif.remove(t); }

    public List<TiketServis> getTiketAktif() {
        return Collections.unmodifiableList(tiketAktif);
    }

    public KategoriPerangkat getSpesialisasi() { return spesialisasi; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }

    public boolean verifikasiLogin(String user, String pass) {
        return username != null && passwordHash != null
                && user != null && pass != null
                && username.equals(user)
                && passwordHash.equals(hash(pass));
    }

    @Override
    public String getPeran() { return "Teknisi"; }
}
