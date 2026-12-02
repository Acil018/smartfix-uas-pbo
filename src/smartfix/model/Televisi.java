package smartfix.model;

/** Televisi: jasa dasar Rp125.000, garansi 90 hari. */
public class Televisi extends Perangkat {

    public Televisi(String merek, String model, String nomorSeri, Pelanggan pemilik) {
        super(merek, model, nomorSeri, pemilik);
    }

    @Override public KategoriPerangkat getKategori() { return KategoriPerangkat.TELEVISI; }
    @Override public double getBiayaJasaDasar() { return 125000; }
    @Override public int getMasaGaransiHari() { return 90; }
}
