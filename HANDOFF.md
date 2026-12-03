# HANDOFF SmartFix

Terakhir diperbarui: 2 Desember 2026 (cicilan 4). Tenggat pengumpulan: 6 Desember 2026 pukul 23:50.

## 1. Status

| Bagian | Status |
|-|-|
| Repo, README, .gitignore, lisensi | Selesai |
| db/schema.sql dan db/seed.sql | Selesai, sudah dijalankan di Laragon (MySQL 8.4) |
| package exception (3 kelas, plus `KesalahanDatabaseException`) | Selesai |
| package model (enum dan kelas domain) | Selesai, lulus ModelSmokeTest |
| package dao (KoneksiDB, PelangganDAO, TeknisiDAO, TiketServisDAO, SukuCadangDAO, GaransiDAO, plus AdminDAO, PerangkatDAO, DaoUtil) | Selesai, lulus DaoSmokeTest (19) di MySQL 8.4 |
| package service (LayananServis) | Selesai ditulis, lulus LayananServisTest (48) di MariaDB 10.11. **Belum dijalankan di Laragon**, tolong uji |
| package view: UiUtil, Navigasi, Main | Selesai |
| package view: FrmLogin, FrmDashboard, FrmPenerimaan, FrmPenugasan (bagian Bagas) | Selesai, sudah diuji tampilannya dan perilaku tombolnya (17 uji, MariaDB) |
| package view: FrmPelanggan, FrmSukuCadang, FrmPembayaran (ditulis Ikmal Fitra Fadilah) | Selesai, sudah digabung ke main dan dicek di Laragon |
| package view: FrmPemeriksaan, FrmStatusPerbaikan, FrmGaransi, FrmLaporan (ditulis Bagas, dibantu Claude, menggantikan bagian Ikmal Firmansyah) | Selesai, lulus 36 uji perilaku tombol dan alur lewat tampilan (MariaDB) |
| Pengujian 14 skenario, tangkapan layar, laporan | Belum |
| Slide PPTX dan naskah video | Belum |

## 2. Lingkungan

- JDK 26, Apache NetBeans 31, project Ant
- MySQL Laragon, database `db_smartfix`
- MySQL Connector/J 26.10.0 (`lib/mysql-connector-j-26.10.0.jar`)
- Koneksi default: localhost:3306, user `root`, tanpa password. Ubah lewat `config.properties` (contoh: `config.properties.example`)

## 3. Kontrak kelas (jangan ubah signature tanpa kabar ke tim)

Package `smartfix.model`

- Enum: `KategoriPerangkat` (SMARTPHONE, LAPTOP, TELEVISI), `StatusServis`, `TingkatKerusakan` (`getFaktor()`), `StatusGaransi` (AKTIF, KEDALUWARSA, DIKLAIM), `MetodeBayar` (TUNAI, TRANSFER). Nilai `name()` sama persis dengan ENUM di MySQL, jadi DAO cukup memakai `valueOf` dan `name()`.
- `StatusServis`: `bolehKe(StatusServis)`, `isTiketAktif()`
- `Pengguna` (abstract): `getId()`, `getNama()`, `getNoHp()`, `setNoHp()`, `getPeran()`, `static hash(String)`
- `Pelanggan(id, nama, noHp, alamat)`
- `Admin(id, nama, noHp, username, passwordHash)`, `verifikasiLogin(user, pass)`
- `Teknisi(id, nama, noHp, spesialisasi)` dan `Teknisi(id, nama, noHp, spesialisasi, username, passwordHash, aktif)`; `bisaMenerima(kategori)`, `getBeban()`, `tambahTiket()`, `selesaikanTiket()`, `verifikasiLogin()`
- `Perangkat` (abstract): `getKategori()`, `getBiayaJasaDasar()`, `getMasaGaransiHari()`, `static buat(kategori, merek, model, nomorSeri, pemilik)`, `getIdPerangkat()/setIdPerangkat()`
- `Smartphone`, `Laptop`, `Televisi(merek, model, nomorSeri, pemilik)`
- `TiketServis(noTiket, perangkat, keluhan)`: `ubahStatus()`, `tambahItem()`, `hitungBiayaJasa()`, `hitungEstimasi()`, `catatPembayaran(metode)`, `isKlaimGaransi()`, getter/setter lainnya. Untuk DAO: `pulihkanStatus()`, `pulihkanPembayaran()`, `setTglMasuk()`, `setTglSelesai()`
- `HasilPemeriksaan(diagnosis, tingkat)`
- `SukuCadang(kode, nama, kategori, harga, stok)`: `cukup(jml)`, `kurangiStok(jml)`, `tambahStok(jml)`
- `ItemSukuCadang(sukuCadang, jumlah)` dan versi dengan `hargaSatuan` untuk DAO; `getSubtotal()`
- `Garansi(tglMulai, tglBerakhir[, status])`: `masihBerlaku()`, `masihBerlaku(tanggal)`, `tandaiDiklaim()`, `static dariPenyelesaian(tglSelesai, masaHari)`

