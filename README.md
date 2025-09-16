# Tugas Besar 1 IF3210 Pengembangan Aplikasi Piranti Bergerak - Aplikasi Purrytify

## Deskripsi
Purrytify adalah aplikasi streaming musik berbasis Android yang menawarkan pengalaman mendengarkan musik secara modern dan interaktif. Aplikasi ini memungkinkan pengguna memutar lagu trending secara global atau berdasarkan negara, mengunduh lagu untuk didengarkan offline, serta mengakses fitur analitik seperti statistik waktu dengar, artis dan lagu favorit, hingga streak bulanan yang dapat diekspor ke file. Kontrol pemutaran lagu tersedia langsung melalui notifikasi, dan pengguna dapat memilih output audio ke perangkat eksternal seperti speaker Bluetooth. Lagu favorit juga dapat dibagikan ke pengguna lain melalui link (deep link) atau QR code. Selain itu, aplikasi mendukung pengeditan profil, desain responsif di berbagai ukuran layar, serta penanganan error dan keamanan sesuai standar OWASP. Seluruh fitur ini didukung dengan antarmuka yang user-friendly agar setiap pengguna mendapatkan pengalaman mendengarkan musik yang nyaman, aman, dan menyenangkan.

## Library yang Digunakan
1. AndroidX Core KTX
2. JUnit & AndroidX JUnit
3. AndroidX Espresso Core
4. Lifecycle Runtime KTX
5. Activity Compose
6. Compose BOM & Compose UI
7. Material3
8. RecyclerView & ConstraintLayout
9. Room (runtime, ktx, compiler)
10. Retrofit & Retrofit GSON
11. Kotlinx Coroutines (Core & Android)
12. Hilt & Hilt Navigation Compose
13. Navigation Compose
14. DataStore Preferences
15. Security Crypto
16. Coil Compose
17. Exoplayer
18. Palette KTX
19. Compose Reorderable
20. Zxing
21. Media Router
22. CameraX
23. Accompanist Permissions
24. Accompanist
25. Play Services Location
26. Media3
27. Glide

## Screenshot Aplikasi
### Halaman Login
![login page](./img/Login.png)

### Halaman Home
![home page1](./img/Home1.png)
![home page2](./img/Home2.png)

### Halaman Online Song
![global](./img/global.png)
![lokal](./img/lokal.png)

### Halaman Pemutaran Lagu
![pemutaran lagu online](./img/Pemutaran%20Lagu%20Online.png)
![pemutaran lagu lokal](./img/Pemutaran%20Lagu%20Lokal.png)
![audio](./img/audio.png)

### Halaman Library
![library all](./img/Library%20All.png)
![library liked](./img/Library%20Liked.png)
![library downloaded](./img/Library%20Downloaded.png)

### Halaman Penambahan Lagu
![penambahan lagu](./img/Penambahan%20Lagu.png)
![edit lagu](./img/Edit%20song.png)

### Halaman Profile
![profile page](./img/Profile.png)
![edit profile](./img/Edit%20Profile.png)
![time listened](./img/time%20listened.png)
![top song](./img/top%20song.jpg)
![top artist](./img/top%20artist.jpg)

### Halaman Network
![network sensing](./img/Network.png)

## Penjelasan OWASP
### M4: Insufficient Input/Output Validation

1. Pada Halaman Login 
  - Kami melakukan validasi input email dengan menggunakan regex untuk memeriksa apakah format email sesuai dengan pola yang umum.
  - Kami melakukan sanitasi input untuk menghapus karakter non-printable dan membatasi panjang input hingga 100 karakter.
  - Kami melakukan validasi pada button login untuk memastikan semua kolom form terisi.
![m4 login](./img/M4%20Login.png)

2. Pada Song Sheet:
  - Kami melakukan validasi input image dengan memeriksa header file
  - Kami melakukan validasi input audio dengan memeriksa header file
  - Kami melakukan sanitasi input untuk menghapus karakter non-printable dan membatasi panjang input hingga 100 karakter.
  - Kami melakukan validasi dan sanitasi input untuk judul dan artis sehingga harus diisi kolomnya
![m4 songsheet1](./img/M4%20Songsheet%201.png)
![m4 songsheet2](./img/M4%20Songsheet%202.png)
![m4 songsheet3](./img/M4%20Songsheet%203.png)
![m4 songsheet4](./img/M4%20Songsheet%204.png)

### M8: Security Misconfiguration
1. build.gradle.kts
  - Kami melakukan pengubahan isMinifyEnabled = true untuk penghapusan kode yang tidak digunakan, pengurangan nama variabel dan fungsi untuk mengurangi ukuran APK atau AAB, yang dapat meningkatkan kinerja dan ukuran file aplikasi.
![m8 gradle](./img/M8%20Gradle.png)

### M9: Insecure Data Storage
1. SecureStorage.kt
  - Kami menggunakan EncryptedSharedPreferences untuk menyimpan data sensitif (seperti access token dan refresh token). Ini memastikan bahwa data sensitif disimpan dengan cara yang aman dan terenkripsi
![m9 secure](./img/M9%20Storage.png)

## Pembagian Kerja Anggota Kelompok (Kelompok LIL)
- **Filbert (13522021)**
  - **Kontribusi**: Login, Logout, Home, Pemutaran Lagu, Penambahan Lagu, Background Service, Sound Capsule, Notification Control, Rekomendasi Lagu, Bonus Share Sound Capsule
- **Benardo (13522055)**
  - **Kontribusi**: Network Sensing, Bonus Queue, Bonus Shuffle, Bonus Repeat, Bonus OWASP, Audio Routing and Output Device, Share Song Via URL, Share Song Via QR, Bonus Add Server Songs to Recently Played/Liked dan Sound Capsule, Bonus Caching
- **William Glory Henderson (13522113)**
  - **Kontribusi**: Header dan Navbar, Library, Profile, Liked Songs, Bonus Pencarian, Online Songs, Download Online Songs, Responsive, Edit Profile

## Jumlah jam persiapan dan pengerjaan
- **Filbert (13522021)**
  - **jam persiapan**: 20 jam
  - **jam pengerjaan**: 60 jam
- **Benardo (13522055)**
  - **jam persiapan**: 20 jam
  - **jam pengerjaan**: 60 jam
- **William Glory Henderson (13522113)**
  - **jam persiapan**: 20 jam
  - **jam pengerjaan**: 60 jam
