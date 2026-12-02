package smartfix.model;

/** Tingkat kerusakan beserta faktor pengali biaya jasa (BR-05). */
public enum TingkatKerusakan {
    RINGAN(1.0),
    SEDANG(1.5),
    BERAT(2.0);

    private final double faktor;

    TingkatKerusakan(double faktor) {
        this.faktor = faktor;
    }

    public double getFaktor() {
        return faktor;
    }
}
