package smartfix.model;

import smartfix.exception.DataTidakValidException;

/** Hasil pemeriksaan teknisi. Composition: menjadi bagian dari TiketServis. */
public class HasilPemeriksaan {

    private String diagnosis;
    private TingkatKerusakan tingkat;

    public HasilPemeriksaan(String diagnosis, TingkatKerusakan tingkat) {
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new DataTidakValidException("Diagnosis tidak boleh kosong");
        }
        if (tingkat == null) {
            throw new DataTidakValidException("Tingkat kerusakan wajib dipilih");
        }
        this.diagnosis = diagnosis;
        this.tingkat = tingkat;
    }

    public String getDiagnosis() { return diagnosis; }
    public TingkatKerusakan getTingkat() { return tingkat; }
}