Package `smartfix.dao`

Semua method DAO menerima `Connection` sebagai parameter pertama dan melempar `SQLException`. `LayananServis` yang membuka koneksi lewat `KoneksiDB.getConnection()` dan mengatur transaksi (`setAutoCommit(false)`, `commit`, `rollback`). Beberapa operasi bisa digabung dalam satu transaksi karena memakai Connection yang sama.

- `KoneksiDB.getConnection()`; `main` untuk uji koneksi
- `PelangganDAO`: `buatIdBaru`, `simpan`, `ubah`, `cariById`, `cari(kata)`, `semua`
- `AdminDAO`: `cariByUsername`
- `TeknisiDAO`: `ambilTeknisiAktif(kategori)`, `semua`, `cariById`, `cariByUsername`, `buatIdBaru`, `simpan`, `ubah`. Teknisi yang dimuat sudah terisi beban dari database.
- `PerangkatDAO`: `simpan` (mengisi ID), `cariByPelanggan`
- `SukuCadangDAO`: `semua`, `cariByKategori`, `cariByKode`, `simpan`, `ubah`, `cekStok` (throws StokTidakCukupException), `kurangiStok` (dijaga di SQL, stok tidak bisa negatif), `tambahStok`
- `TiketServisDAO`: `buatNomorBaru`, `simpan`, `perbarui`, `simpanPemeriksaan`, `simpanItem`, `cariByNo`, `cari(kata)`, `daftar(status)`, `daftarAntre`, `daftarAktifTeknisi`, `ringkasanPerStatus`, `laporan(dari, sampai, idTeknisi)`. Tiket yang dimuat sudah lengkap (pemeriksaan, item, garansi).
- `GaransiDAO`: `simpan(noTiket, garansi)`, `cariByTiket`, `ubahStatus`, `kedaluwarsakan`

Package `smartfix.service`: `LayananServis` (satu-satunya pintu masuk untuk form)

Form tidak boleh memanggil DAO atau JDBC langsung. Setiap method yang mengubah data berjalan dalam satu transaksi (commit bila sukses, rollback bila gagal), dan objek yang dipegang form dikembalikan ke keadaan semula bila transaksi gagal. Setelah operasi sukses, objek `TiketServis` yang sama sudah ter-update, jadi form cukup menampilkan ulang datanya. Pakai `muatTiket(noTiket)` bila ingin data segar dari database.

