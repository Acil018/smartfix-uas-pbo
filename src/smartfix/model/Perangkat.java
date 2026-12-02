package smartfix.model;

import smartfix.exception.DataTidakValidException;

/**
 * Perangkat yang diservis. Abstract class dengan tiga method abstract
 * yang di-override tiap jenis perangkat (Polymorphism pada biaya dan garansi).
 */
public abstract class Perangkat {

    private int idPerangkat;
    private String merek;
    private String model;
    private String nomorSeri;
    private Pelanggan pemilik;

    protected Perangkat(String merek, String model, String nomorSeri, Pelanggan pemilik) {
        if (pemilik == null) {
            throw new DataTidakValidException("Data pelanggan wajib diisi");
        }
        if (merek == null || merek.isBlank() || model == null || model.isBlank()) {
            throw new DataTidakValidException("Merek dan model perangkat wajib diisi");
        }
        this.merek = merek;
        this.model = model;
        this.nomorSeri = nomorSeri;
        this.pemilik = pemilik;
    }

    public abstract KategoriPerangkat getKategori();

    public abstract double getBiayaJasaDasar();

    public abstract int getMasaGaransiHari();

    /** Pabrik objek: membuat subclass yang sesuai kategori (dipakai form dan DAO). */
    public static Perangkat buat(KategoriPerangkat kategori, String merek, String model,
                                 String nomorSeri, Pelanggan pemilik) {
        if (kategori == null) {
            throw new DataTidakValidException("Kategori perangkat wajib dipilih");
        }
        return switch (kategori) {
            case SMARTPHONE -> new Smartphone(merek, model, nomorSeri, pemilik);
            case LAPTOP -> new Laptop(merek, model, nomorSeri, pemilik);
            case TELEVISI -> new Televisi(merek, model, nomorSeri, pemilik);
        };
    }

    public int getIdPerangkat() { return idPerangkat; }
    public void setIdPerangkat(int idPerangkat) { this.idPerangkat = idPerangkat; }
    public String getMerek() { return merek; }
    public String getModel() { return model; }
    public String getNomorSeri() { return nomorSeri; }
    public Pelanggan getPemilik() { return pemilik; }

    @Override
    public String toString() {
        return getKategori() + " " + merek + " " + model;
    }
}
