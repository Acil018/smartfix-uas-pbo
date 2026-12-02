package smartfix.model;

import smartfix.exception.DataTidakValidException;
import smartfix.exception.StokTidakCukupException;

/** Barang persediaan. Encapsulation: stok tidak boleh negatif dan hanya berubah lewat method. */
public class SukuCadang {

    private String kode;
    private String nama;
    private KategoriPerangkat kategori;
    private double harga;
    private int stok;

    public SukuCadang(String kode, String nama, KategoriPerangkat kategori, double harga, int stok) {
        if (kode == null || kode.isBlank() || nama == null || nama.isBlank()) {
            throw new DataTidakValidException("Kode dan nama suku cadang wajib diisi");
        }
        if (harga < 0) {
            throw new DataTidakValidException("Harga tidak boleh negatif");
        }
        if (stok < 0) {
            throw new DataTidakValidException("Stok tidak boleh negatif");
        }
        this.kode = kode;
        this.nama = nama;
        this.kategori = kategori;
        this.harga = harga;
        this.stok = stok;
    }

    public boolean cukup(int jml) {
        return jml <= stok;
    }

    public void kurangiStok(int jml) throws StokTidakCukupException {
        if (jml <= 0) {
            throw new DataTidakValidException("Jumlah harus lebih dari 0");
        }
        if (jml > stok) {
            throw new StokTidakCukupException("Stok " + nama + " tidak cukup (sisa " + stok + ")");
        }
        stok -= jml;
    }

    /** Restock oleh admin. */
    public void tambahStok(int jml) {
        if (jml <= 0) {
            throw new DataTidakValidException("Jumlah restock harus lebih dari 0");
        }
        stok += jml;
    }

    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public KategoriPerangkat getKategori() { return kategori; }
    public double getHarga() { return harga; }
    public int getStok() { return stok; }

    @Override
    public String toString() {
        return kode + " - " + nama;
    }
}