- Login: `Pengguna login(username, password)` mengembalikan `Admin` atau `Teknisi` (cek `getPeran()` atau `instanceof`). Pesan salah username dan salah password sama.
- Pelanggan: `tambahPelanggan(nama, noHp, alamat)`, `ubahPelanggan`, `cariPelanggan(kata)`, `daftarPelanggan()`, `daftarPerangkat(pelanggan)`
- Penerimaan: `TiketServis buatTiket(Admin pencatat, Perangkat perangkat, String keluhan)`. Pelanggan ikut disimpan bila belum ada. Perangkat dibuat dengan `Perangkat.buat(kategori, merek, model, nomorSeri, pelanggan)`.
- Teknisi: `tambahTeknisi(nama, noHp, spesialisasi, username, password)`, `ubahTeknisi`, `daftarTeknisi()` (sudah berisi beban)
- Penugasan: `Teknisi tugaskanTeknisi(tiket)` otomatis dan `tugaskanTeknisi(tiket, teknisi)` manual, keduanya `throws TeknisiPenuhException`
- Estimasi: `double hitungEstimasi(tiket, diagnosis, tingkat, List<ItemSukuCadang> items) throws StokTidakCukupException`. Bila stok kurang, status tersimpan MENUNGGU_SUKU_CADANG lalu exception dilempar. Setelah restock, panggil method yang sama lagi.
- Persetujuan: `setujuiEstimasi(tiket) throws StokTidakCukupException` (kurangi stok dan status DIPERBAIKI dalam satu transaksi), `batalkan(tiket)` untuk menolak estimasi atau membatalkan
- Penyelesaian: `Garansi selesaikan(tiket)` (null untuk tiket klaim)
- Pembayaran: `catatPembayaran(tiket, MetodeBayar)`, `serahkanPerangkat(tiket)`, `String buatNota(tiket)`, `static String rupiah(double)`
- Garansi: `klaimGaransi(Admin, TiketServis asal, String keluhanBaru, boolean kerusakanSama)` dan versi dengan `LocalDate tanggalKlaim` untuk pengujian, `perbaruiGaransiKedaluwarsa()`
- Suku cadang: `daftarSukuCadang()`, `daftarSukuCadang(kategori)`, `cariSukuCadang(kode)`, `tambahSukuCadang`, `ubahSukuCadang`, `tambahStokSukuCadang(kode, jumlah)`
- Pencarian dan laporan: `muatTiket(no)` (null bila tidak ada), `cariTiket(kata)`, `daftarTiket(status atau null)`, `daftarAntre()`, `daftarTiketTeknisi(teknisi)`, `ringkasanPerStatus()`, `laporan(dari, sampai, idTeknisi atau null)`

Yang perlu ditangkap form: `DataTidakValidException` (tampilkan `getMessage()`), `StokTidakCukupException`, `TeknisiPenuhException`, `KesalahanDatabaseException` (MySQL mati atau query gagal, pesan sudah ramah).

Package `smartfix.exception`

- `KesalahanDatabaseException` adalah **unchecked**, pembungkus SQLException.
- `DataTidakValidException` adalah **unchecked** (RuntimeException), karena dilempar dari setter dan constructor.
- `StokTidakCukupException` dan `TeknisiPenuhException` adalah **checked** (wajib try-catch atau throws).

## 4. Perbedaan dari laporan (laporan perlu disesuaikan)

1. **Tabel `teknisi` ditambah `username` dan `password_hash`.** Laporan menyebut Teknisi bisa login (FR-01), tetapi tabelnya belum punya kolom login. Perbarui tabel di Bab 3.6 dan kelas Teknisi di Bab 3.1.
2. **Tabel `tiket_servis` ditambah `sudah_bayar` dan `metode_bayar`.** Laporan menulis status bayar ada di tiket, tetapi kolomnya belum ada. Perbarui Bab 3.6.
3. **`TiketServis` punya atribut `pencatat` (Admin).** Kolom `id_admin` di database wajib diisi, jadi `LayananServis.buatTiket` nanti menerima parameter tambahan Admin. Perbarui signature di Bab 3.1 dan sequence diagram 3.3.1.
4. **`StatusServis.bolehKe()`** menjalankan aturan BR-03 di dalam enum. Daftar perpindahan lengkapnya ada di kode.
5. **`Garansi` punya `status`** (AKTIF, KEDALUWARSA, DIKLAIM) sesuai kolom database, dan `SukuCadang` punya `kategori`.
6. **Format nomor tiket `TKT-yyMMdd-NNN`** (contoh `TKT-261201-001`), dibuat oleh `TiketServisDAO.buatNomorBaru`. Kolom `no_tiket` hanya VARCHAR(15), jadi format dengan tahun empat digit tidak muat.
7. **Kolom `no_hp` di tabel `admin` dan `teknisi` dibuat NOT NULL**, karena kelas Pengguna menolak nomor HP kosong.
8. **Dua DAO tambahan di luar daftar laporan:** `AdminDAO` (untuk login) dan `PerangkatDAO` (untuk menyimpan perangkat). Perbarui daftar package di Bab 4.2.
9. **`TiketServis.kosongkanItem()` ditambahkan** untuk hitung ulang estimasi setelah restock.
10. **Method `hitungEstimasi` menerima diagnosis, tingkat, dan daftar item**, tidak hanya tiket, karena pemeriksaan dan estimasi disimpan dalam satu transaksi. Signature di Bab 3.1 dan sequence 3.3.3 perlu disesuaikan.
11. **`LayananServis` memakai `batalkan(tiket)` untuk penolakan estimasi**, `catatPembayaran`, `serahkanPerangkat`, `buatNota`, dan `klaimGaransi(Admin, TiketServis asal, keluhan, kerusakanSama)` (laporan menulis `klaimGaransi(g: Garansi)`).

