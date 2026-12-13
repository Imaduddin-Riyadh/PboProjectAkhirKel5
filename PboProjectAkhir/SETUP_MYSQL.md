# Panduan Setup MySQL JDBC (Hotel Nusantara)

## 1. Jalankan Database MySQL
Pilih salah satu cara berikut:
- **Docker Compose:** Buka terminal di folder `PboProjectAkhir/database`, lalu jalankan:
  ```bash
  docker compose up -d
  ```
  File `hotel_nusantara.sql` akan dijalankan otomatis saat container pertama kali dibuat.
- **Laragon / MySQL lokal (HeidiSQL / DBeaver):** Buka dan jalankan seluruh isi `database/hotel_nusantara.sql` pada server MySQL 8.x Anda.

## 2. Sesuaikan `db.properties`
Buka `db.properties` di folder utama `PboProjectAkhir` dan samakan dengan kredensial MySQL Anda (untuk Laragon default, kosongkan `db.password`):
```properties
db.host=localhost
db.port=3306
db.name=hotel_nusantara
db.user=root
db.password=
```

## 3. Tambahkan Driver JDBC di Apache NetBeans
1. Buka project `PboProjectAkhir` di Apache NetBeans.
2. Klik kanan **Libraries** -> **Add JAR/Folder...**
3. Pilih file `mysql-connector-j-26.10.0.jar` di folder induk repository (atau versi `mysql-connector-j` 8.x/9.x/26.x yang kompatibel).
4. Jalankan project (`F6`). Indikator di halaman Login dan Sidebar akan berubah menjadi **MySQL Terhubung**.

## 4. Akun Default dan Hak Akses
Aplikasi menyediakan dua akun bawaan (berlaku di MySQL maupun Mode Offline):
- **Admin:** `admin` / `admin123` (`ADMIN`), memiliki akses penuh termasuk Tambah Kamar, Edit Harga, Hapus Kamar, dan Mode Perbaikan.
- **Resepsionis:** `resepsionis` / `resepsionis123` (`RESEPSIONIS`), memiliki akses operasional front desk (Check-In, Perpanjang Inap, Check-Out, Tandai Kamar Siap, Struk, Laporan, Tugas Harian, dan Catatan Shift).

## 5. Migrasi Skema Otomatis
Saat aplikasi terhubung ke MySQL (pada saat startup atau login), `HotelService` otomatis menjalankan pemeriksaan dan migrasi skema secara idempoten:
- Menambahkan kolom `users.role` (`ADMIN` / `RESEPSIONIS`) dan memperluas `users.password` ke `VARCHAR(128)` jika masih memakai skema lama.
- Mengonversi password plaintext lama menjadi hash salted SHA-256 (`sha256$<salt>$<hash>`) serta menambahkan akun default `resepsionis` jika belum tersedia.
- Memperbarui `ENUM` kolom `kamar.status` menjadi `Kosong`, `Terisi`, `Perlu Dibersihkan`, dan `Perbaikan`.

Catatan: Jika MySQL belum berjalan atau file JAR belum ditambahkan, aplikasi tetap bisa dibuka dalam **Mode Offline (In-Memory)** untuk pengujian antarmuka.
