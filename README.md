# SmartFix: Smart Device Repair and Maintenance System

Aplikasi desktop Java Swing + MySQL untuk mengelola jasa perbaikan perangkat elektronik
(smartphone, laptop, televisi): penerimaan keluhan, penugasan teknisi, pemeriksaan, estimasi biaya,
stok suku cadang, status perbaikan, pembayaran, dan garansi.

UAS Pemrograman Berorientasi Objek 2026/2027, tema D19, Kelompok 9, Kelas AB.
Program Studi Informatika, Fakultas Teknik, Universitas Siliwangi. Dosen: Rohmat Gunawan, M.T.

## Anggota

| Nama | NPM |
|-|-|
| Ikmal Fitra Fadilah | 257006111001 |
| Ikmal Firmansyah | 257006111013 |
| Bagas Saputra | 257006111018 |

## Teknologi

- Java (JDK 26 di komputer pengembang, kode kompatibel Java 17 ke atas)
- Apache NetBeans 31, project jenis Ant
- Java Swing (GUI Builder NetBeans)
- MySQL via Laragon, akses lewat JDBC dengan pola DAO
- MySQL Connector/J (file JAR di folder `lib`)

## Struktur folder

```
db/        skema dan data awal MySQL
lib/       library JAR (MySQL Connector/J)
src/smartfix/
    model/       kelas domain (Pengguna, Perangkat, TiketServis, dan lainnya)
    exception/   exception khusus
    dao/         akses database (KoneksiDB, *DAO)
    service/     logika bisnis (LayananServis)
    view/        form Swing (UiUtil dan Navigasi dipakai bersama semua form)
test/      ModelSmokeTest (tanpa database), DaoSmokeTest (MySQL, di-rollback), LayananServisTest (alur lengkap 14 skenario, membersihkan datanya sendiri)
HANDOFF.md catatan kontrak kelas, keputusan, dan status pengerjaan
```

## Cara menjalankan

1. Nyalakan MySQL di Laragon.
2. Buka HeidiSQL, jalankan `db/schema.sql`, lalu `db/seed.sql`.
3. Buka project di NetBeans dan pastikan JAR Connector/J ada di `lib` dan terdaftar di Libraries.
4. Klik kanan project, Properties, Run, isi Main Class dengan `smartfix.Main`, lalu jalankan project (F6). Form Login yang tampil pertama.

Akun awal: `admin` / `admin123`, teknisi `budi`, `dewi`, `agus`, `rina` / `teknisi123`.

## Uji cepat model

Klik kanan `test/smartfix/ModelSmokeTest.java` di NetBeans, lalu pilih Run File.
Semua baris harus berawalan `[OK]`.

## Alur kerja tim

- Branch `main` hanya berisi kode yang sudah jalan.
- Setiap anggota bekerja di branch sendiri (misalnya `feat/dao`, `feat/service`, `feat/view`), lalu pull request.
- Baca `HANDOFF.md` sebelum mulai dan perbarui setelah selesai satu bagian.
- Jangan commit `nbproject/private/` dan `config.properties` (sudah diabaikan lewat `.gitignore`).
