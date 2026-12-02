# HANDOFF SmartFix

Terakhir diperbarui: 2 Desember 2026. Tenggat pengumpulan: 6 Desember 2026 pukul 23:50.

## 1. Status

| Bagian | Status |
|-|-|
| Repo, README, .gitignore, lisensi | Selesai |
| db/schema.sql dan db/seed.sql | Selesai, sudah dijalankan di Laragon (MySQL 8.4) |
| package exception (3 kelas, plus `KesalahanDatabaseException`) | Selesai |
| package model (enum dan kelas domain) | Selesai, lulus ModelSmokeTest |
| package dao (KoneksiDB, PelangganDAO, TeknisiDAO, TiketServisDAO, SukuCadangDAO, GaransiDAO, plus AdminDAO, PerangkatDAO, DaoUtil) | Selesai, lulus DaoSmokeTest (19) di MySQL 8.4 |
| package service (LayananServis) | Selesai ditulis, lulus LayananServisTest (48) di MariaDB 10.11. **Belum dijalankan di Laragon**, tolong uji |
| package view (11 form) | Belum |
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

1. Run File `test/smartfix/LayananServisTest.java` di Laragon (harus `Hasil: 48 lulus, 0 gagal`). Uji ini membersihkan data ujinya sendiri.
2. Cicilan 4: form Swing, dimulai dari FrmLogin, FrmDashboard, FrmPenerimaan. Form hanya memanggil `LayananServis`.
3. Cicilan 5 dan seterusnya: FrmPenugasan, FrmPemeriksaan, FrmStatusPerbaikan, FrmSukuCadang, FrmPembayaran, FrmGaransi, FrmLaporan, FrmPelanggan.
4. Isi hasil aktual 14 skenario di Bab 5 (T-01 sampai T-14 sudah tercakup di `LayananServisTest`, tinggal diuji lewat tampilan).

## 7. Pembagian tugas (isi, juga untuk Lampiran 2 laporan)

| Nama | Tugas | Kontribusi |
|-|-|-|
| Bagas Saputra | | |
| Ikmal Fitra Fadilah | | |
| Ikmal Firmansyah | | |
