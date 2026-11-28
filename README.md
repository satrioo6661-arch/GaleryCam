# GalleryCam

GalleryCam adalah aplikasi Android yang dirancang untuk membantu pengguna mengambil, mengelola, dan meninjau foto secara sederhana dalam satu aplikasi.

## Dukungan perangkat

- Android 10 (API 29) dan versi yang lebih baru
- Dukungan khusus dan pengujian prioritas untuk Android 15 (API 35)
- Dukungan format kamera modern dengan `CAMERA` dan MediaStore

## Rencana fitur

- Pengambilan foto menggunakan CameraX
- Tampilan galeri berbasis MediaStore
- Pratinjau foto sebelum disimpan
- Filter foto berdasarkan tanggal atau album
- Fitur hapus, bagikan, dan favorit
- Izin kamera dan penyimpanan yang sesuai Android 10–15
- Tampilan modern dengan Material 3

## Teknologi

- Android Studio
- Kotlin
- Jetpack Compose
- CameraX
- Jetpack Navigation
- Coil atau Glide untuk pemuatan gambar

## Pengembangan

```bash
git clone https://github.com/satrioo6661-arch/GaleryCam.git
cd GaleryCam
```

Buka folder proyek dengan Android Studio, sinkronkan Gradle, lalu jalankan aplikasi pada emulator atau perangkat fisik dengan Android 10 atau lebih baru.

## Izin

Aplikasi akan meminta izin `CAMERA`. Untuk Android 10 ke atas, penyimpanan foto dikelola melalui MediaStore agar tidak memerlukan izin penyimpanan yang tidak diperlukan.

## Lisensi

Lisensi proyek belum ditentukan.