## 5. Data seed dan skenario uji Bab 5

- T-06 dan T-09: `SC005` Keyboard Laptop, Rp200.000, stok 5
- T-08: `SC007` Mainboard TV, stok 1
- T-04: teknisi laptop `TEK01` dan `TEK02`; T-05: isi sampai 3 tiket aktif
- Login: `admin` / `admin123`, `budi` / `teknisi123`
- Setiap kali mengulang uji dari awal, jalankan ulang `schema.sql` lalu `seed.sql`.

## 6. Langkah berikutnya

1. Set Main Class `smartfix.Main`, jalankan aplikasi (F6), coba login `admin` / `admin123`, buat satu tiket lewat Penerimaan, lalu tugaskan lewat Penugasan.
2. Semua form sudah ada. Form bagian Ikmal Firmansyah ditulis Bagas; Ikmal Firmansyah menyusun laporan.
3. Bagas: lanjut mengisi laporan (Bab 4 tangkapan layar, Bab 5 hasil uji lewat tampilan, Bab 3 dan 4 sesuai bagian 4 di atas).
4. Setelah semua form selesai: uji 14 skenario Bab 5 lewat tampilan dan ambil tangkapan layar, lalu slide dan video.

## 7. Pembagian tugas (isi, juga untuk Lampiran 2 laporan)

| Nama | Tugas | Kontribusi |
|-|-|-|
| Bagas Saputra | Model, DAO, service, SQL, FrmLogin, FrmDashboard, FrmPenerimaan, FrmPenugasan, FrmPemeriksaan, FrmStatusPerbaikan, FrmGaransi, FrmLaporan, pengujian | Inti sistem dan sebagian besar form |
| Ikmal Fitra Fadilah | FrmPelanggan, FrmSukuCadang, FrmPembayaran | 3 form (branch feat/view-ikmalfitra) |
| Ikmal Firmansyah | Diagram OOD (Gambar 1 sampai 8), penyusunan laporan | Dokumen analisis, desain, dan laporan |

## 8. Aturan membuat form (wajib sama untuk semua anggota)

Supaya form buatan tiga orang bisa disambung tanpa bentrok:

1. **Satu form satu file** di package `smartfix.view`, nama persis seperti Bab 3.5: `FrmLogin`, `FrmDashboard`, `FrmPelanggan`, `FrmPenerimaan`, `FrmPenugasan`, `FrmPemeriksaan`, `FrmStatusPerbaikan`, `FrmSukuCadang`, `FrmPembayaran`, `FrmGaransi`, `FrmLaporan`.
2. **Kelasnya `extends javax.swing.JFrame`**, dan constructor-nya menerima pengguna yang login: `public FrmContoh(Pengguna pengguna)`. Kecuali `FrmLogin` yang constructor-nya kosong.
3. **Form hanya memakai `LayananServis`.** Jangan `import smartfix.dao.*` dan jangan menulis SQL di form. Buat satu field: `private final LayananServis layanan = new LayananServis();`
4. **Membuka form lain** dari FrmDashboard: `new FrmPelanggan(pengguna).setVisible(true);`. Form anak memakai `setDefaultCloseOperation(DISPOSE_ON_CLOSE)`, hanya FrmDashboard dan FrmLogin yang `EXIT_ON_CLOSE`.
5. **Menangani error di setiap tombol.** Cara paling ringkas: bungkus isi tombol dengan `UiUtil.aman(this, () -> { ... });` (lihat contoh di FrmPenerimaan). Ini setara dengan pola try-catch di bawah. Jangan membiarkan exception lolos ke console:

