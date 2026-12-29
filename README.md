# Kinora — Teman keluarga untuk hari persekolahan

<div align="center">

![Kinora](brand/kinora-logo.svg)

**Keluarga Seiring, Hidup Teratur.**

*Family life, in sync.*

[![Platform: Android](https://img.shields.io/badge/Platform-Android%20Native%20(API%2026%2B)-3DDC84.svg?logo=android&logoColor=white)](https://developer.android.com/)
[![Language: Kotlin](https://img.shields.io/badge/Language-Kotlin%202.4-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-174C43.svg?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Database: Room](https://img.shields.io/badge/Storage-Room%20DB%20(Local--First)-F43F5E.svg)](https://developer.android.com/training/data-storage/room)
[![Map: OpenStreetMap](https://img.shields.io/badge/Maps-OpenStreetMap%20(OSRM)-7EBC6F.svg?logo=openstreetmap&logoColor=white)](https://www.openstreetmap.org/)
[![Design: Status cards](https://img.shields.io/badge/Design-Hero%20%2B%20Status%20Cards-174C43.svg)]()
[![Version](https://img.shields.io/badge/Version-v1.2.0%20%28unreleased%29-174C43.svg)](RELEASE_NOTES.md) [![Android CI](https://github.com/manaphassan/Kinora/actions/workflows/android.yml/badge.svg)](https://github.com/manaphassan/Kinora/actions/workflows/android.yml)

</div>

---

## 📖 Pengenalan (Overview)

**Kinora** membantu ibu bapa, penjaga dan anak-anak di Malaysia merancang hari persekolahan bersama. Semak jadual pagi dan petang, atur waktu menghantar dan menjemput anak, kemudian sediakan pakaian dan buku untuk esok. Aplikasi Android ini menyokong SK, SRA/SRAI dan tadika termasuk PASTI.

**Kinora** helps Malaysian families plan school days together, from the first drop-off to packing tomorrow’s bag. Parents and children can use separate profiles on one Android device.

## Identiti Kinora

*Kin* bermaksud keluarga. Bunyi *-ora* mengingatkan kita kepada suasana rumah apabila setiap orang tahu apa yang perlu dilakukan seterusnya.

[Cerita Kinora / Our story](BRAND_STORY.md) · [Panduan jenama / Brand guidelines](BRAND_DESIGN_SYSTEM.md)

> **Nota peralihan:** Kinora ialah nama baharu Slotify. Nama aplikasi, ikon pelancar dan tema Android kini menggunakan identiti Kinora. Repositori kini di [manaphassan/Kinora](https://github.com/manaphassan/Kinora). ID aplikasi `my.slotify.app` dan arahan binaan kekal sama. Lihat [rujukan teknikal](MASTER_DOCUMENTATION.md#-3-design-system) untuk tema semasa.

---

## ✨ Ciri-Ciri Utama (Core Features)

```mermaid
graph TD
    A["Kinora"]
    A --> B["📅 Jadual Waktu Dwi-Sesi\n(Pagi SRA + Petang SK & Putaran Sesi)"]
    A --> C["🎒 Pembantu Beg Sekolah\n(Buku Kena Bawa +5 ⭐ Bintang)"]
    A --> D["👕 Panduan Pakaian Mingguan\n(Rasmi, Sukan, Koku, Baju Melayu)"]
    A --> E["🚐 Logistik Peta & Van Sekolah\n(Van A, Van Sekolah B, Laluan Abah)"]
    A --> F["⭐ Bank Ganjaran Bintang\n(Tebus Roblox, Mainan & Kelulusan PIN)"]
    A --> G["💰 Duit Poket & Yuran\n(Belanja Kantin & Peringatan PIBG)"]
```

### 1. 📅 Jadual Waktu Dwi-Sesi & Putaran Sesi (Sesi Pagi / Petang)
- Menyokong jadual persekolahan dwi-sesi serentak: **Sesi Pagi (SRA)** dan **Sesi Petang (SK)**, serta **Sesi Penuh Integrasi (SRAI)** dan **Tadika / PASTI**.
- **Hari:** Semua sesi anak dipaparkan mengikut masa, termasuk jeda dan pertindihan. Tekan **+** di sebelah sekolah yang betul untuk menambah kelas. Paparan mingguan masih boleh ditukar mengikut sesi.
- **Persediaan:** Semak pakaian dan buku untuk hari persekolahan seterusnya. Waktu sesi sahaja bukan jadual mata pelajaran.

### 2. 🎒 Buku Kena Bawa (School Bag Pack Helper)
- Menjana senarai semak buku teks, buku latihan, dan buku aktiviti yang perlu dimasukkan ke dalam beg sekolah berdasarkan jadual hari esok.
- Memberikan kepuasan dan ganjaran segera **`+5 ⭐ Bintang`** kepada anak apabila beg siap dikemas sebelum jam 9:00 malam.

### 3. 👕 Panduan Pakaian & Uniform Mingguan
- Peringatan automatik etika pemakaian harian mengikut hari persekolahan:
  - **Isnin:** Uniform Rasmi KPM (Kemeja Putih + Seluar Biru / Baju Kurung).
  - **Selasa:** Baju Sukan / Rumah Sukan.
  - **Rabu:** Uniform Lengkap Unit Beruniform (Pengakap, TKRS, Puteri Islam).
  - **Khamis:** Baju Koko T-Shirt / Batik Rasmi Sekolah.
  - **Jumaat:** Baju Melayu Putih Lengkap (Samping & Songkok) / Baju Kurung.

### 4. 🚐 Jemput anak
- Ibu bapa boleh menyemak waktu tamat semua sesi hari ini tanpa membuka peta atau memberi akses lokasi. Jadual menggunakan minggu Isnin–Jumaat dan bukan rekod kehadiran.
- Pilih **Siapa jemput?** untuk menetapkan penjemput. Tekan **Sahkan jemputan** selepas anak dijemput. Pengesahan boleh dibatalkan. Rekod hari ini dikongsi oleh kedua-dua profil ibu bapa pada peranti ini sahaja, tanpa penyegerakan atau mesej kepada penjemput.
- **Buka peta dan laluan** untuk melihat lokasi. Peta dan pengiraan laluan menggunakan perkhidmatan dalam talian. Simulasi laluan bukan penjejakan van sebenar dan tidak mengesahkan jemputan.

### 5. 🎒 Peringatan Hantar Beg Transit Pagi
- Modul khas untuk Abah sebelum keluar rumah: Peringatan menghantar beg transit dan baju salin SK Adam/Aisyah terus ke Taska Ceria supaya sedia digunakan pada waktu tengah hari.

### 6. ⭐ Bank Ganjaran Bintang & Motivasi Anak
- Murid mengumpul syiling bintang (`⭐`) melalui penyiapan kerja rumah (`+10 ⭐`), kemas beg (`+5 ⭐`), dan pencapaian PBD (TP5/TP6) / UASA (Gred A).
- **Katalog Penebusan Hadiah:** Anak boleh memohon tebusan ganjaran (Main Roblox/iPad 1 jam, beli mainan Hot Wheels, makan ais krim) yang dilindungi oleh kelulusan PIN ibu bapa.

### 7. 💰 Duit Poket Kantin & Hab Peringatan Yuran
- Catat bajet harian duit poket kantin anak; baki belanja yang dijimatkan automatik masuk ke dalam tabung simpanan digital dan ditukar kepada bintang tambahan.
- Notifikasi tarikh akhir yuran bulanan van sekolah, yuran transit taska, tadika, yuran buku, dan yuran PIBG tahunan.

### 8. 🌐 Dwisistem Bahasa (Bahasa Melayu & English)
- Dibina dengan dwibahasa penuh: **Bahasa Melayu sebagai bahasa lalai rasmi** dengan suis penukaran ke **English** dalam tetapan.

---

## 🏛️ Seni Bina Sistem (Architecture & Tech Stack)

```
┌──────────────────────────────────────────────────────────────────┐
│                   KINORA ANDROID  ARCHITECTURE                   │
├──────────────────────────────────────────────────────────────────┤
│  📱 Presentation Layer : Jetpack Compose + Navigation Compose    │
│  🎨 Design System      : Kinora tokens + hero & status cards    │
│  🧠 State & Logic      : ViewModels (StateFlow) + Repositories   │
│  💾 Data Storage       : Room 2.8 (v8) + DataStore (Local-First) │
│  🗺️ Map & Routing      : OpenStreetMap (OSMDroid + OSRM Engine)  │
│  ⏰ Background Engine  : AndroidX WorkManager (Alarms & Alerts)  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 📂 Struktur Direktori Repositori

```
Kinora/
├── app/                               # Modul Utama Android
│   ├── src/main/java/my/slotify/app/
│   │   ├── SlotifyApplication.kt      # Inisialisasi Pangkalan Data & Seeder
│   │   ├── MainActivity.kt            # Navigasi Bawah & Aliran Skrin
│   │   ├── core/
│   │   │   ├── designsystem/theme/    # Warna, tipografi dan tema Android
│   │   │   ├── model/                 # Kamus Subjek KPM (SubjectMeta.kt)
│   │   │   ├── database/              # Room Entities, DAO, Database & Seeder
│   │   │   └── routing/               # Enjin Laluan OSRM OpenStreetMap
│   │   └── feature/
│   │       ├── dashboard/             # Skrin Dashboard Harian, Beg & Baju
│   │       ├── timetable/             # Skrin Jadual Waktu & Putaran Sesi
│   │       ├── logistics/             # Skrin Peta & Pengesanan Laluan Van
│   │       ├── rewards/               # Skrin Bank Ganjaran & Tebus Hadiah
│   │       └── finance/               # Skrin Duit Poket & Peringatan Yuran
│   └── src/main/res/                  # Sumber Dwisistem Bahasa (values/ & values-en/)
├── drop/                              # 📥 Folder Drop: Letak nota, foto slip jadual & idea
├── BRAND_DESIGN_SYSTEM.md             # Panduan identiti visual dan bahasa Kinora
├── BRAND_STORY.md                     # Cerita Kinora (BM/EN)
├── MASTER_DOCUMENTATION.md            # Dokumentasi Teknikal & Seni Bina Penuh
├── ROADMAP.md                         # Pelan Hala Tuju Pembangunan (Carta Gantt)
├── MILESTONES.md                      # Senarai Semak & Kriteria Keluaran
└── README.md                          # Dokumentasi Utama Repositori
```

---

## 📥 Folder Drop Idea (`/drop`)

Folder [`/drop`](drop/) disediakan khas untuk anda mencampakkan sebarang bahan mentah pada bila-bila masa:
- 📸 Foto / tangkapan skrin slip jadual waktu anak.
- 📝 Nota ringkas idea ciri baharu atau peraturan sekolah.
- 📄 Senarai nombor telefon guru kelas atau pemandu van.

*AI akan membaca dan mengekstrak data dari folder ini secara automatik ke dalam aplikasi apabila diarahkan.*

---

## 🚀 Panduan Memulakan Projek (Quick Start)

### Keperluan:
- **Android Studio** (Koala / Ladybug / Meerkat atau terkini).
- **JDK 17** atau **JDK 21** (OpenJDK).
- Peranti fizikal Android atau Emulator (Android 8.0 / API 26 ke atas).

### Langkah-langkah:
1. Klon repositori ini:
   ```bash
   git clone https://github.com/manaphassan/Kinora.git
   ```
2. Buka folder projek dalam **Android Studio**.
3. Biarkan Android Studio selesai menyelaraskan Gradle (*Sync Project with Gradle Files*).
4. Tekan **Run (`Shift + F10`)** untuk melancarkan aplikasi pada telefon atau emulator!

> **Satu aplikasi, beberapa profil:** Binaan lalai `local` menggunakan data pada peranti sahaja. Tetapkan PIN ibu bapa pertama pada peranti, tambah anak melalui **Profil → Tambah anak**, kemudian pilih **☰ → Urus PIN keluarga** untuk menetapkan PIN setiap anak dan ibu bapa kedua. Gunakan ikon kunci sebelum menyerahkan telefon. Tiada pemulihan melalui e-mel atau penyegerakan awan. Binaan demo memerlukan `-PslotifyProfile=demo`. Lihat [MASTER_DOCUMENTATION.md §11](MASTER_DOCUMENTATION.md#-11-family-profile-private-data-isolation).

---

## 📚 Pautan Dokumentasi Tambahan
- 📘 [Dokumentasi Teknikal Induk (MASTER_DOCUMENTATION.md)](MASTER_DOCUMENTATION.md)
- [Cerita Kinora](BRAND_STORY.md)
- [Pelan reka bentuk Hari Ini](REDESIGN_PLAN.md)
- [Nota keluaran](RELEASE_NOTES.md)
- 🎨 [Sistem Reka Bentuk Penjenamaan (BRAND_DESIGN_SYSTEM.md)](BRAND_DESIGN_SYSTEM.md)
- 🗺️ [Pelan Hala Tuju Produk (ROADMAP.md)](ROADMAP.md)
- 🏆 [Kriteria Keluaran & Milestone (MILESTONES.md)](MILESTONES.md)

---

## 👨‍👩‍👧 Didedikasikan Untuk
Dibangunkan dengan ❤️ khas untuk seluruh keluarga dan anak-anak sekolah rendah di Malaysia.