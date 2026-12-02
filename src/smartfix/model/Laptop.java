package smartfix.model;

/** Laptop: jasa dasar Rp150.000, garansi 60 hari. */
public class Laptop extends Perangkat {

    public Laptop(String merek, String model, String nomorSeri, Pelanggan pemilik) {
        super(merek, model, nomorSeri, pemilik);
    }

    @Override public KategoriPerangkat getKategori() { return KategoriPerangkat.LAPTOP; }
    @Override public double getBiayaJasaDasar() { return 150000; }
    @Override public int getMasaGaransiHari() { return 60; }
}
