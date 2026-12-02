CREATE DATABASE koleksi_novel;
USE koleksi_novel;

CREATE TABLE novel (
    id INT AUTO_INCREMENT PRIMARY KEY,
    judul VARCHAR(100) NOT NULL,
    penulis VARCHAR(100) NOT NULL,
    genre VARCHAR(50) NOT NULL
);