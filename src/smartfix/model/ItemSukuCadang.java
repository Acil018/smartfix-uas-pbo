package smartfix.model;

import smartfix.exception.DataTidakValidException;

/**
 * Penghubung tiket dengan suku cadang beserta jumlah. Composition: bagian dari TiketServis.
 * Harga satuan disimpan sebagai salinan saat item dibuat, jadi perubahan harga
 * di kemudian hari tidak mengubah tiket lama.
 */
public class ItemSukuCadang {

    private SukuCadang sukuCadang;
    private int jumlah;
    private double hargaSatuan;

    public ItemSukuCadang(SukuCadang sukuCadang, int jumlah) {
        this(sukuCadang, jumlah, sukuCadang == null ? 0 : sukuCadang.getHarga());
    }

    /** Dipakai DAO saat memuat data (harga satuan diambil dari database). */
    public ItemSukuCadang(SukuCadang sukuCadang, int jumlah, double hargaSatuan) {
        if (sukuCadang == null) {
            throw new DataTidakValidException("Suku cadang wajib dipilih");
        }
        if (jumlah <= 0) {
            throw new DataTidakValidException("Jumlah harus lebih dari 0");
        }
        this.sukuCadang = sukuCadang;
        this.jumlah = jumlah;
        this.hargaSatuan = hargaSatuan;
    }

    public double getSubtotal() {
        return hargaSatuan * jumlah;
    }

    public SukuCadang getSukuCadang() { return sukuCadang; }
    public int getJumlah() { return jumlah; }
    public double getHargaSatuan() { return hargaSatuan; }
}
