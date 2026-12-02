package smartfix;

import java.time.LocalDate;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.StokTidakCukupException;
import smartfix.model.*;

/**
 * Uji cepat logika di package model, tanpa database dan tanpa JUnit.
 * Jalankan: klik kanan file ini di NetBeans lalu Run File.
 * Skenario yang tercakup: T-02, T-03, T-04, T-05 (sebagian), T-06 sampai T-09, T-11 sampai T-13.
 */
public class ModelSmokeTest {

    private static int lulus = 0;
    private static int gagal = 0;

    private static void cek(String nama, boolean kondisi) {
        if (kondisi) {
            lulus++;
            System.out.println("[OK]    " + nama);
        } else {
            gagal++;
            System.out.println("[GAGAL] " + nama);
        }
    }

    public static void main(String[] args) throws Exception {
        Pelanggan siti = new Pelanggan("PLG001", "Siti Aminah", "081355500001", "Tasikmalaya");

        // T-02: keluhan kosong
        boolean t02 = false;
        try {
            new TiketServis("TKT-1", new Laptop("Asus", "A416", "SN1", siti), "");
        } catch (DataTidakValidException e) {
            t02 = true;
        }
        cek("T-02 keluhan kosong ditolak", t02);

        // T-03: nomor HP mengandung huruf
        boolean t03 = false;
        try {
            new Pelanggan("PLG009", "Uji", "08123abc", "-");
        } catch (DataTidakValidException e) {
            t03 = true;
        }
        cek("T-03 nomor HP berhuruf ditolak", t03);

        // T-06: laptop kerusakan sedang + suku cadang Rp200.000 x 1 = Rp425.000
        Perangkat laptop = Perangkat.buat(KategoriPerangkat.LAPTOP, "Asus", "A416", "SN1", siti);
        TiketServis t6 = new TiketServis("TKT-6", laptop, "tidak bisa menyala");
        t6.setPemeriksaan(new HasilPemeriksaan("Keyboard rusak", TingkatKerusakan.SEDANG));
        SukuCadang keyboard = new SukuCadang("SC005", "Keyboard Laptop", KategoriPerangkat.LAPTOP, 200000, 5);
        t6.tambahItem(new ItemSukuCadang(keyboard, 1));
        cek("T-06 estimasi laptop sedang = 425000", t6.hitungEstimasi() == 425000);

        // T-07: smartphone ringan tanpa suku cadang = Rp75.000
        Perangkat hp = Perangkat.buat(KategoriPerangkat.SMARTPHONE, "Samsung", "A15", "SN2", siti);
        TiketServis t7 = new TiketServis("TKT-7", hp, "layar retak");
        t7.setPemeriksaan(new HasilPemeriksaan("Layar", TingkatKerusakan.RINGAN));
        cek("T-07 estimasi smartphone ringan = 75000", t7.hitungEstimasi() == 75000);

        // Polymorphism: biaya dan garansi lewat tipe Perangkat
        Perangkat tv = Perangkat.buat(KategoriPerangkat.TELEVISI, "LG", "32LM", "SN3", siti);
        cek("Polimorfisme jasa dan garansi (75000/30, 150000/60, 125000/90)",
                hp.getBiayaJasaDasar() == 75000 && hp.getMasaGaransiHari() == 30
                && laptop.getBiayaJasaDasar() == 150000 && laptop.getMasaGaransiHari() == 60
                && tv.getBiayaJasaDasar() == 125000 && tv.getMasaGaransiHari() == 90);

        // T-08: butuh 3, stok 1
        SukuCadang mainboard = new SukuCadang("SC007", "Mainboard TV", KategoriPerangkat.TELEVISI, 400000, 1);
        boolean t08 = false;
        try {
            mainboard.kurangiStok(3);
        } catch (StokTidakCukupException e) {
            t08 = mainboard.getStok() == 1;
        }
        cek("T-08 stok kurang melempar exception, stok tetap 1", t08);

        // T-09: butuh 1, stok 5 menjadi 4
        keyboard.kurangiStok(1);
        cek("T-09 stok 5 menjadi 4", keyboard.getStok() == 4);

        // T-04: pilih teknisi laptop dengan beban terendah
        Teknisi a = new Teknisi("TEK01", "Budi", "081200000001", KategoriPerangkat.LAPTOP);
        Teknisi b = new Teknisi("TEK02", "Dewi", "081200000002", KategoriPerangkat.LAPTOP);
        a.tambahTiket(t6);
        b.tambahTiket(t6);
        b.tambahTiket(t7);
        Teknisi terbaik = a.getBeban() <= b.getBeban() ? a : b;
        cek("T-04 teknisi beban 1 terpilih", terbaik == a && a.bisaMenerima(KategoriPerangkat.LAPTOP));

        // T-05 (sebagian): teknisi dengan 3 tiket aktif tidak bisa menerima
        a.tambahTiket(t7);
        a.tambahTiket(t6);
        cek("T-05 teknisi dengan 3 tiket tidak bisa menerima", !a.bisaMenerima(KategoriPerangkat.LAPTOP));
        cek("Teknisi hanya menerima spesialisasinya", !b.bisaMenerima(KategoriPerangkat.TELEVISI));

        // BR-03: urutan status
        TiketServis t3 = new TiketServis("TKT-3", laptop, "mati total");
        boolean loncat = false;
        try {
            t3.ubahStatus(StatusServis.DIPERBAIKI);
        } catch (DataTidakValidException e) {
            loncat = true;
        }
        t3.ubahStatus(StatusServis.DIPERIKSA);
        t3.ubahStatus(StatusServis.MENUNGGU_SUKU_CADANG);
        t3.ubahStatus(StatusServis.MENUNGGU_PERSETUJUAN);
        cek("BR-03 loncat status ditolak dan urutan benar", loncat
                && t3.getStatus() == StatusServis.MENUNGGU_PERSETUJUAN);

        // T-11: tiket televisi selesai 1 Des 2026, garansi sampai 1 Mar 2027 (90 hari)
        Garansi g = Garansi.dariPenyelesaian(LocalDate.of(2026, 12, 1), tv.getMasaGaransiHari());
        cek("T-11 garansi televisi berakhir 2027-03-01",
                g.getTglBerakhir().equals(LocalDate.of(2027, 3, 1)) && g.getStatus() == StatusGaransi.AKTIF);

        // T-12 dan T-13
        Garansi gHp = Garansi.dariPenyelesaian(LocalDate.of(2026, 12, 1), hp.getMasaGaransiHari());
        cek("T-12 klaim hari ke-10 masih berlaku", gHp.masihBerlaku(LocalDate.of(2026, 12, 11)));
        cek("T-13 klaim hari ke-45 (garansi 30 hari) tidak berlaku", !gHp.masihBerlaku(LocalDate.of(2027, 1, 15)));

        // BR-09: tiket klaim berbiaya Rp0
        TiketServis klaim = new TiketServis("TKT-K", hp, "layar bermasalah lagi");
        klaim.setIdTiketAsal("TKT-7");
        klaim.setPemeriksaan(new HasilPemeriksaan("Layar", TingkatKerusakan.BERAT));
        cek("BR-09 tiket klaim berbiaya 0", klaim.hitungEstimasi() == 0);

        // NFR-03: hash password sama dengan data seed
        cek("Hash admin123 sesuai seed.sql", Pengguna.hash("admin123")
                .equals("240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9"));
        cek("Hash teknisi123 sesuai seed.sql", Pengguna.hash("teknisi123")
                .equals("89f4c09f0710cd9ccbb2dbf74df4f22c931902a9127965b5b6afd74937bf957d"));

        Admin admin = new Admin("ADM01", "Admin Utama", "081234567890", "admin", Pengguna.hash("admin123"));
        cek("T-14 login benar diterima, password salah ditolak",
                admin.verifikasiLogin("admin", "admin123") && !admin.verifikasiLogin("admin", "salah"));

        System.out.println();
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) {
            System.exit(1);
        }
    }
}
