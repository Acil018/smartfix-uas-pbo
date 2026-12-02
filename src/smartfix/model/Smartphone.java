package smartfix.model;

/** Smartphone: jasa dasar Rp75.000, garansi 30 hari. */
public class Smartphone extends Perangkat {

    public Smartphone(String merek, String model, String nomorSeri, Pelanggan pemilik) {
        super(merek, model, nomorSeri, pemilik);
    }

    @Override public KategoriPerangkat getKategori() { return KategoriPerangkat.SMARTPHONE; }
    @Override public double getBiayaJasaDasar() { return 75000; }
    @Override public int getMasaGaransiHari() { return 30; }
}
