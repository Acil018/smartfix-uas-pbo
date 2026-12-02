package smartfix.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import smartfix.exception.DataTidakValidException;

/**
 * Kelas inti: satu tiket mewakili satu proses servis.
 * Composition dengan ItemSukuCadang dan HasilPemeriksaan,
 * association dengan Perangkat, Teknisi, Admin, dan Garansi.
 */
public class TiketServis {

    private String noTiket;
    private String keluhan;
    private StatusServis status = StatusServis.DITERIMA;
    private LocalDateTime tglMasuk;
    private LocalDateTime tglSelesai;
    private double totalBiaya;
    private Perangkat perangkat;
    private Admin pencatat;
    private Teknisi teknisi;
    private List<ItemSukuCadang> items = new ArrayList<>();
    private HasilPemeriksaan pemeriksaan;
    private Garansi garansi;
    private String idTiketAsal;
    private boolean sudahBayar;
    private MetodeBayar metodeBayar;

    /** BR-01: tiket wajib memiliki perangkat (beserta pemilik) dan keluhan yang tidak kosong. */
    public TiketServis(String noTiket, Perangkat perangkat, String keluhan) {
        if (noTiket == null || noTiket.isBlank()) {
            throw new DataTidakValidException("Nomor tiket tidak boleh kosong");
        }
        if (perangkat == null) {
            throw new DataTidakValidException("Data perangkat wajib diisi");
        }
        if (keluhan == null || keluhan.isBlank()) {
            throw new DataTidakValidException("Keluhan tidak boleh kosong");
        }
        this.noTiket = noTiket;
        this.perangkat = perangkat;
        this.keluhan = keluhan;
        this.tglMasuk = LocalDateTime.now();
    }

    /** BR-03: perpindahan status harus berurutan. */
    public void ubahStatus(StatusServis s) {
        if (s == null || !status.bolehKe(s)) {
            throw new DataTidakValidException(
                    "Status tidak boleh berubah dari " + status + " ke " + s);
        }
        this.status = s;
        if (s == StatusServis.SELESAI) {
            this.tglSelesai = LocalDateTime.now();
        }
    }

    public void tambahItem(ItemSukuCadang i) {
        if (i == null) {
            throw new DataTidakValidException("Item suku cadang tidak boleh kosong");
        }
        items.add(i);
    }

    /** Mengosongkan daftar item, dipakai saat estimasi dihitung ulang (misalnya setelah restock). */
    public void kosongkanItem() {
        items.clear();
    }

    /** Biaya jasa = jasa dasar kategori x faktor tingkat kerusakan (bagian pertama BR-05). */
    public double hitungBiayaJasa() {
        if (pemeriksaan == null) {
            throw new DataTidakValidException("Hasil pemeriksaan belum diinput");
        }
        return perangkat.getBiayaJasaDasar() * pemeriksaan.getTingkat().getFaktor();
    }

    /**
     * BR-05: estimasi = (jasa dasar x faktor) + total harga suku cadang.
     * BR-09: tiket klaim garansi berbiaya Rp0.
     * Method ini hanya menghitung; pemanggil yang menyimpan hasilnya lewat setTotalBiaya.
     */
    public double hitungEstimasi() {
        if (isKlaimGaransi()) {
            return 0;
        }
        double jasa = hitungBiayaJasa();
        double suku = 0;
        for (ItemSukuCadang i : items) {
            suku += i.getSubtotal();
        }
        return jasa + suku;
    }

    /** Mencatat pembayaran. Hanya untuk tiket SELESAI dan belum dibayar. */
    public void catatPembayaran(MetodeBayar metode) {
        if (status != StatusServis.SELESAI) {
            throw new DataTidakValidException("Pembayaran hanya untuk tiket berstatus SELESAI");
        }
        if (sudahBayar) {
            throw new DataTidakValidException("Tiket sudah dibayar");
        }
        if (metode == null) {
            throw new DataTidakValidException("Metode bayar wajib dipilih");
        }
        this.metodeBayar = metode;
        this.sudahBayar = true;
    }

    /** Tiket klaim garansi ditandai dengan referensi ke tiket asal. */
    public boolean isKlaimGaransi() {
        return idTiketAsal != null;
    }

    /**
     * Memulihkan status apa adanya dari database tanpa validasi urutan.
     * Hanya untuk DAO saat memuat data, jangan dipakai di logika bisnis.
     */
    public void pulihkanStatus(StatusServis s) {
        this.status = s;
    }

    public String getNoTiket() { return noTiket; }
    public String getKeluhan() { return keluhan; }
    public StatusServis getStatus() { return status; }
    public LocalDateTime getTglMasuk() { return tglMasuk; }
    public void setTglMasuk(LocalDateTime tglMasuk) { this.tglMasuk = tglMasuk; }
    public LocalDateTime getTglSelesai() { return tglSelesai; }
    public void setTglSelesai(LocalDateTime tglSelesai) { this.tglSelesai = tglSelesai; }
    public double getTotalBiaya() { return totalBiaya; }
    public void setTotalBiaya(double totalBiaya) { this.totalBiaya = totalBiaya; }
    public Perangkat getPerangkat() { return perangkat; }
    public Admin getPencatat() { return pencatat; }
    public void setPencatat(Admin pencatat) { this.pencatat = pencatat; }
    public Teknisi getTeknisi() { return teknisi; }
    public void setTeknisi(Teknisi teknisi) { this.teknisi = teknisi; }
    public List<ItemSukuCadang> getItems() { return Collections.unmodifiableList(items); }
    public HasilPemeriksaan getPemeriksaan() { return pemeriksaan; }
    public void setPemeriksaan(HasilPemeriksaan pemeriksaan) { this.pemeriksaan = pemeriksaan; }
    public Garansi getGaransi() { return garansi; }
    public void setGaransi(Garansi garansi) { this.garansi = garansi; }
    public String getIdTiketAsal() { return idTiketAsal; }
    public void setIdTiketAsal(String idTiketAsal) { this.idTiketAsal = idTiketAsal; }
    public boolean isSudahBayar() { return sudahBayar; }
    public MetodeBayar getMetodeBayar() { return metodeBayar; }

    /** Dipakai DAO saat memuat data pembayaran dari database. */
    public void pulihkanPembayaran(boolean sudahBayar, MetodeBayar metodeBayar) {
        this.sudahBayar = sudahBayar;
        this.metodeBayar = metodeBayar;
    }

    @Override
    public String toString() {
        return noTiket + " (" + status + ")";
    }
}
