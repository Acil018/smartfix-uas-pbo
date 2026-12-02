package smartfix.model;

import java.time.LocalDate;
import smartfix.exception.DataTidakValidException;

/** Masa jaminan layanan setelah tiket SELESAI (BR-08). */
public class Garansi {

    private LocalDate tglMulai;
    private LocalDate tglBerakhir;
    private StatusGaransi status;

    public Garansi(LocalDate tglMulai, LocalDate tglBerakhir) {
        this(tglMulai, tglBerakhir, StatusGaransi.AKTIF);
    }

    /** Dipakai DAO saat memuat data. */
    public Garansi(LocalDate tglMulai, LocalDate tglBerakhir, StatusGaransi status) {
        if (tglMulai == null || tglBerakhir == null || tglBerakhir.isBefore(tglMulai)) {
            throw new DataTidakValidException("Tanggal garansi tidak valid");
        }
        this.tglMulai = tglMulai;
        this.tglBerakhir = tglBerakhir;
        this.status = status;
    }

    /** Membuat garansi dari tanggal selesai dan masa garansi perangkat (getMasaGaransiHari). */
    public static Garansi dariPenyelesaian(LocalDate tglSelesai, int masaHari) {
        return new Garansi(tglSelesai, tglSelesai.plusDays(masaHari));
    }

    public boolean masihBerlaku() {
        return masihBerlaku(LocalDate.now());
    }

    /** Versi dengan tanggal acuan, berguna untuk pengujian (T-12 dan T-13). */
    public boolean masihBerlaku(LocalDate acuan) {
        return status == StatusGaransi.AKTIF
                && !acuan.isBefore(tglMulai)
                && !acuan.isAfter(tglBerakhir);
    }

    /** Dipanggil saat klaim garansi disetujui (BR-09). */
    public void tandaiDiklaim() {
        this.status = StatusGaransi.DIKLAIM;
    }

    public LocalDate getTglMulai() { return tglMulai; }
    public LocalDate getTglBerakhir() { return tglBerakhir; }
    public StatusGaransi getStatus() { return status; }
}
