-- Skema Database Sistem Manajemen Hotel Nusantara (MySQL 8.x)
CREATE DATABASE IF NOT EXISTS hotel_nusantara
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE hotel_nusantara;

CREATE TABLE IF NOT EXISTS users (
    id_user INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(128) NOT NULL,
    nama_lengkap VARCHAR(100) NOT NULL,
    role ENUM('ADMIN', 'RESEPSIONIS') NOT NULL DEFAULT 'ADMIN'
);

CREATE TABLE IF NOT EXISTS kamar (
    nomor_kamar VARCHAR(10) PRIMARY KEY,
    tipe ENUM('Standard', 'Deluxe', 'Suite') NOT NULL,
    harga_per_malam INT NOT NULL CHECK (harga_per_malam > 0),
    status ENUM('Kosong', 'Terisi', 'Perlu Dibersihkan', 'Perbaikan') NOT NULL DEFAULT 'Kosong'
);

CREATE TABLE IF NOT EXISTS tamu (
    id_tamu INT AUTO_INCREMENT PRIMARY KEY,
    nama VARCHAR(100) NOT NULL,
    no_hp VARCHAR(30) NOT NULL DEFAULT '-',
    no_identitas VARCHAR(50) NOT NULL DEFAULT '-'
);

CREATE TABLE IF NOT EXISTS transaksi (
    id_transaksi VARCHAR(20) PRIMARY KEY,
    nomor_kamar VARCHAR(10) NOT NULL,
    id_tamu INT NOT NULL,
    waktu_check_in DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    waktu_check_out DATETIME NULL,
    lama_inap INT NOT NULL CHECK (lama_inap > 0),
    total_bayar BIGINT NOT NULL CHECK (total_bayar >= 0),
    status ENUM('Aktif (Check-In)', 'Selesai (Check-Out)') NOT NULL DEFAULT 'Aktif (Check-In)',
    CONSTRAINT fk_transaksi_kamar FOREIGN KEY (nomor_kamar) REFERENCES kamar(nomor_kamar) ON UPDATE CASCADE,
    CONSTRAINT fk_transaksi_tamu FOREIGN KEY (id_tamu) REFERENCES tamu(id_tamu) ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS tugas_harian (
    id_tugas INT AUTO_INCREMENT PRIMARY KEY,
    judul VARCHAR(255) NOT NULL,
    selesai TINYINT(1) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS catatan_shift (
    id_catatan INT PRIMARY KEY,
    isi TEXT NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Data awal (seed): admin / admin123 (ADMIN), resepsionis / resepsionis123 (RESEPSIONIS)
INSERT IGNORE INTO users (username, password, nama_lengkap, role) VALUES
('admin', 'sha256$90964594473c2b731266edf2961f396c$33e762b3458a0e9efa030aeaefc03670ed4a6dbd7894daee25f8987b6b791fab', 'Administrator Hotel', 'ADMIN'),
('resepsionis', 'sha256$4fb6f18d08867c25328006f82c386cb3$c490f4f31ddef488f66cb49f0ceb517d2616bebff74b3c3538b905147eaf2dde', 'Resepsionis Shift', 'RESEPSIONIS');

INSERT IGNORE INTO kamar (nomor_kamar, tipe, harga_per_malam, status) VALUES
('101', 'Standard', 350000, 'Kosong'),
('102', 'Standard', 350000, 'Terisi'),
('103', 'Standard', 350000, 'Kosong'),
('104', 'Standard', 350000, 'Kosong'),
('201', 'Deluxe', 550000, 'Kosong'),
('202', 'Deluxe', 550000, 'Kosong'),
('203', 'Deluxe', 550000, 'Terisi'),
('204', 'Deluxe', 550000, 'Kosong'),
('301', 'Suite', 850000, 'Kosong'),
('302', 'Suite', 850000, 'Kosong'),
('303', 'Suite', 850000, 'Kosong'),
('304', 'Suite', 850000, 'Kosong');

INSERT IGNORE INTO tamu (id_tamu, nama, no_hp, no_identitas) VALUES
(1, 'Budi Santoso', '08123456789', '6371011203980001'),
(2, 'Rina Maulida', '08529876543', '6372054408990002');

INSERT IGNORE INTO transaksi (id_transaksi, nomor_kamar, id_tamu, lama_inap, total_bayar, status) VALUES
('TRX-001', '102', 1, 2, 700000, 'Aktif (Check-In)'),
('TRX-002', '203', 2, 3, 1650000, 'Aktif (Check-In)');

INSERT IGNORE INTO tugas_harian (id_tugas, judul, selesai) VALUES
(1, 'Cek kesiapan housekeeping kamar 101 & 201', 1),
(2, 'Konfirmasi sarapan tamu Deluxe kamar 203', 0),
(3, 'Verifikasi pembayaran check-in shift pagi', 0),
(4, 'Rekap laporan harian sebelum pergantian shift', 0);

INSERT IGNORE INTO catatan_shift (id_catatan, isi) VALUES
(1, 'Shift Pagi:\n- Kamar 102 (Budi Santoso) minta extra pillow.\n- Kamar 203 (Rina Maulida) konfirmasi sarapan jam 07.30.\n- AC kamar 301 sudah dicek teknisi, kondisi normal.');
