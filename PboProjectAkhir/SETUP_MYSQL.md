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
3. Pilih file `mysql-connector-j-9.1.0.jar` (atau versi `mysql-connector-j` 8.x/9.x lainnya).
4. Jalankan project (`F6`). Indikator di halaman Login dan Sidebar akan berubah menjadi **MySQL Terhubung**.

Catatan: Jika MySQL belum berjalan atau file JAR belum ditambahkan, aplikasi tetap bisa dibuka dalam **Mode Offline (In-Memory)** untuk pengujian antarmuka.
