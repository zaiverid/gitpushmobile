# GitPush Mobile

![Version](https://img.shields.io/badge/Version-1.0%20Beta-0969DA?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-1A7F37?style=flat-square)
![Language](https://img.shields.io/badge/Language-Java%2011-B07219?style=flat-square)
![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-3FB950?style=flat-square)

> **Commit & push from your phone.** / **Commit & push langsung dari HP.**

---

## 🇬🇧 English Documentation

### Overview

**GitPush Mobile** is a native Android GitHub client written in **Java** that lets developers browse device storage, pick multiple files, and commit and push changes directly to GitHub repositories from their phone—no desktop workstation or complex terminal setup required.

Every core workflow is 100% functional against the **GitHub REST API v3**. The built-in File Manager supports internal/external storage browsing, Android Storage Access Framework (SAF) system picking, file type filtering, and text/image previews before queuing files for upload. Files larger than 1 MB are streamed in 32 KB chunks via the Git Data API (blobs, trees, commits, and refs), and existing remote files trigger an interactive conflict resolver (Overwrite, Rename, or Skip).

GitPush Mobile also aggregates code byte usage across your repositories to compute an accurate **Language Statistics** ranking, complete with official GitHub Linguist colors (`language-colors.json`), custom VectorDrawable icons for 17+ programming languages, and horizontal bar charts powered by MPAndroidChart.

### Key Features

- **Authentication**
  - One-tap GitHub OAuth 2.0 login via embedded WebView (`repo`, `read:user`, `user:email`)
  - Instant Personal Access Token (PAT) sign-in option
  - AES-256 GCM token encryption using `EncryptedSharedPreferences`
  - Auto-login on launch and automatic HTTP 401 session-expiration handling
- **File Manager**
  - Browse internal and external/SD storage plus Android System Picker (SAF)
  - Sort by Name, Date Modified, File Size, or File Type
  - Filter by category (`All`, `Code`, `Text`, `Images`, `Other`) and live search
  - Toggle between List and Grid views, preview text/code (`JetBrains Mono`) or images, inspect file metadata, and multi-select files straight to Push
- **Commit & Push Engine**
  - Real GitHub REST API v3 uploads (`PUT /contents` for `<= 1 MB`, chunked Git Data API blobs/trees/commits/refs for `> 1 MB` up to `25 MB`)
  - Automatic text (UTF-8) and binary (Base64) handling
  - Interactive conflict resolution: **Overwrite**, **Rename**, or **Skip** (with "Apply to remaining")
  - Per-file upload progress, Snackbar commit link, retry support, and optional completion notifications
- **Repository Browser, Commits & Language Statistics**
  - Browse public & private repositories, switch branches, explore remote file trees, and preview `README.md` with Markwon
  - Paginated commit history with branch/author filters and unified diff viewer
  - Ranked programming language statistics with VectorDrawable icons, GitHub Linguist colors, and MPAndroidChart bar visualization
  - Full **English** and **Bahasa Indonesia** localization + Light/Dark/System themes

### Screenshots

| Login & Home Dashboard | File Manager (Multi-Select) | Push & Conflict Resolver | Language Statistics |
| :---: | :---: | :---: | :---: |
| `[Screenshot Placeholder: Home]` | `[Screenshot Placeholder: Files]` | `[Screenshot Placeholder: Push]` | `[Screenshot Placeholder: Stats]` |

### Installation

#### 1. Build from Source
```bash
git clone https://github.com/gitpush-mobile/gitpush-mobile.git
cd gitpush-mobile
gradle assembleDebug
```

#### 2. Setup GitHub OAuth App
1. Open [GitHub Developer Settings → OAuth Apps](https://github.com/settings/developers) and click **New OAuth App**.
2. Set **Authorization callback URL** to:
   ```text
   gitpushmobile://oauth
   ```
3. Copy your **Client ID** and **Client Secret**.
4. Configure them in the **AI Studio Secrets panel** (or your local `.env` file, which is gitignored):
   ```properties
   GITHUB_CLIENT_ID=your_client_id_here
   GITHUB_CLIENT_SECRET=your_client_secret_here
   ```
   *(Alternatively, you can enter your OAuth Client ID/Secret inside the app's login screen or sign in immediately with a GitHub Personal Access Token.)*

### How to Use

1. **Sign in to GitHub**: Tap **Sign in with GitHub** (OAuth 2.0) or **Sign in with Personal Access Token**.
2. **Browse Files**: Open the **Files** tab, navigate folders or tap **System Picker**, and check the files you want to upload.
3. **Select Files → Push**: Tap **Push (N)**, choose the target repository, branch, directory path, and commit message, then tap **Commit & Push**.
4. **View Language Stats**: Open the **Stats** tab (or any repository's detail page) to inspect ranked languages, icons, percentages, and charts.

### Tech Stack

- **Language**: Java 11
- **UI**: Android XML Layouts, Material Design 2 (`com.google.android.material`), ViewBinding
- **Networking**: Retrofit 2, OkHttp 4, Gson
- **Local Cache**: Room Database (`androidx.room`)
- **Security**: AndroidX Security Crypto (`EncryptedSharedPreferences`)
- **Media & Rendering**: Glide, Markwon (Markdown), MPAndroidChart, Facebook Shimmer
- **Localization**: AndroidX AppCompat (`AppCompatDelegate.setApplicationLocales`)

### Project Structure

```text
app/src/main/
├── assets/
│   └── language-colors.json
├── java/com/gitpushmobile/
│   ├── GitPushApplication.java
│   ├── auth/        (TokenManager, OAuthHelper)
│   ├── data/        (AppDatabase, UserDao, RepoDao, CommitDao, StatsDao)
│   ├── file/        (FileManager, FileTypeDetector, FileSizeFormatter, PermissionHelper)
│   ├── model/       (User, Repository, Branch, FileContent, Commit, LanguageStat, FileItem, PushRequest)
│   ├── network/     (GitHubApiService, GitHubOAuthService, AuthInterceptor, RetrofitClient, GitHubRepository)
│   ├── push/        (PushManager, PushQueue, PushValidator, ConflictResolver)
│   ├── stats/       (StatsCalculator, LanguageMapper, RankingBuilder)
│   ├── ui/          (splash, auth, main, home, repo, file, push, commit, stats, profile, settings, adapters)
│   └── utils/       (LocaleHelper, ThemeHelper, DateFormatter, LanguageColorMapper, LanguageIconMapper, NetworkUtils)
└── res/
    ├── drawable/    (ic_lang_*.xml, Octicons, cards, badges)
    ├── font/        (roboto.ttf, jetbrains_mono.ttf)
    ├── layout/      (Activities, Fragments, RecyclerView items)
    ├── values/      (strings.xml EN, colors.xml, themes.xml)
    ├── values-in/   (strings.xml ID)
    └── values-night/(colors.xml, themes.xml dark mode)
```

### Requirements

- Android 7.0 (API 24) or higher
- 2 GB+ RAM recommended
- 100 MB free storage
- Active internet connection
- GitHub account

### Known Limitations

- **GitHub API Rate Limit**: Authenticated requests are limited to 5,000 requests per hour by GitHub.
- **25 MB File Size Cap**: Files larger than 25 MB are rejected by GitHub's REST Content/Blob workflow.
- **Token Expiration**: Expired or revoked OAuth tokens/PATs require signing in again.
- **Internet Required**: Pushing commits, browsing remote trees, and refreshing statistics require connectivity (cached repos/commits remain readable offline).

### Roadmap

- Multi-file atomic single-commit batching via Git Trees API
- Interactive merge conflict diff editor
- Pull Request review & creation
- GitHub Actions workflow status monitor

### Contributing & License

Contributions, bug reports, and pull requests are welcome! Licensed under the **MIT License**.

### Disclaimer

*GitPush Mobile is an independent open-source client and is not affiliated with, sponsored by, or endorsed by GitHub, Inc.*

**Repository**: [https://github.com/gitpush-mobile/gitpush-mobile](https://github.com/gitpush-mobile/gitpush-mobile)

---

## 🇮🇩 Dokumentasi Bahasa Indonesia

### Ringkasan

**GitPush Mobile** adalah aplikasi klien GitHub berbasis Android yang ditulis menggunakan **Java** agar pengembang dapat menjelajahi berkas di penyimpanan HP, memilih banyak berkas sekaligus, lalu melakukan **commit & push langsung ke repositori GitHub** tanpa memerlukan komputer.

Seluruh fitur utama berjalan 100% fungsional menggunakan **GitHub REST API v3**. Pengelola Berkas bawaan mendukung penyimpanan internal/eksternal, Pemilih Sistem Android (SAF), penyaringan tipe berkas, serta pratinjau teks/kode dan gambar sebelum dikirim. Berkas berukuran lebih dari 1 MB diunggah secara bertahap (chunked) dalam potongan 32 KB melalui Git Data API, sedangkan berkas yang sudah ada di repositori ditangani oleh dialog konflik interaktif (Timpa, Ubah Nama, atau Lewati).

GitPush Mobile juga menganalisis komposisi kode di seluruh repositori Anda untuk menyusun **Statistik Bahasa Pemrograman** lengkap dengan warna resmi GitHub Linguist (`language-colors.json`), ikon VectorDrawable untuk 17+ bahasa, dan grafik batang horizontal menggunakan MPAndroidChart.

### Fitur Utama

- **Autentikasi**
  - Masuk satu ketukan via GitHub OAuth 2.0 WebView (`repo`, `read:user`, `user:email`)
  - Opsi masuk instan menggunakan Personal Access Token (PAT)
  - Token disimpan aman dengan enkripsi AES-256 GCM (`EncryptedSharedPreferences`)
  - Auto-login saat aplikasi dibuka serta penanganan otomatis saat token kedaluwarsa (HTTP 401)
- **Pengelola Berkas (File Manager)**
  - Jelajahi penyimpanan internal, kartu SD/eksternal, maupun Pemilih Sistem Android (SAF)
  - Urutkan berdasarkan Nama, Tanggal Diubah, Ukuran, atau Jenis Berkas
  - Saring kategori (`Semua`, `Kode`, `Teks`, `Gambar`, `Lainnya`) serta pencarian cepat
  - Mode Daftar & Kisi, pratinjau teks (`JetBrains Mono`) atau gambar, detail info berkas, dan multi-select untuk langsung di-push
- **Mesin Commit & Push**
  - Unggahan nyata ke GitHub REST API v3 (Contents API untuk `<= 1 MB`, Git Data API bertahap untuk `> 1 MB` hingga `25 MB`)
  - Mendukung berkas teks (UTF-8) maupun biner (Base64)
  - Resolusi konflik: **Timpa**, **Ubah Nama**, atau **Lewati**
  - Progres unggah per berkas, Snackbar tautan commit, tombol Coba Lagi saat gagal, dan notifikasi selesai
- **Repositori, Riwayat Commit & Statistik Bahasa**
  - Daftar repositori publik & privat, pemilih branch, pohon berkas jarak jauh, dan pratinjau `README.md` via Markwon
  - Riwayat commit berhalaman dengan penyaring branch/penulis serta penampil diff terpadu
  - Peringkat bahasa pemrograman lengkap dengan ikon VectorDrawable, warna resmi GitHub, dan grafik MPAndroidChart
  - Dukungan penuh bahasa **English** & **Bahasa Indonesia** serta tema Terang / Gelap / Sistem

### Cara Memasang & Menyiapkan

1. **Build dari Kode Sumber**:
   ```bash
   git clone https://github.com/gitpush-mobile/gitpush-mobile.git
   cd gitpush-mobile
   gradle assembleDebug
   ```
2. **Pengaturan GitHub OAuth App**:
   - Buat OAuth App di [GitHub Developer Settings](https://github.com/settings/developers) dengan Callback URL `gitpushmobile://oauth`.
   - Masukkan `GITHUB_CLIENT_ID` dan `GITHUB_CLIENT_SECRET` di panel **Secrets AI Studio** (atau `.env` lokal), atau langsung masuk memakai Personal Access Token (PAT).

### Cara Pemakaian

1. **Masuk ke GitHub**: Ketuk **Masuk dengan GitHub** atau gunakan **Personal Access Token**.
2. **Jelajahi Berkas**: Buka tab **Berkas**, telusuri folder atau pakai **Pemilih Sistem**, lalu centang berkas yang ingin dikirim.
3. **Pilih Berkas → Push**: Ketuk **Push (N)**, tentukan repositori, branch, direktori tujuan, dan pesan commit, lalu ketuk **Commit & Push**.
4. **Lihat Statistik Bahasa**: Buka tab **Statistik** untuk melihat peringkat bahasa pemrograman, persentase, ikon, dan grafik distribusinya.

### Kebutuhan Sistem & Batasan

- **Kebutuhan**: Android 7.0+, RAM minimal 2 GB, ruang kosong 100 MB, koneksi internet, akun GitHub.
- **Batasan**: Batas rate limit GitHub API 5.000 permintaan/jam; ukuran berkas maksimal 25 MB; token kedaluwarsa perlu login ulang; akses internet dibutuhkan untuk sinkronisasi dan push.

### Penafian

*GitPush Mobile adalah aplikasi klien sumber terbuka independen dan tidak berafiliasi dengan atau didukung secara resmi oleh GitHub, Inc.*

**Repositori**: [https://github.com/gitpush-mobile/gitpush-mobile](https://github.com/gitpush-mobile/gitpush-mobile)
