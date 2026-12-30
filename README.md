# ZX Grade

Aplikasi edit foto Android berbasis **Kotlin**, **Jetpack Compose**, dan **OpenGL** dengan fokus pada *color grading* dan **AI Masking** (*Subjek* & *Latar*) secara *real-time*.

> **Status Rilis:** `v1.5.4-beta` (`versionCode = 28`) — **Beta Test**. Baru diuji awal di perangkat Android (Infinix); stabilitas di merek/tipe HP lain belum terjamin.

## Fitur Utama
* **Color Grading Real-Time:** penyesuaian dasar, HSL, *color wheels*, detail, dan rasio langsung terlihat di kanvas.
* **AI Masking (Subjek & Latar):** pengaturan cahaya, kontras, saturasi, dan *warmth* terpisah per lapisan tanpa perlu menahan tombol **Asli**.
* **Intip Area:** panduan warna (*tint*) untuk melihat area yang terdeteksi pada *Subjek* atau *Latar*.
* **Tombol Asli:** khusus untuk membandingkan foto utuh sebelum dan sesudah di-*grading*.
* **Preset & QR:** simpan/impor *preset* serta dukungan kamera/koleksi internal.

## Platform & Batasan
* **Didukung:** Android (paket APK).
* **Tidak didukung:** iOS / iPhone.
* **Catatan perangkat:** perilaku *shader* OpenGL dan deteksi AI dapat berbeda antar-GPU/OEM.

## Build & Arsip
* *Build* otomatis disiapkan lewat **GitHub Actions** (Gradle 8.7 / Java 17).
* Distribusi uji coba privat dan arsip APK dikelola terpisah (misalnya melalui folder Google Drive khusus tester).

## Catatan Perubahan (`v1.5.4-beta`)
* Memindahkan *rendering* **Subjek**, **Latar**, dan **Intip Area** ke luar blok *bypass* **Asli** agar pembaruan berjalan *real-time*.
* Mempertegas *overlay* panduan **Intip Area** dan memicu *redraw* langsung saat deteksi selesai atau *toggle* ditekan.
