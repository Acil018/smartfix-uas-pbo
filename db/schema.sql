/*
  SmartFix: skema database db_smartfix (MySQL 8, Laragon)
  Dasar: laporan Bab 3.6. Tambahan di luar laporan ditandai "TAMBAHAN" (lihat HANDOFF.md).
  Cara pakai: jalankan file ini lebih dulu, lalu db/seed.sql.
*/

DROP DATABASE IF EXISTS db_smartfix;
CREATE DATABASE db_smartfix CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE db_smartfix;

CREATE TABLE pelanggan (
    id_pelanggan VARCHAR(10) PRIMARY KEY,
    nama         VARCHAR(100) NOT NULL,
    no_hp        VARCHAR(15)  NOT NULL,
    alamat       VARCHAR(200)
);

CREATE TABLE admin (
    id_admin      VARCHAR(10) PRIMARY KEY,
    nama          VARCHAR(100) NOT NULL,
    no_hp         VARCHAR(15) NOT NULL,
    username      VARCHAR(30) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL
);

/* TAMBAHAN: no_hp dibuat NOT NULL karena kelas Pengguna mewajibkan nomor HP valid. */
/* TAMBAHAN: kolom username dan password_hash agar teknisi bisa login (FR-01, UC-01). */
CREATE TABLE teknisi (
    id_teknisi    VARCHAR(10) PRIMARY KEY,
    nama          VARCHAR(100) NOT NULL,
    no_hp         VARCHAR(15) NOT NULL,
    spesialisasi  ENUM('SMARTPHONE','LAPTOP','TELEVISI') NOT NULL,
    aktif         BOOLEAN DEFAULT TRUE,
    username      VARCHAR(30) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE perangkat (
    id_perangkat INT AUTO_INCREMENT PRIMARY KEY,
    id_pelanggan VARCHAR(10) NOT NULL,
    kategori     ENUM('SMARTPHONE','LAPTOP','TELEVISI') NOT NULL,
    merek        VARCHAR(50),
    model        VARCHAR(50),
    nomor_seri   VARCHAR(50),
    FOREIGN KEY (id_pelanggan) REFERENCES pelanggan(id_pelanggan)
);

/* TAMBAHAN: kolom sudah_bayar dan metode_bayar untuk pencatatan pembayaran (FR-11). */
CREATE TABLE tiket_servis (
    no_tiket      VARCHAR(15) PRIMARY KEY,
    id_perangkat  INT NOT NULL,
    id_admin      VARCHAR(10) NOT NULL,
    id_teknisi    VARCHAR(10) NULL,
    keluhan       TEXT NOT NULL,
    status        ENUM('DITERIMA','DIPERIKSA','MENUNGGU_PERSETUJUAN','MENUNGGU_SUKU_CADANG',
                       'DIPERBAIKI','SELESAI','DIAMBIL','DIBATALKAN') DEFAULT 'DITERIMA',
    tgl_masuk     DATETIME NOT NULL,
    tgl_selesai   DATETIME NULL,
    total_biaya   DECIMAL(12,2) DEFAULT 0,
    id_tiket_asal VARCHAR(15) NULL,
    sudah_bayar   BOOLEAN DEFAULT FALSE,
    metode_bayar  ENUM('TUNAI','TRANSFER') NULL,
    FOREIGN KEY (id_perangkat) REFERENCES perangkat(id_perangkat),
    FOREIGN KEY (id_admin)     REFERENCES admin(id_admin),
    FOREIGN KEY (id_teknisi)   REFERENCES teknisi(id_teknisi)
);

CREATE TABLE hasil_pemeriksaan (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    no_tiket          VARCHAR(15) UNIQUE NOT NULL,
    diagnosis         TEXT,
    tingkat_kerusakan ENUM('RINGAN','SEDANG','BERAT'),
    biaya_jasa        DECIMAL(12,2),
    FOREIGN KEY (no_tiket) REFERENCES tiket_servis(no_tiket)
);

CREATE TABLE suku_cadang (
    kode     VARCHAR(10) PRIMARY KEY,
    nama     VARCHAR(100) NOT NULL,
    kategori ENUM('SMARTPHONE','LAPTOP','TELEVISI'),
    harga    DECIMAL(12,2) NOT NULL,
    stok     INT NOT NULL CHECK (stok >= 0)
);

CREATE TABLE item_suku_cadang (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    no_tiket         VARCHAR(15) NOT NULL,
    kode_suku_cadang VARCHAR(10) NOT NULL,
    jumlah           INT NOT NULL,
    harga_satuan     DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (no_tiket)         REFERENCES tiket_servis(no_tiket),
    FOREIGN KEY (kode_suku_cadang) REFERENCES suku_cadang(kode)
);

CREATE TABLE garansi (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    no_tiket    VARCHAR(15) UNIQUE NOT NULL,
    tgl_mulai   DATE,
    tgl_berakhir DATE,
    status      ENUM('AKTIF','KEDALUWARSA','DIKLAIM') DEFAULT 'AKTIF',
    FOREIGN KEY (no_tiket) REFERENCES tiket_servis(no_tiket)
);
