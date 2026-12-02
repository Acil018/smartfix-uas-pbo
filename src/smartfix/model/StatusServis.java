package smartfix.model;

/**
 * Status tiket servis. Urutan perpindahan mengikuti BR-03.
 * Nilai name() sama dengan ENUM di database.
 */
public enum StatusServis {
    DITERIMA,
    DIPERIKSA,
    MENUNGGU_PERSETUJUAN,
    MENUNGGU_SUKU_CADANG,
    DIPERBAIKI,
    SELESAI,
    DIAMBIL,
    DIBATALKAN;

    /** Apakah perpindahan dari status ini ke status tujuan diperbolehkan (BR-03). */
    public boolean bolehKe(StatusServis tujuan) {
        return switch (this) {
            case DITERIMA -> tujuan == DIPERIKSA || tujuan == DIBATALKAN;
            case DIPERIKSA -> tujuan == MENUNGGU_PERSETUJUAN
                    || tujuan == MENUNGGU_SUKU_CADANG
                    || tujuan == DIBATALKAN;
            case MENUNGGU_SUKU_CADANG -> tujuan == MENUNGGU_PERSETUJUAN || tujuan == DIBATALKAN;
            case MENUNGGU_PERSETUJUAN -> tujuan == DIPERBAIKI || tujuan == DIBATALKAN;
            case DIPERBAIKI -> tujuan == SELESAI;
            case SELESAI -> tujuan == DIAMBIL;
            case DIAMBIL, DIBATALKAN -> false;
        };
    }

    /** Tiket dihitung sebagai beban aktif teknisi selama berada pada salah satu status ini. */
    public boolean isTiketAktif() {
        return this == DIPERIKSA
                || this == MENUNGGU_PERSETUJUAN
                || this == MENUNGGU_SUKU_CADANG
                || this == DIPERBAIKI;
    }
}
