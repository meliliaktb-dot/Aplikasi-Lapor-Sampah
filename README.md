# Lapor Sampah (Android Studio, Java)

Aplikasi pelaporan sampah menumpuk sesuai laporan perencanaan:
foto + lokasi GPS + status laporan, data disimpan di **SQLite**, pertukaran data memakai **JSON**.

## Cara menjalankan
1. Buka Android Studio (Koala 2024.1 atau lebih baru) -> **File > Open** -> pilih folder `LaporSampah`.
2. Tunggu *Gradle Sync* selesai (butuh internet untuk pertama kali). Jika muncul tawaran "Update AGP", boleh diabaikan.
3. Pilih emulator/HP (Android 7.0+), tekan **Run**.

## Akun uji coba
| Peran | Email | Kata sandi |
|---|---|---|
| Admin | admin@laporsampah.com | admin123 |
| Masyarakat | warga@contoh.com | warga123 |

Pengguna baru bisa mendaftar lewat menu "Daftar".

## Menguji di emulator
- Lokasi: *Extended controls (...) > Location* -> isi titik lalu **Send**, atau buka Google Maps sekali di emulator.
- Kamera: emulator memakai kamera virtual; atau pakai tombol **Pilih Galeri**.

## Arsitektur
UI (Activity) -> `ApiService` (REST lokal: method + endpoint + JSON) -> `DatabaseHelper` (SQLite).
`JsonHandler` mengubah objek <-> JSON. Endpoint sama dengan Tabel 8 laporan:
`POST /api/register`, `POST /api/login`, `GET /api/laporan`, `GET /api/laporan/{id}`,
`POST /api/laporan`, `PUT /api/laporan/{id}/status`, `GET /api/statistik` (+ `GET/PUT /api/profil`).
Tombol **Lihat data JSON** di halaman detail menampilkan respons JSON aslinya.