```java
try {
    // panggil layanan
} catch (DataTidakValidException | StokTidakCukupException | TeknisiPenuhException ex) {
    JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
} catch (KesalahanDatabaseException ex) {
    JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
}
```

6. **Hak akses (NFR-03):** FrmPemeriksaan hanya untuk Teknisi, FrmPelanggan, FrmPenerimaan, FrmPenugasan, FrmSukuCadang, FrmPembayaran, FrmGaransi, dan FrmLaporan hanya untuk Admin, FrmDashboard dan FrmStatusPerbaikan untuk keduanya. FrmDashboard menyembunyikan tombol menu yang tidak boleh diakses perannya (`pengguna instanceof Admin`).
7. **Satu form dikerjakan satu orang.** File `.form` buatan GUI Builder hampir tidak bisa digabung otomatis oleh Git, jadi dua orang tidak boleh mengedit form yang sama.
8. **Nama komponen:** awalan jenis komponen, misalnya `txtNama`, `btnSimpan`, `cmbKategori`, `tblTiket`, `lblEstimasi`, `areaKeluhan`.

## 8b. Kelas bersama yang sudah tersedia (pakai, jangan tulis ulang)

Semua ada di package `smartfix.view`. Contoh pemakaian yang lengkap: baca `FrmPenerimaan.java` dan `FrmPenugasan.java`.

| Kelas atau method | Kegunaan |
|-|-|
| `UiUtil.siapkan(this, "Judul", lebar, tinggi)` | judul jendela, ukuran, posisi tengah, tutup dengan dispose. Panggil pertama di constructor |
| `UiUtil.header("Judul", "keterangan")` | header biru, pasang di `BorderLayout.NORTH` |
| `UiUtil.bagian("Judul")` | panel putih berbingkai untuk mengelompokkan isi |
| `UiUtil.panelBeralur()` dan `UiUtil.baris(panel, y, "Label", komponen)` | form "label dan isian" yang rapi |
| `UiUtil.tombolUtama("Simpan")` dan `UiUtil.tombol("Reset")` | tombol biru untuk aksi utama dan tombol biasa |
| `UiUtil.modelTabel("Kolom1", ...)`, `UiUtil.tabel(model)`, `UiUtil.gulir(tabel)`, `UiUtil.lebarKolom(tabel, 100, 200, ...)` | tabel seragam yang tidak bisa diedit |
| `UiUtil.aman(this, () -> {...})` | penanganan error baku untuk isi tombol |
| `UiUtil.info/peringatan/error/konfirmasi(this, "pesan")` | kotak dialog |
| `UiUtil.waktu(LocalDateTime)`, `UiUtil.teksStatus(enum)`, `LayananServis.rupiah(double)` | format tampilan |
| `Navigasi.buka(this, "FrmNama", pengguna, saatTutup)` | membuka form lain lewat nama kelas |

**Form baru otomatis muncul di FrmDashboard** (daftar `MENU` sudah memuat semua nama form dan hak akses per peran), jadi tidak perlu mengedit FrmDashboard.

**Menjalankan satu form tanpa login:** buka `test/smartfix/BukaForm.java`, ubah konstanta `FORM`, `PENGGUNA`, dan `SANDI`, lalu klik kanan dan Run File (Shift+F6). Jangan commit perubahan konstanta itu.

**Menjalankan seluruh aplikasi:** klik kanan project, Properties, Run, isi Main Class dengan `smartfix.Main`. Lalu tekan F6.

## 9. Usulan pembagian form

| Pemegang | Form |
|-|-|
| Bagas | FrmLogin, FrmDashboard, FrmPenerimaan, FrmPenugasan |
| Ikmal Fitra Fadilah | FrmPelanggan, FrmSukuCadang, FrmPembayaran |
| Ikmal Firmansyah | FrmPemeriksaan, FrmStatusPerbaikan, FrmGaransi, FrmLaporan |

Pembagian ini boleh diubah, asal dicatat di sini. Branch tiap orang: `feat/view-nama`, misalnya `feat/view-bagas`.

