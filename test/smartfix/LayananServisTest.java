package smartfix;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import smartfix.dao.KoneksiDB;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.StokTidakCukupException;
import smartfix.exception.TeknisiPenuhException;
import smartfix.model.*;
import smartfix.service.LayananServis;

/**
 * Uji alur lengkap lewat LayananServis terhadap MySQL asli (14 skenario Bab 5, T-01 sampai T-14).
 * Syarat: MySQL menyala, schema.sql dan seed.sql sudah dijalankan, stok awal sesuai seed.
 *
 * LayananServis melakukan commit sungguhan, jadi uji ini membersihkan sendiri data ujinya
 * (semua pelanggan bernama "Uji LayananServis...") dan mengembalikan stok seperti semula,
 * sebelum dan sesudah berjalan.
 *
 * Jalankan: klik kanan file ini di NetBeans lalu Run File.
 */
public class LayananServisTest {

    private static final String PENANDA = "Uji LayananServis";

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
        Map<String, Integer> stokAwal = new HashMap<>();
        try (Connection c = KoneksiDB.getConnection()) {
            bersihkan(c);
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT kode, stok FROM suku_cadang")) {
                while (rs.next()) {
                    stokAwal.put(rs.getString(1), rs.getInt(2));
                }
            }
            // Skenario uji mensyaratkan stok seperti seed: SC005 = 5 dan SC007 = 1.
            aturStok(c, "SC005", 5);
            aturStok(c, "SC007", 1);
        }
        try {
            jalankan();
        } catch (Throwable t) {
            gagal++;
            System.out.println("[GAGAL] Uji berhenti karena exception tak terduga: " + t);
            t.printStackTrace(System.out);
        } finally {
            try (Connection c = KoneksiDB.getConnection()) {
                bersihkan(c);
                for (Map.Entry<String, Integer> e : stokAwal.entrySet()) {
                    aturStok(c, e.getKey(), e.getValue());
                }
                System.out.println("(data uji dibersihkan, stok dikembalikan)");
            }
        }
        System.out.println();
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) {
            System.exit(1);
        }
    }

    private static void aturStok(Connection c, String kode, int stok) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE suku_cadang SET stok = ? WHERE kode = ?")) {
            ps.setInt(1, stok);
            ps.setString(2, kode);
            ps.executeUpdate();
        }
    }

    /** Menghapus semua data milik pelanggan penanda uji, dari tabel anak ke tabel induk. */
    private static void bersihkan(Connection c) throws SQLException {
        String dariTiket = " JOIN tiket_servis t ON x.no_tiket = t.no_tiket"
                + " JOIN perangkat p ON p.id_perangkat = t.id_perangkat"
                + " JOIN pelanggan pl ON pl.id_pelanggan = p.id_pelanggan WHERE pl.nama LIKE ?";
        String[] anak = {"garansi", "item_suku_cadang", "hasil_pemeriksaan"};
        for (String tabel : anak) {
            jalankanHapus(c, "DELETE x FROM " + tabel + " x" + dariTiket);
        }
        jalankanHapus(c, "DELETE t FROM tiket_servis t JOIN perangkat p ON p.id_perangkat = t.id_perangkat"
                + " JOIN pelanggan pl ON pl.id_pelanggan = p.id_pelanggan WHERE pl.nama LIKE ?");
        jalankanHapus(c, "DELETE p FROM perangkat p JOIN pelanggan pl ON pl.id_pelanggan = p.id_pelanggan"
                + " WHERE pl.nama LIKE ?");
        jalankanHapus(c, "DELETE FROM pelanggan WHERE nama LIKE ?");
    }

    private static void jalankanHapus(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, PENANDA + "%");
            ps.executeUpdate();
        }
    }

    private static Perangkat baru(KategoriPerangkat k, Pelanggan pemilik, String serial) {
        return Perangkat.buat(k, "Merek", "Model " + serial, serial, pemilik);
    }

    private static int bebanTeknisi(LayananServis s, String id) {
        for (Teknisi t : s.daftarTeknisi()) {
            if (t.getId().equals(id)) {
                return t.getBeban();
            }
        }
        return -1;
    }

    private static void jalankan() throws Exception {
        LayananServis s = new LayananServis();

        // T-14 dan FR-01: login
        Pengguna login = s.login("admin", "admin123");
        cek("T-14 login admin benar diterima", login instanceof Admin && login.getPeran().equals("Admin"));
        boolean t14 = false;
        try {
            s.login("admin", "salah");
        } catch (DataTidakValidException e) {
            t14 = true;
        }
        cek("T-14 password salah ditolak", t14);
        Pengguna loginTeknisi = s.login("budi", "teknisi123");
        cek("Login teknisi budi diterima", loginTeknisi instanceof Teknisi && loginTeknisi.getPeran().equals("Teknisi"));
        Admin admin = (Admin) login;

        // T-03: nomor HP berhuruf
        boolean t03 = false;
        try {
            s.tambahPelanggan(PENANDA + " X", "08123abc", "-");
        } catch (DataTidakValidException e) {
            t03 = true;
        }
        cek("T-03 nomor HP berhuruf ditolak", t03);

        Pelanggan siti = s.tambahPelanggan(PENANDA, "081388800001", "Tasikmalaya");
        cek("Pelanggan uji tersimpan dan bisa dicari", s.cariPelanggan(PENANDA).size() == 1);

        // T-02: keluhan kosong, tidak ada tiket tersimpan
        int jumlahSebelum = s.daftarTiket(null).size();
        boolean t02 = false;
        try {
            s.buatTiket(admin, baru(KategoriPerangkat.LAPTOP, siti, "X0"), "  ");
        } catch (DataTidakValidException e) {
            t02 = true;
        }
        cek("T-02 keluhan kosong ditolak dan tiket tidak tersimpan",
                t02 && s.daftarTiket(null).size() == jumlahSebelum);

        // T-01: penerimaan valid
        TiketServis[] lap = new TiketServis[7];
        lap[0] = s.buatTiket(admin, baru(KategoriPerangkat.LAPTOP, siti, "L1"), "tidak bisa menyala");
        cek("T-01 tiket dibuat berstatus DITERIMA dengan nomor bernomor urut",
                lap[0].getStatus() == StatusServis.DITERIMA && lap[0].getNoTiket().matches("TKT-\\d{6}-\\d{3}"));
        cek("T-01 tiket ada di database", s.muatTiket(lap[0].getNoTiket()) != null);
        for (int i = 1; i < 7; i++) {
            lap[i] = s.buatTiket(admin, baru(KategoriPerangkat.LAPTOP, siti, "L" + (i + 1)), "keluhan " + (i + 1));
        }
        cek("Nomor tiket berurutan dan unik", lap[1].getNoTiket().compareTo(lap[0].getNoTiket()) > 0);
        cek("Tujuh tiket antre", s.daftarAntre().size() >= 7);

        // T-04 dan T-05: penugasan seimbang, batas 3 tiket
        String[] urutan = new String[6];
        for (int i = 0; i < 6; i++) {
            if (i == 3) {
                cek("T-04 sebelum tiket ke-4: beban TEK01 = 2 dan TEK02 = 1",
                        bebanTeknisi(s, "TEK01") == 2 && bebanTeknisi(s, "TEK02") == 1);
            }
            Teknisi t = s.tugaskanTeknisi(lap[i]);
            urutan[i] = t.getId();
        }
        cek("T-04 teknisi dengan beban lebih ringan terpilih (TEK01,TEK02,TEK01,TEK02,TEK01,TEK02)",
                String.join(",", urutan).equals("TEK01,TEK02,TEK01,TEK02,TEK01,TEK02"));
        cek("T-04 tiket berstatus DIPERIKSA dan punya teknisi",
                lap[0].getStatus() == StatusServis.DIPERIKSA && lap[0].getTeknisi().getId().equals("TEK01"));
        cek("Beban kedua teknisi laptop menjadi 3 dan 3",
                bebanTeknisi(s, "TEK01") == 3 && bebanTeknisi(s, "TEK02") == 3);
        boolean t05 = false;
        try {
            s.tugaskanTeknisi(lap[6]);
        } catch (TeknisiPenuhException e) {
            t05 = true;
        }
        TiketServis antre = s.muatTiket(lap[6].getNoTiket());
        cek("T-05 semua teknisi penuh: exception dan tiket tetap DITERIMA tanpa teknisi",
                t05 && antre.getStatus() == StatusServis.DITERIMA && antre.getTeknisi() == null);

        // T-06: estimasi laptop sedang + suku cadang
        SukuCadang sc005 = s.cariSukuCadang("SC005");
        double est = s.hitungEstimasi(lap[0], "Keyboard rusak", TingkatKerusakan.SEDANG,
                List.of(new ItemSukuCadang(sc005, 1)));
        TiketServis dimuat = s.muatTiket(lap[0].getNoTiket());
        cek("T-06 estimasi Rp425.000 dan status MENUNGGU_PERSETUJUAN",
                est == 425000 && dimuat.getTotalBiaya() == 425000
                && dimuat.getStatus() == StatusServis.MENUNGGU_PERSETUJUAN
                && lap[0].getStatus() == StatusServis.MENUNGGU_PERSETUJUAN);
        cek("T-06 stok belum berkurang sebelum disetujui (BR-07)", s.cariSukuCadang("SC005").getStok() == 5);

        // T-09: persetujuan
        s.setujuiEstimasi(lap[0]);
        cek("T-09 stok SC005 menjadi 4 dan status DIPERBAIKI",
                s.cariSukuCadang("SC005").getStok() == 4 && lap[0].getStatus() == StatusServis.DIPERBAIKI
                && s.muatTiket(lap[0].getNoTiket()).getStatus() == StatusServis.DIPERBAIKI);

        // T-10: penolakan
        s.hitungEstimasi(lap[1], "Baterai bermasalah", TingkatKerusakan.RINGAN,
                List.of(new ItemSukuCadang(sc005, 1)));
        s.batalkan(lap[1]);
        cek("T-10 pelanggan menolak: status DIBATALKAN dan stok tidak berubah",
                s.muatTiket(lap[1].getNoTiket()).getStatus() == StatusServis.DIBATALKAN
                && s.cariSukuCadang("SC005").getStok() == 4);
        cek("Tiket dibatalkan melepas beban teknisi (TEK02 jadi 2)", bebanTeknisi(s, "TEK02") == 2);
        boolean batalLoncat = false;
        try {
            s.batalkan(lap[0]);
        } catch (DataTidakValidException e) {
            batalLoncat = lap[0].getStatus() == StatusServis.DIPERBAIKI;
        }
        cek("BR-03 tiket DIPERBAIKI tidak boleh dibatalkan dan status tetap", batalLoncat);

        // Penugasan manual (alur alternatif 4b)
        boolean manualPenuh = false;
        try {
            s.tugaskanTeknisi(lap[6], s.daftarTeknisi().get(0));
        } catch (TeknisiPenuhException e) {
            manualPenuh = true;
        }
        cek("4b teknisi penuh (TEK01 beban 3) ditolak untuk penugasan manual", manualPenuh);
        Teknisi dewi = null;
        for (Teknisi t : s.daftarTeknisi()) {
            if (t.getId().equals("TEK02")) {
                dewi = t;
            }
        }
        s.tugaskanTeknisi(lap[6], dewi);
        cek("4b penugasan manual ke TEK02 (beban 2) berhasil", lap[6].getStatus() == StatusServis.DIPERIKSA
                && s.muatTiket(lap[6].getNoTiket()).getTeknisi().getId().equals("TEK02"));

        // T-07: smartphone ringan tanpa suku cadang, lalu T-12 dan klaim garansi
        Pelanggan rudi = s.tambahPelanggan(PENANDA + " 2", "081388800002", "Tasikmalaya");
        TiketServis hp1 = s.buatTiket(admin, baru(KategoriPerangkat.SMARTPHONE, rudi, "H1"), "layar retak");
        cek("Smartphone ditugaskan ke TEK03", s.tugaskanTeknisi(hp1).getId().equals("TEK03"));
        double estHp = s.hitungEstimasi(hp1, "Layar retak", TingkatKerusakan.RINGAN, List.of());
        cek("T-07 estimasi smartphone ringan tanpa suku cadang Rp75.000", estHp == 75000);
        s.setujuiEstimasi(hp1);
        Garansi gHp = s.selesaikan(hp1);
        cek("Garansi smartphone 30 hari AKTIF",
                gHp != null && gHp.getStatus() == StatusGaransi.AKTIF
                && gHp.getTglBerakhir().equals(hp1.getTglSelesai().toLocalDate().plusDays(30)));
        cek("Tiket SELESAI melepas beban TEK03", bebanTeknisi(s, "TEK03") == 0);

        // Pembayaran dan serah terima
        boolean belumBayar = false;
        try {
            s.serahkanPerangkat(hp1);
        } catch (DataTidakValidException e) {
            belumBayar = hp1.getStatus() == StatusServis.SELESAI;
        }
        cek("Perangkat tidak bisa diserahkan sebelum dibayar", belumBayar);
        s.catatPembayaran(hp1, MetodeBayar.TUNAI);
        String nota = s.buatNota(hp1);
        cek("Nota memuat nomor tiket, total, dan status LUNAS",
                nota.contains(hp1.getNoTiket()) && nota.contains("Rp75.000") && nota.contains("LUNAS (TUNAI)"));
        s.serahkanPerangkat(hp1);
        TiketServis hp1Db = s.muatTiket(hp1.getNoTiket());
        cek("Pembayaran tercatat dan status DIAMBIL",
                hp1Db.getStatus() == StatusServis.DIAMBIL && hp1Db.isSudahBayar()
                && hp1Db.getMetodeBayar() == MetodeBayar.TUNAI);

        // T-12: klaim garansi dalam masa berlaku (hari ke-10)
        TiketServis klaim = s.klaimGaransi(admin, hp1Db, "layar bermasalah lagi", true,
                hp1.getTglSelesai().toLocalDate().plusDays(10));
        TiketServis hp1Setelah = s.muatTiket(hp1.getNoTiket());
        cek("T-12 tiket klaim dibuat, menunjuk tiket asal, biaya Rp0",
                klaim.isKlaimGaransi() && klaim.getIdTiketAsal().equals(hp1.getNoTiket()) && klaim.getTotalBiaya() == 0);
        cek("T-12 garansi tiket asal menjadi DIKLAIM", hp1Setelah.getGaransi().getStatus() == StatusGaransi.DIKLAIM);
        boolean klaimUlang = false;
        try {
            s.klaimGaransi(admin, hp1Setelah, "klaim lagi", true, LocalDate.now());
        } catch (DataTidakValidException e) {
            klaimUlang = true;
        }
        cek("Garansi yang sudah diklaim tidak bisa diklaim lagi", klaimUlang);

        // Tiket klaim berjalan sampai selesai: estimasi Rp0 dan tidak membuat garansi baru (BR-09)
        s.tugaskanTeknisi(klaim);
        double estKlaim = s.hitungEstimasi(klaim, "Layar longgar", TingkatKerusakan.SEDANG, List.of());
        s.setujuiEstimasi(klaim);
        Garansi gKlaim = s.selesaikan(klaim);
        cek("BR-09 estimasi tiket klaim Rp0 dan tidak membuat garansi baru",
                estKlaim == 0 && gKlaim == null && s.muatTiket(klaim.getNoTiket()).getGaransi() == null);
        s.serahkanPerangkat(klaim);
        cek("Tiket klaim berbiaya Rp0 bisa diserahkan tanpa pembayaran",
                s.muatTiket(klaim.getNoTiket()).getStatus() == StatusServis.DIAMBIL);

        // T-13: klaim melewati masa garansi (hari ke-45, garansi 30 hari) dan kerusakan berbeda
        TiketServis hp2 = s.buatTiket(admin, baru(KategoriPerangkat.SMARTPHONE, rudi, "H2"), "baterai boros");
        s.tugaskanTeknisi(hp2);
        s.hitungEstimasi(hp2, "Baterai", TingkatKerusakan.RINGAN, List.of());
        s.setujuiEstimasi(hp2);
        s.selesaikan(hp2);
        boolean t13 = false;
        String pesan13 = "";
        try {
            s.klaimGaransi(admin, hp2, "baterai lagi", true, hp2.getTglSelesai().toLocalDate().plusDays(45));
        } catch (DataTidakValidException e) {
            t13 = true;
            pesan13 = e.getMessage();
        }
        cek("T-13 klaim hari ke-45 ditolak dan menawarkan tiket baru berbayar",
                t13 && pesan13.contains("berakhir") && pesan13.contains("tiket servis baru"));
        TiketServis baruBayar = s.klaimGaransi(admin, hp2, "layar pecah (kerusakan berbeda)", false,
                hp2.getTglSelesai().toLocalDate().plusDays(5));
        cek("Kerusakan berbeda dalam masa garansi: dibuat tiket baru berbayar biasa",
                !baruBayar.isKlaimGaransi() && baruBayar.getStatus() == StatusServis.DITERIMA
                && s.muatTiket(hp2.getNoTiket()).getGaransi().getStatus() == StatusGaransi.AKTIF);

        // T-08 dan T-11: televisi, stok tidak cukup, restock, lalu selesai dengan garansi 90 hari
        TiketServis tv = s.buatTiket(admin, baru(KategoriPerangkat.TELEVISI, rudi, "V1"), "layar bergaris");
        cek("Televisi ditugaskan ke TEK04", s.tugaskanTeknisi(tv).getId().equals("TEK04"));
        SukuCadang sc007 = s.cariSukuCadang("SC007");
        boolean t08 = false;
        try {
            s.hitungEstimasi(tv, "Mainboard rusak", TingkatKerusakan.BERAT, List.of(new ItemSukuCadang(sc007, 3)));
        } catch (StokTidakCukupException e) {
            t08 = e.getMessage().contains("butuh 3") && e.getMessage().contains("sisa 1");
        }
        cek("T-08 stok kurang: exception dengan pesan jelas, status MENUNGGU_SUKU_CADANG",
                t08 && s.muatTiket(tv.getNoTiket()).getStatus() == StatusServis.MENUNGGU_SUKU_CADANG
                && tv.getStatus() == StatusServis.MENUNGGU_SUKU_CADANG && s.cariSukuCadang("SC007").getStok() == 1);
        s.tambahStokSukuCadang("SC007", 2);
        double estTv = s.hitungEstimasi(tv, "Mainboard rusak", TingkatKerusakan.BERAT,
                List.of(new ItemSukuCadang(sc007, 3)));
        cek("Setelah restock: estimasi dihitung ulang Rp1.450.000 (125.000 x 2 + 3 x 400.000), 1 baris item",
                estTv == 1450000 && tv.getStatus() == StatusServis.MENUNGGU_PERSETUJUAN
                && s.muatTiket(tv.getNoTiket()).getItems().size() == 1);
        s.setujuiEstimasi(tv);
        cek("Persetujuan mengurangi stok SC007 dari 3 menjadi 0", s.cariSukuCadang("SC007").getStok() == 0);
        Garansi gTv = s.selesaikan(tv);
        cek("T-11 garansi televisi 90 hari AKTIF",
                gTv != null && gTv.getStatus() == StatusGaransi.AKTIF
                && gTv.getTglBerakhir().equals(tv.getTglSelesai().toLocalDate().plusDays(90)));

        // NFR-04: persetujuan gagal di tengah jalan harus membatalkan semua perubahan
        TiketServis tv2 = s.buatTiket(admin, baru(KategoriPerangkat.TELEVISI, rudi, "V2"), "mati total");
        s.tugaskanTeknisi(tv2);
        SukuCadang sc006 = s.cariSukuCadang("SC006");
        int stok006 = sc006.getStok();
        s.tambahStokSukuCadang("SC007", 1);
        s.hitungEstimasi(tv2, "Backlight dan mainboard", TingkatKerusakan.SEDANG,
                List.of(new ItemSukuCadang(sc006, 1), new ItemSukuCadang(s.cariSukuCadang("SC007"), 1)));
        // Stok SC007 dihabiskan pihak lain sebelum persetujuan
        try (Connection c = KoneksiDB.getConnection()) {
            aturStok(c, "SC007", 0);
        }
        boolean gagalSetuju = false;
        try {
            s.setujuiEstimasi(tv2);
        } catch (StokTidakCukupException e) {
            gagalSetuju = true;
        }
        cek("NFR-04 persetujuan gagal: rollback, stok SC006 tidak berkurang dan status tetap MENUNGGU_PERSETUJUAN",
                gagalSetuju && s.cariSukuCadang("SC006").getStok() == stok006
                && tv2.getStatus() == StatusServis.MENUNGGU_PERSETUJUAN
                && s.muatTiket(tv2.getNoTiket()).getStatus() == StatusServis.MENUNGGU_PERSETUJUAN);

        // Dashboard dan laporan
        Map<StatusServis, Integer> ringkasan = s.ringkasanPerStatus();
        cek("Dashboard: ada tiket DIBATALKAN, DIAMBIL, dan SELESAI",
                ringkasan.get(StatusServis.DIBATALKAN) >= 1 && ringkasan.get(StatusServis.DIAMBIL) >= 1
                && ringkasan.get(StatusServis.SELESAI) >= 1);
        cek("Laporan periode hari ini memuat tiket uji",
                s.laporan(LocalDate.now(), LocalDate.now(), null).stream()
                        .anyMatch(t -> t.getNoTiket().equals(lap[0].getNoTiket())));
        cek("Laporan per teknisi TEK04 memuat tiket televisi dan tidak memuat tiket laptop",
                s.laporan(LocalDate.now(), LocalDate.now(), "TEK04").stream()
                        .anyMatch(t -> t.getNoTiket().equals(tv.getNoTiket()))
                && s.laporan(LocalDate.now(), LocalDate.now(), "TEK04").stream()
                        .noneMatch(t -> t.getNoTiket().equals(lap[0].getNoTiket())));
        boolean periodeSalah = false;
        try {
            s.laporan(LocalDate.now(), LocalDate.now().minusDays(1), null);
        } catch (DataTidakValidException e) {
            periodeSalah = true;
        }
        cek("Periode laporan terbalik ditolak", periodeSalah);

        // Manajemen teknisi
        boolean usernameKembar = false;
        try {
            s.tambahTeknisi("Uji Teknisi", "081377700001", KategoriPerangkat.LAPTOP, "budi", "rahasia123");
        } catch (DataTidakValidException e) {
            usernameKembar = true;
        }
        cek("Username teknisi yang sudah dipakai ditolak", usernameKembar);
    }
}
