# GalleryCam

GalleryCam adalah aplikasi Android native untuk mengambil foto dan melihat gambar yang tersimpan di perangkat.

## Fitur saat ini

- Pratinjau kamera belakang dan pengambilan foto melalui CameraX.
- Foto disimpan sebagai JPEG di `Pictures/GalleryCam` menggunakan MediaStore.
- Galeri foto terbaru, pratinjau foto, serta berbagi melalui aplikasi lain.
- Permintaan izin kamera dan akses gambar mengikuti versi Android.
- Antarmuka Kotlin + Jetpack Compose + Material 3.

## Persyaratan

- Android Studio dengan JDK 17.
- Android Gradle Plugin 8.7.3 dan Gradle 8.9 atau lebih baru.
- `minSdk 29` (Android 10), `compileSdk 35`, dan `targetSdk 35`.

Buka repository ini di Android Studio, biarkan Gradle melakukan sinkronisasi, lalu jalankan konfigurasi `app` pada emulator/perangkat. Emulator harus menyediakan kamera virtual untuk menguji pratinjau.

## Izin dan privasi

Izin kamera hanya digunakan untuk mengambil foto. Akses gambar diminta saat tab Galeri dibuka; pada Android 14+ pengguna dapat memberikan akses ke foto pilihan saja. Aplikasi menggunakan MediaStore dan tidak meminta izin akses penyimpanan luas.

## Build dari terminal

```bash
gradle assembleDebug
```

Jika Android SDK belum terdeteksi, atur `ANDROID_HOME` atau konfigurasi lokasi SDK melalui Android Studio.
