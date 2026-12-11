# UI Editor

Editor visual layout Android di HP. Rancang layout dari nol: tambah komponen
(Teks, Tombol, Gambar, Kartu, Daftar, Input) ke kanvas, edit warna, ukuran
teks, radius, padding, dan lebar tiap komponen, lalu ekspor hasilnya sebagai
kode XML layout Android atau kode Jetpack Compose.

- Package: `com.vinoxda24.uieditor`
- Native Kotlin + Jetpack Compose, minSdk 26, targetSdk 34
- Bahasa Indonesia, tema gelap

## Build

Build lewat GitHub Actions (workflow `Android CI`): `assembleRelease`.
Artefak `ui-editor-release-unsigned` lalu ditandatangani dengan keystore EC.

## v0.1.0

- Kanvas preview live + panel editor
- 6 jenis komponen, edit per komponen (warna latar/teks + hex, ukuran teks,
  radius, padding, lebar penuh/setengah, naik/turun/hapus)
- Warna global: aksen + latar kanvas
- Ekspor: salin/bagikan XML layout dan kode Compose
