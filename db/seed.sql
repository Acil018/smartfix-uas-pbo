/*
  SmartFix: data awal untuk pengembangan dan pengujian.
  Jalankan setelah db/schema.sql.

  Akun login:
    admin  / admin123
    budi, dewi, agus, rina (teknisi) / teknisi123
  Password disimpan sebagai SHA-256 (sama dengan Pengguna.hash di Java).
*/

USE db_smartfix;

INSERT INTO admin (id_admin, nama, no_hp, username, password_hash) VALUES
('Aitem_suku_cadangitem_suku_cadangsuku_cadangsuku_cadangDM01', 'Admin Utama', '081234567890', 'admin',
 '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9');

INSERT INTO teknisi (id_teknisi, nama, no_hp, spesialisasi, aktif, username, password_hash) VALUES
('TEK01', 'Budi Santoso',  '081200000001', 'LAPTOP',     TRUE, 'budi',
 '89f4c09f0710cd9ccbb2dbf74df4f22c931902a9127965b5b6afd74937bf957d'),
('TEK02', 'Dewi Lestari',  '081200000002', 'LAPTOP',     TRUE, 'dewi',
 '89f4c09f0710cd9ccbb2dbf74df4f22c931902a9127965b5b6afd74937bf957d'),
('TEK03', 'Agus Pratama',  '081200000003', 'SMARTPHONE', TRUE, 'agus',
 '89f4c09f0710cd9ccbb2dbf74df4f22c931902a9127965b5b6afd74937bf957d'),
('TEK04', 'Rina Marlina',  '081200000004', 'TELEVISI',   TRUE, 'rina',
 '89f4c09f0710cd9ccbb2dbf74df4f22c931902a9127965b5b6afd74937bf957d');

INSERT INTO pelanggan (id_pelanggan, nama, no_hp, alamat) VALUES
('PLG001', 'Siti Aminah',   '081355500001', 'Jl. Siliwangi No. 10, Tasikmalaya'),
('PLG002', 'Rudi Hartono',  '081355500002', 'Jl. Dr. Soekardjo No. 25, Tasikmalaya');

/*
  Stok awal sengaja disesuaikan dengan skenario pengujian Bab 5:
    SC005 Keyboard Laptop  Rp200.000, stok 5  (T-06 dan T-09)
    SC007 Mainboard TV     Rp400.000, stok 1  (T-08: butuh 3, stok 1)
*/
INSERT INTO suku_cadang (kode, nama, kategori, harga, stok) VALUES
('SC001', 'LCD Smartphone 6.5 inch',  'SMARTPHONE', 350000, 5),
('SC002', 'Baterai Smartphone',       'SMARTPHONE', 120000, 10),
('SC003', 'SSD Laptop 256GB',         'LAPTOP',     450000, 4),
('SC004', 'RAM DDR4 8GB',             'LAPTOP',     300000, 5),
('SC005', 'Keyboard Laptop',          'LAPTOP',     200000, 5),
('SC006', 'Backlight TV 32 inch',     'TELEVISI',   275000, 3),
('SC007', 'Mainboard TV',             'TELEVISI',   400000, 1),
('SC008', 'Power Supply TV',          'TELEVISI',   225000, 2);
