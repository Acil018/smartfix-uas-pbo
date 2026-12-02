package smartfix;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import smartfix.dao.AdminDAO;
import smartfix.dao.GaransiDAO;
import smartfix.dao.KoneksiDB;
import smartfix.dao.PelangganDAO;
import smartfix.dao.SukuCadangDAO;
import smartfix.dao.TeknisiDAO;
import smartfix.dao.TiketServisDAO;
import smartfix.exception.StokTidakCukupException;
import smartfix.model.*;

/**
 * Uji lapisan DAO terhadap MySQL asli. Syarat: Laragon menyala, schema.sql dan seed.sql sudah dijalankan.
 * Seluruh uji berjalan dalam satu transaksi yang di-rollback di akhir, jadi data seed tidak berubah.
 * Jalankan: klik kanan file ini di NetBeans lalu Run File.
 */
public class DaoSmokeTest {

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
        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                jalankan(c);
            } finally {
                c.rollback();
                System.out.println("(semua perubahan uji di-rollback)");
            }
        }
        System.out.println();
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) {
            System.exit(1);
        }
    }

    private static void jalankan(Connection c) throws Exception {
        AdminDAO adminDAO = new AdminDAO();
        TeknisiDAO teknisiDAO = new TeknisiDAO();
        SukuCadangDAO sukuDAO = new SukuCadangDAO();
        PelangganDAO pelangganDAO = new PelangganDAO();
        TiketServisDAO tiketDAO = new TiketServisDAO();
        GaransiDAO garansiDAO = new GaransiDAO();

        // Login (T-14 dan FR-01)
        Admin admin = adminDAO.cariByUsername(c, "admin");
        cek("Admin 'admin' ditemukan", admin != null);
        cek("Login admin benar diterima, salah ditolak",
                admin != null && admin.verifikasiLogin("admin", "admin123") && !admin.verifikasiLogin("admin", "salah"));
        Teknisi budi = teknisiDAO.cariByUsername(c, "budi");
        cek("Login teknisi budi diterima", budi != null && budi.verifikasiLogin("budi", "teknisi123"));

        // Suku cadang (T-08)
        cek("Seed suku cadang berisi 8 baris", sukuDAO.semua(c).size() == 8);
        SukuCadang mainboard = sukuDAO.cariByKode(c, "SC007");
        cek("SC007 stok 1", mainboard != null && mainboard.getStok() == 1);
        boolean t08 = false;
        try {
            sukuDAO.kurangiStok(c, "SC007", 3);
        } catch (StokTidakCukupException e) {
            t08 = sukuDAO.cariByKode(c, "SC007").getStok() == 1;
        }
        cek("T-08 stok kurang melempar exception, stok tetap 1", t08);

        // Pelanggan baru dan tiket (T-01)
        String idPelanggan = pelangganDAO.buatIdBaru(c);
        Pelanggan pelanggan = new Pelanggan(idPelanggan, "Uji Coba DAO", "081399900001", "Tasikmalaya");
        pelangganDAO.simpan(c, pelanggan);
        cek("Pelanggan baru dapat dicari", pelangganDAO.cari(c, "Uji Coba").size() == 1);

        Perangkat laptop = Perangkat.buat(KategoriPerangkat.LAPTOP, "Asus", "A416", "SN-DAO-1", pelanggan);
        TiketServis tiket = new TiketServis(tiketDAO.buatNomorBaru(c), laptop, "tidak bisa menyala");
        tiket.setPencatat(admin);
        tiketDAO.simpan(c, tiket);
        TiketServis dimuat = tiketDAO.cariByNo(c, tiket.getNoTiket());
        cek("T-01 tiket tersimpan berstatus DITERIMA",
                dimuat != null && dimuat.getStatus() == StatusServis.DITERIMA
                && dimuat.getPerangkat().getKategori() == KategoriPerangkat.LAPTOP);
        cek("Tiket masuk daftar antre", tiketDAO.daftarAntre(c).stream()
                .anyMatch(t -> t.getNoTiket().equals(tiket.getNoTiket())));

        // Penugasan (T-04)
        List<Teknisi> kandidat = teknisiDAO.ambilTeknisiAktif(c, KategoriPerangkat.LAPTOP);
        cek("Ada 2 teknisi laptop dengan beban 0", kandidat.size() == 2
                && kandidat.get(0).getBeban() == 0 && kandidat.get(1).getBeban() == 0);
        Teknisi terpilih = kandidat.get(0);
        tiket.setTeknisi(terpilih);
        tiket.ubahStatus(StatusServis.DIPERIKSA);
        tiketDAO.perbarui(c, tiket);
        cek("T-04 beban teknisi terpilih menjadi 1",
                teknisiDAO.cariById(c, terpilih.getId()).getBeban() == 1);

        // Pemeriksaan dan estimasi (T-06)
        tiket.setPemeriksaan(new HasilPemeriksaan("Keyboard rusak", TingkatKerusakan.SEDANG));
        tiketDAO.simpanPemeriksaan(c, tiket);
        SukuCadang keyboard = sukuDAO.cekStok(c, "SC005", 1);
        tiket.tambahItem(new ItemSukuCadang(keyboard, 1));
        tiketDAO.simpanItem(c, tiket);
        tiket.setTotalBiaya(tiket.hitungEstimasi());
        tiket.ubahStatus(StatusServis.MENUNGGU_PERSETUJUAN);
        tiketDAO.perbarui(c, tiket);
        dimuat = tiketDAO.cariByNo(c, tiket.getNoTiket());
        cek("T-06 estimasi tersimpan Rp425.000, 1 item, pemeriksaan SEDANG",
                dimuat.getTotalBiaya() == 425000 && dimuat.getItems().size() == 1
                && dimuat.getPemeriksaan().getTingkat() == TingkatKerusakan.SEDANG
                && dimuat.getStatus() == StatusServis.MENUNGGU_PERSETUJUAN);

        // Persetujuan (T-09)
        sukuDAO.kurangiStok(c, "SC005", 1);
        tiket.ubahStatus(StatusServis.DIPERBAIKI);
        tiketDAO.perbarui(c, tiket);
        cek("T-09 stok SC005 menjadi 4", sukuDAO.cariByKode(c, "SC005").getStok() == 4);

        // Selesai dan garansi (T-11)
        tiket.ubahStatus(StatusServis.SELESAI);
        tiketDAO.perbarui(c, tiket);
        garansiDAO.simpan(c, tiket.getNoTiket(),
                Garansi.dariPenyelesaian(LocalDate.now(), laptop.getMasaGaransiHari()));
        dimuat = tiketDAO.cariByNo(c, tiket.getNoTiket());
        cek("Garansi tersimpan AKTIF dan masih berlaku",
                dimuat.getGaransi() != null && dimuat.getGaransi().getStatus() == StatusGaransi.AKTIF
                && dimuat.getGaransi().masihBerlaku());
        cek("Beban teknisi kembali 0 setelah tiket SELESAI",
                teknisiDAO.cariById(c, terpilih.getId()).getBeban() == 0);

        // Pembayaran
        dimuat.catatPembayaran(MetodeBayar.TUNAI);
        tiketDAO.perbarui(c, dimuat);
        TiketServis dibayar = tiketDAO.cariByNo(c, tiket.getNoTiket());
        cek("Pembayaran TUNAI tercatat", dibayar.isSudahBayar() && dibayar.getMetodeBayar() == MetodeBayar.TUNAI);

        // Dashboard dan laporan
        Map<StatusServis, Integer> ringkasan = tiketDAO.ringkasanPerStatus(c);
        cek("Ringkasan status memuat SELESAI >= 1", ringkasan.get(StatusServis.SELESAI) >= 1);
        cek("Laporan hari ini memuat tiket uji", tiketDAO.laporan(c, LocalDate.now(), LocalDate.now(), null)
                .stream().anyMatch(t -> t.getNoTiket().equals(tiket.getNoTiket())));
        cek("Laporan per teknisi memuat tiket uji", tiketDAO.laporan(c, LocalDate.now(), LocalDate.now(),
                terpilih.getId()).stream().anyMatch(t -> t.getNoTiket().equals(tiket.getNoTiket())));
        garansiDAO.kedaluwarsakan(c);
    }
}
