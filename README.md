# SIMBG5: Anggaran dan Tagihan

Backend REST API untuk modul Anggaran dan Tagihan pada Sistem Informasi Makan Bergizi Gratis. Alurnya: sekolah (milik SIMBG2) punya Anggaran, Anggaran dibagi menjadi Budget Component, pengeluaran dicatat sebagai Claim berisi Claim Item, Claim yang disetujui diterbitkan Payment Invoice, dan pembayaran Invoice dicatat sebagai Invoice Payment. SIMBG5 juga menyimpan Denda Insiden untuk laporan insiden dari SIMBG2.

## Teknologi

Java 25, Spring Boot 4, Spring Security (OAuth2 Resource Server), Spring Data JPA, PostgreSQL, Lombok, Jakarta Validation, dan springdoc-openapi.

## Arsitektur

```mermaid
flowchart LR
    Client[Web / Bruno] --> Security[Spring Security]
    Security --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> DB[(PostgreSQL)]
    Controller -. exception .-> Handler[GlobalExceptionHandler]
    Seeder --> Repository
```

- Spring Security memvalidasi JWT dari Profile dan memeriksa role sebelum request sampai ke Controller.
- Controller menerima request, memvalidasi body dengan `@Valid`, lalu mengubah entitas menjadi DTO lewat `toResponse()`.
- Service berisi seluruh aturan bisnis. Service hanya memakai repository miliknya sendiri, dan memanggil service lain untuk entitas lain.
- Repository memakai Spring Data JPA.
- `GlobalExceptionHandler` menangani error dari controller. Filter Spring Security memakai format respons yang sama untuk error autentikasi dan otorisasi.

### Entitas

```mermaid
erDiagram
    ANGGARAN ||--o{ BUDGET_COMPONENT : dibagi
    ANGGARAN ||--o{ CLAIM : membiayai
    CLAIM ||--o{ CLAIM_ITEM : berisi
    BUDGET_COMPONENT ||--o{ CLAIM_ITEM : dipakai
    CLAIM ||--o| PAYMENT_INVOICE : ditagihkan
    PAYMENT_INVOICE ||--o{ INVOICE_PAYMENT : dibayar
    DENDA_INSIDEN {
        string laporanInsidenId "laporan insiden SIMBG2"
    }
```

Referensi ke data service lain disimpan sebagai ID biasa tanpa foreign key: `Anggaran.sekolahId` dan `DendaInsiden.sekolahId` (SIMBG2), `DendaInsiden.laporanInsidenId` (SIMBG2), `BudgetComponent.bahanBakuId` (SIMBG1 atau SIMBG4), `ClaimItem.pesananId` (SIMBG4), dan `Claim.dapurId` (dari token, dapur milik SIMBG3). Semua nominal uang bertipe `Long`.

### Status Claim

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> DIAJUKAN
    DRAFT --> DIBATALKAN
    DIAJUKAN --> DISETUJUI
    DIAJUKAN --> DITOLAK
    DIAJUKAN --> DIBATALKAN
    DITOLAK --> DIAJUKAN: selama belum ditolak 3 kali
    DISETUJUI --> [*]
    DIBATALKAN --> [*]
```

Status Invoice dihitung dari total pembayarannya: BELUM_DIBAYAR, DIBAYAR_SEBAGIAN, atau LUNAS.

## Struktur Proyek

```
src/main/java/.../simbg_2106638173_be
├── config         CORS, OpenAPI, dan keamanan (JWT dan role)
├── controllers    endpoint REST
├── services       interface dan implementasi aturan bisnis
├── repositories   akses database
├── models         entitas JPA
├── dto            request dan response per entitas
├── exceptions     ApiException per entitas dan GlobalExceptionHandler
└── utils          Seeder dan IdGenerator
```

## Cara Menjalankan

Prasyarat: Java 25 dan Docker.

```bash
docker compose up -d
cp .env.example .env
```

Isi `JWT_SECRET` di `.env` dengan secret UTF-8 minimal 32 byte yang dipakai Profile.

```bash
./gradlew bootRun
```

Untuk mencoba endpoint tanpa login ke Profile, buat token uji. Script membaca `JWT_SECRET` dari environment atau `.env`, dan token berlaku 1 jam. Jika sudah kedaluwarsa, jalankan ulang script.

```bash
python3 generate_jwt.py kepala        # sub acak, pilihan role: admin, koor, kepala
python3 generate_jwt.py kepala demo   # sub sama dengan akun di data seed
```

Mode biasa membuat `sub` acak, jadi pengguna tersebut tidak punya data sendiri di data seed. Mode `demo` memakai akun data seed yang juga dibuat oleh seed Profile: `USR0001` (admin), `USR0003` (dummy_koordinator_bgn), dan `USR0004` (dummy_kepala_sppg). Jadi claim, persetujuan, dan invoice milik akun tersebut langsung tampil, misalnya di `/home` untuk Kepala SPPG. Token `kepala` di kedua mode membawa `dapurId` `DPR0001`, seperti token Kepala SPPG dari Profile.

API berjalan di `http://localhost:8085`. PostgreSQL berjalan di port `15432`.

Saat aplikasi start, Seeder mengisi data contoh yang konsisten dengan aturan bisnis:

- Saat tabel anggaran kosong: 7 anggaran (AKTIF dan NONAKTIF, satu di atas batas Integer), 19 komponen, 17 claim dengan semua status (termasuk claim yang ditolak final dan yang diajukan ulang), 39 item, 6 invoice dengan semua status, dan 6 pembayaran.
- Saat tabel denda insiden kosong: 4 denda dengan semua status.

Start berikutnya tidak menambah data. Pelaku pada data seed memakai ID akun seed Profile, ditambah tiga akun (`USR9001` sampai `USR9003`) yang belum ada di Profile.

## Deployment

Setiap push ke `main` menjalankan pipeline GitLab CI/CD di `.gitlab-ci.yml`. Job `build` membuat image dengan Buildah lalu mengirimnya ke Docker Hub. Job `deploy` masuk ke VM lewat SSH, membuat network dan container PostgreSQL bila belum ada, lalu mengganti container aplikasi dengan image yang baru. Semua alamat, nama container, dan kredensial diambil dari variabel CI/CD GitLab.

## Dokumentasi API

Dokumentasi lengkap beserta contoh request dan response tersedia di Swagger UI: `http://localhost:8085/docs`.

Setiap endpoint (kecuali Swagger) wajib membawa JWT dari Profile di header `Authorization: Bearer <token>`. Role dibaca dari claim `role`. Di Bruno, isi `simbg5-url` dengan base URL SIMBG5 dan `simbg-token` dengan JWT.

| Method | Path                                   | Keterangan                                                              | Role                                   |
| ------ | -------------------------------------- | ----------------------------------------------------------------------- | -------------------------------------- |
| GET    | `/home`                                | Ringkasan beranda (invoice KEPALA_SPPG hanya dari claim yang ia ajukan) | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/sekolah`                             | Daftar ID sekolah yang punya anggaran (sampai integrasi SIMBG2)         | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/anggaran`                            | Daftar anggaran                                                         | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/anggaran/{id}`                       | Detail anggaran                                                         | ADMIN, KOORDINATOR_BGN                 |
| POST   | `/anggaran`                            | Tambah anggaran                                                         | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/anggaran/{anggaranId}/komponen`      | Daftar komponen anggaran                                                | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/anggaran/{anggaranId}/komponen/{id}` | Detail komponen                                                         | ADMIN, KOORDINATOR_BGN                 |
| POST   | `/anggaran/{anggaranId}/komponen`      | Tambah komponen                                                         | ADMIN, KOORDINATOR_BGN                 |
| PUT    | `/anggaran/{anggaranId}/komponen/{id}` | Ubah komponen                                                           | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/claim`                               | Daftar claim                                                            | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/claim/{id}`                          | Detail claim                                                            | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/claim`                               | Tambah claim                                                            | ADMIN, KEPALA_SPPG                     |
| PUT    | `/claim/{id}`                          | Ubah claim                                                              | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| PATCH  | `/claim/{id}/status`                   | Ubah status claim                                                       | Tergantung status tujuan (lihat bawah) |
| GET    | `/claim/{claimId}/item`                | Daftar item claim                                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/claim/{claimId}/item/{id}`           | Detail item claim                                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/claim/{claimId}/item`                | Tambah item claim                                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| PUT    | `/claim/{claimId}/item/{id}`           | Ubah item claim                                                         | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/invoice`                             | Daftar invoice                                                          | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/invoice/{invoiceNumber}`             | Detail invoice beserta pembayaran                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/invoice`                             | Terbitkan invoice                                                       | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/invoice/statistik`                   | Statistik claim dan invoice                                             | ADMIN, KOORDINATOR_BGN                 |

Ubah status claim: DIAJUKAN oleh ADMIN atau KEPALA_SPPG; DISETUJUI dan DITOLAK oleh ADMIN atau KOORDINATOR_BGN; DIBATALKAN oleh ketiga role. Pengaju, penyetuju, dan penolak diisi dari `sub` di JWT. `dapurId` claim baru diisi dari klaim `dapurId` di JWT.

Semua respons, termasuk error, memakai bentuk yang sama:

```json
{
  "status": 404,
  "message": "Anggaran tidak ditemukan: ANG0099",
  "timestamp": "2026-10-23T10:00:00.000+07:00",
  "data": null
}
```

Kasus error yang ditangani:

| Kasus                                         | Status | Message                                                  |
| --------------------------------------------- | ------ | -------------------------------------------------------- |
| Tanpa token, atau skema selain Bearer         | 401    | Unauthorized. silakan login terlebih dahulu              |
| Token rusak, tanda tangan salah, claim kurang | 401    | Token tidak valid. silakan login kembali                 |
| Token kedaluwarsa                             | 401    | Token kedaluwarsa. silakan login kembali                 |
| Role tidak diizinkan                          | 403    | Akses ditolak untuk peran Anda                           |
| Body tidak lolos validasi                     | 400    | Menyebut setiap field yang tidak valid                   |
| JSON rusak, body kosong, format field salah   | 400    | Menjelaskan bagian request yang salah                    |
| Data tidak ditemukan                          | 404    | Contoh: Anggaran tidak ditemukan: ANG0099                |
| Endpoint tidak ada                            | 404    | Endpoint tidak ditemukan: /...                           |
| Method tidak didukung                         | 405    | Metode ... tidak didukung (header `Allow` berisi method yang boleh) |
| Accept bukan JSON                             | 406    | Accept tidak didukung, gunakan application/json          |
| Content-Type bukan JSON                       | 415    | Content-Type tidak didukung, gunakan application/json    |
| Data bentrok di database                      | 409    | Data bentrok dengan data lain. silakan coba lagi         |
| Error tak terduga                             | 500    | Terjadi kesalahan pada server                            |

Respons 401 menyertakan header `WWW-Authenticate` sesuai RFC 6750: `Bearer` saat token tidak ada, dan `Bearer error="invalid_token"` saat token tidak valid atau kedaluwarsa.

## Design Rationale

Beberapa bagian spesifikasi saling bertentangan atau kurang lengkap atau kurang jelas. Berikut keputusan yang saya ambil.

### Tugas Individu

- Contoh seeder di spesifikasi memakai `schoolType`, padahal tabel atribut dan contoh JSON memakai `educationLevel`. Saya pakai `educationLevel`.
- Di contoh seeder, jenjang untuk nama sekolah dan jenjang untuk `schoolType` diacak terpisah, jadi bisa muncul "SD Bandung" dengan jenjang SMA. Saya pakai satu jenjang untuk keduanya.
- Spesifikasi sempat menyebut `ddl-auto: create-drop`, tapi `application.yaml` yang diwajibkan memakai `update`. Saya ikut `application.yaml`, jadi data sekolah tetap ada setelah restart dan hanya di-seed saat tabelnya masih kosong.
- Beberapa tipe data di tabel atribut tidak cocok dengan contoh JSON-nya, misalnya `rateBasis` dan `status` pada Claim tertulis Integer. Saya ikut contoh JSON: status berupa String, tanggal berupa `LocalDate`, dan waktu berupa `LocalDateTime`.
- Atribut `Status` pada PaymentInvoice saya tulis `status`, sama seperti entitas lain.
- Claim saya beri kolom tambahan `rejectionCount`. Tanpa kolom ini, aturan "claim yang ditolak hanya boleh diajukan ulang maksimal 3 kali" tidak bisa diterapkan.
- Bagian alur kerja menyebut "Satu Budget Component dapat digunakan dalam satu Claim Item", tapi class diagram dan aturan validasi claim memperlakukannya sebagai satu ke banyak. Saya ikut class diagram, jadi satu Budget Component bisa dipakai banyak Claim Item.
- ClaimItem tidak punya `createdAt` dan `updatedAt` karena tabel atributnya memang tidak mencantumkan keduanya.
- Screenshot daftar anggaran memberi label "Terpakai" dan "Sisa Dana", yang bisa diartikan sebagai dana yang sudah diklaim. Fitur detail anggaran menjelaskan bahwa keduanya adalah total alokasi Budget Component dan sisa anggaran yang belum dialokasikan, jadi `totalAllocated` dan `remainingAmount` saya hitung dengan arti itu.
- Teks fitur tambah anggaran tidak menyebut sekolah sebagai isian, tapi formulirnya punya dropdown Sekolah yang wajib diisi dan ada contoh respons 404 "Sekolah tidak ditemukan". Jadi request tambah anggaran saya buat mewajibkan `sekolahId`.
- Spesifikasi hanya menyebut `usedAmount` sebagai total ClaimItem yang telah memakai komponen, tanpa membedakan status claim. Saya tidak menghitung ClaimItem dari claim berstatus DIBATALKAN karena claim yang dibatalkan sudah final dan tidak akan dibayar. Hal yang sama berlaku untuk claim yang ditolak untuk terakhir kalinya (sudah ditolak lebih dari 3 kali), karena claim itu tidak bisa diajukan ulang. ClaimItem dari claim berstatus DITOLAK lainnya tetap dihitung karena claim tersebut masih bisa diajukan ulang.
- Formulir tambah komponen hanya memberi tanda wajib pada Nama komponen dan Alokasi dana, tapi teks fitur hanya menyebut deskripsi sebagai isian opsional. `maxRate` juga dibutuhkan untuk memeriksa `unitPrice ≤ maxRate` pada ClaimItem. Jadi saya buat `maxRate` dan `rateBasis` wajib diisi.
- Teks fitur tambah claim hanya menyebut `claimDate` dan `description` sebagai isian, tapi formulirnya punya dropdown Anggaran yang wajib diisi. Jadi request tambah claim saya buat mewajibkan `anggaranId`.
- Spesifikasi tidak mengatur claim untuk anggaran berstatus NONAKTIF. Saya hanya mengizinkan claim baru dibuat pada anggaran AKTIF, karena anggaran yang nonaktif tidak seharusnya dipakai untuk pengeluaran baru. Komponen pada anggaran NONAKTIF tetap bisa ditambah dan diubah.
- Contoh respons fitur detail claim memakai pesan "Claim updated successfully", padahal fitur tersebut hanya mengambil data. Saya pakai "Claim retrieved successfully", sama seperti fitur detail lainnya.
- Teks fitur ubah claim hanya menyebut `claimDate` dan `description`, tapi formulir ubahnya menampilkan dropdown Anggaran. Saya ikut teksnya, jadi anggaran claim tidak bisa diubah.
- Teks fitur ubah claim hanya mengizinkan perubahan saat DRAFT, tapi screenshot claim yang ditolak masih menampilkan tombol "Ubah klaim", "+ Tambah item", dan "Edit" per item, serta tombol "Ajukan ulang". Jadi claim dan item-nya bisa diubah saat DRAFT atau DITOLAK.
- Daftar perpindahan status tidak mencantumkan DITOLAK ke DIAJUKAN, padahal teks yang sama mengizinkan claim yang ditolak diajukan kembali maksimal 3 kali. Saya tambahkan perpindahan itu. `rejectionCount` bertambah setiap kali claim ditolak, jadi penolakan keempat bersifat final. `rejectionCount` juga saya tampilkan di respons claim untuk keterangan "Pengajuan ulang n/3".
- Spesifikasi menyebut sistem mengisi `approvedBy`, tapi aplikasi ini tidak punya login. Jadi `approvedBy` saya minta di request saat status diubah ke DISETUJUI dan wajib diisi.
- Format nomor invoice INV-MBG-TAHUN-NNNN tidak menjelaskan tahun mana yang dipakai. Saya ambil tahun dari `invoiceDate`, dan nomor urut NNNN dimulai lagi dari 0001 setiap tahun.
- Contoh respons fitur penerbitan invoice tidak memuat `status`, padahal contoh respons daftar dan detail invoice memuatnya. Saya tetap menyertakan `status` agar semua respons invoice punya bentuk yang sama.
- Contoh respons statistik memakai field `status` untuk bulan penerbitan invoice, misalnya "2024-06-01". Saya ikuti contoh itu: `invoiceStatistics` dikelompokkan per bulan `invoiceDate` dan bulannya ditulis sebagai tanggal 1 di field `status`. `claimStatistics` hanya memuat status DIAJUKAN, DISETUJUI, DITOLAK, dan DIBATALKAN, sesuai contohnya.

### Tugas Kelompok

- Soal TK mewajibkan setiap service beserta basis datanya di-deploy lewat CI/CD GitLab, sedangkan P07 menyiapkan database secara manual di VM. Jadi job `deploy` saya buat membuat container database sendiri, tetapi hanya kalau container itu belum ada. Datanya disimpan di named volume dan port database tidak dibuka ke luar VM.
- Soal TK meminta endpoint untuk service lain memakai prefix `/api/internal/` dan endpoint lainnya memakai prefix `/api`. Saya tidak menambahkan keduanya dan tetap memakai path endpoint yang sudah ada dari tugas individu. Service ini berjalan di infrastrukturnya sendiri, dan saat dijalankan lokal pun memakai port sendiri, jadi prefix /api hanya konvensi tanpa manfaat fungsional. Spesifikasi tugas individu juga tidak memintanya. Saya sudah beri comment di .env.example simbg-fe. Dan untuk /internal, dari dokumen tugas, /internal dimaksud untuk endpoint yang dipanggil oleh microservice lain (bukan client) sementara endpoint endpoint saya tidak ada yang dipanggil oleh microservice lain.
- Soal TK menyebut frontend mengirim JWT lewat header `Authorization: Bearer`. Jadi token hanya dibaca dari header itu, tanpa cookie dan tanpa CSRF.
- Role dibaca dari claim `role` di JWT dan tidak disimpan di database SIMBG5, karena akun dan role dikelola Profile.
- Soal SIMBG5 hanya mewajibkan status 401 untuk token yang tidak ada, tidak valid, atau kedaluwarsa, tanpa menentukan teks pesannya. Saya bedakan pesannya supaya pengguna dan developer tahu apakah perlu login, token-nya rusak, atau sesinya habis. Pesan untuk token kosong tetap memakai teks yang dipakai service lain di kelompok.
- SIMBG5 tidak menerima `X-API-KEY` karena tidak punya endpoint internal (lihat poin `/internal` di atas). `API_KEY` bersama kelompok tetap dipakai, tetapi hanya untuk request SIMBG5 ke endpoint internal service lain (MBG2 dan MBG4).
- Soal TK memindahkan data sekolah ke SIMBG2. Tabel sekolah saya hapus dan Anggaran hanya menyimpan `sekolahId` tanpa foreign key. Sampai integrasi SIMBG2 dikerjakan, `sekolahId` diterima tanpa pengecekan, `GET /sekolah` hanya mengembalikan ID sekolah yang sudah dipakai anggaran, dan jumlah sekolah di beranda dihitung dari ID tersebut. Nama sekolah juga belum ada di respons anggaran.
- Backlog ANG5 menyebut claim baru langsung berstatus DIAJUKAN, padahal claim juga wajib punya minimal satu item sebelum diajukan, dan form FE membuat claim dulu baru item. ANG6 juga tidak punya tahap verifikasi. Jadi alurnya saya buat DRAFT → DIAJUKAN → DISETUJUI atau DITOLAK. DIVERIFIKASI saya hapus, dan DIBATALKAN tetap ada seperti di tugas individu.
- Backlog ANG5 hanya mengizinkan claim diubah saat DIAJUKAN. Karena claim baru sekarang berstatus DRAFT, saya tetap memakai aturan tugas individu: claim dan item-nya hanya bisa diubah saat DRAFT atau DITOLAK yang belum final. Claim yang sudah diajukan sedang diperiksa, jadi isinya tidak boleh berubah.
- Backlog ANG6 meminta Kepala SPPG membuat claim baru jika claim ditolak 3 kali. Jadi claim yang ditolak boleh diajukan ulang sampai penolakan ketiga, dan penolakan ketiga bersifat final. Ini menggantikan poin tugas individu yang membuat penolakan keempat final. Item dari claim yang ditolak final tetap tidak dihitung ke `usedAmount`.
- Soal TK meminta SIMBG5 memakai `sub` di JWT untuk mencatat pelaku. Jadi pengaju (`submittedBy`), penyetuju (`approvedBy`), penolak (`rejectedBy`), pencatat pembayaran (`recordedBy`), dan penetap denda (`ditetapkanOleh`) diisi dari `sub`, bukan dari request. `approvedBy` tidak lagi diterima dari request, menggantikan poin tugas individu tentang `approvedBy`. Saat claim diajukan ulang, penolak dan alasan penolakan sebelumnya dikosongkan, sama seperti alasan penolakan di tugas individu.
- Backlog ANG8 hanya menampilkan invoice dari claim yang diajukan sendiri untuk Kepala SPPG. Jadi beranda untuk KEPALA_SPPG menghitung invoice dari claim yang `submittedBy`-nya sama dengan `sub` di token.
- Soal TK menyebut denda insiden milik SIMBG2, tetapi backlog ANG10 meminta SIMBG5 menyimpan entitas DendaInsiden dan MBG2-42 menyatakan SIMBG2 tidak menyimpan denda. Saya ikut backlog, jadi DendaInsiden disimpan di SIMBG5.
- Backlog tidak menentukan pilihan jenis dan status denda. `jenisDenda` saya buat teks bebas yang wajib diisi. Status denda saya buat DITETAPKAN, LUNAS, dan DIBATALKAN, karena FE ANG22 meminta ubah status dan pembatalan. Satu laporan insiden hanya boleh punya satu denda, apa pun statusnya, supaya tidak ada denda ganda.
- Total anggaran bisa melebihi batas Integer, dan SIMBG4 juga mengirim nilai pesanan sebagai Long. Jadi semua nominal uang saya ubah menjadi `Long`, dari entitas sampai DTO. Perkalian `quantity × unitPrice` yang melebihi batas Long ditolak sebagai melebihi alokasi.
- Backlog ANG7 menghitung status invoice dari total pembayaran dengan tiga nilai: BELUM_DIBAYAR, DIBAYAR_SEBAGIAN, dan LUNAS. Jadi status invoice tidak lagi disimpan, melainkan dihitung dari pembayarannya. DIBATALKAN saya hapus karena tidak ada di ANG7 dan tidak ada aturan yang menghasilkannya, walaupun FE ANG15 masih menampilkan badge-nya.
- Backlog ANG7 meminta pembayaran yang sama tidak bisa dicatat berulang berdasarkan referensi transaksi. Jadi `referenceNumber` pembayaran saya buat unik. Metode pembayaran tidak disimpan karena FE ANG18 hanya memintanya jika backend mendukung.
- Backlog ANG4 meminta validasi alokasi aman terhadap transaksi bersamaan. Jadi tambah dan ubah komponen, serta tambah dan ubah item claim, mengunci baris anggaran terkait (`PESSIMISTIC_WRITE`) sebelum menghitung alokasi dan pemakaian.
- Referensi ke data service lain saya tambahkan sekarang tanpa validasi ke service pemiliknya: `bahanBakuId` pada komponen, `pesananId` pada item claim (untuk klaim pengadaan dari SIMBG4), dan `dapurId` pada claim yang diisi dari token. `bahanBakuId` dan `pesananId` opsional karena tidak semua komponen berasal dari bahan baku (FE ANG6 menyebut "bahan baku terkait jika ada") dan tidak semua item berasal dari pesanan. Claim yang dibuat ADMIN tidak punya `dapurId` karena token ADMIN tidak membawanya. Sumber bahan baku (SIMBG1 atau SIMBG4) belum disepakati.
- Integrasi ke SIMBG1, SIMBG2, dan SIMBG4 dikerjakan terpisah. Daftar pekerjaannya ada di bagian [Integration Note](#integration-note).
- Fitur Bukti Pengeluaran (hanya ada di soal, tanpa PBI) serta endpoint pembayaran invoice dan denda insiden belum dikerjakan. Entitas pembayaran dan denda sudah ada dan diisi Seeder.
- Perubahan model ini tidak disertai migrasi data karena database di VM dan lokal dikosongkan. `ddl-auto: update` tidak menghapus tabel dan kolom lama, jadi database lama harus dikosongkan dulu sebelum aplikasi dijalankan.
- Seeder tidak lagi membuat sekolah, jadi DataFaker tidak dipakai lagi. Data anggaran sampai pembayaran saling bergantung, jadi diisi bersama saat tabel anggaran kosong. Denda tidak bergantung pada data lain, jadi diisi saat tabel denda kosong.

## Integration Note

Pekerjaan integrasi yang ditunda. Setiap entri punya komentar `// Integrasi` di lokasi yang disebut.

- `models/Anggaran.java`, field `sekolahId` (SIMBG2): `AnggaranServiceImpl.create` memeriksa sekolah lewat `GET /api/internal/sekolah/{sekolahId}`. 404 jika tidak ditemukan, 503 jika SIMBG2 tidak tersedia, dan anggaran tidak disimpan.
- `dto/responses/anggaran/AnggaranResponse.java`, field `sekolahId` (SIMBG2): tambahkan `namaSekolah` dari `GET /api/internal/sekolah/{sekolahId}`, atau dari `GET /api/internal/sekolah` untuk daftar anggaran. 503 jika SIMBG2 tidak tersedia.
- `controllers/SekolahController.java`, `findAll` (SIMBG2): ambil daftar sekolah dari `GET /api/internal/sekolah`, tambahkan nama, jenjang, dan alamat ke `SekolahResponse`, dan tambahkan detail sekolah lewat `GET /api/internal/sekolah/{sekolahId}` (ANG1). 503 jika SIMBG2 tidak tersedia.
- `services/HomeServiceImpl.java`, `getSummary` (SIMBG2): hitung jumlah sekolah dari `GET /api/internal/sekolah`. 503 jika SIMBG2 tidak tersedia.
- `models/BudgetComponent.java`, field `bahanBakuId` (SIMBG1 atau SIMBG4, belum disepakati): `BudgetComponentServiceImpl.create` dan `update` memeriksa bahan baku lewat endpoint internal bahan baku milik service yang disepakati, misalnya `GET /api/internal/bahan-baku` di SIMBG1. Tolak bahan baku yang tidak ada atau nonaktif, dan isi `componentName` dari nama bahan baku (ANG3, ANG4).
- `models/ClaimItem.java`, field `pesananId` (SIMBG4): `ClaimItemServiceImpl.create` dan `update` memeriksa pesanan lewat `GET /api/internal/pesanan/{id}`. Pesanan harus SELESAI atau DITUTUP, `dapurId`-nya sama dengan `Claim.dapurId`, `amount` tidak melebihi total nilai diterima, dan satu pesanan tidak boleh diklaim dua kali. 404 jika tidak ditemukan, 503 jika SIMBG4 tidak tersedia.
- `models/Claim.java`, field `dapurId` (SIMBG4, SIMBG3): `dapurId` menjadi filter `GET /api/internal/pesanan?dapurId={dapurId}` saat memilih pesanan untuk klaim pengadaan. Tentukan sumber `dapurId` untuk claim yang dibuat ADMIN, misalnya pilihan dapur dari `GET /api/dapur` di SIMBG3.
- `models/DendaInsiden.java`, field `laporanInsidenId` (SIMBG2): saat endpoint penetapan denda dibuat, periksa laporan lewat `GET /api/internal/insiden/{id}`. Tolak laporan yang tidak ditemukan (404), kembalikan 503 jika SIMBG2 tidak tersedia, dan isi `sekolahId` dari laporan tersebut.
- `utils/Seeder.java`, konstanta ID referensi: ganti dengan ID dari seed service pemiliknya. Sekolah dari SIMBG2 (`GET /api/internal/sekolah`), dapur dari SIMBG3 (`GET /api/dapur`, sama dengan `dapurId` akun Kepala SPPG di Profile), bahan baku dari SIMBG1 atau SIMBG4, pesanan SELESAI atau DITUTUP dari SIMBG4 dengan `dapurId` dan nilai diterima yang cocok, dan laporan insiden dari SIMBG2 dengan `sekolahId` yang cocok. Akun `USR0001`, `USR0003`, dan `USR0004` sudah sama dengan seed Profile. `USR9001` sampai `USR9003` (koordinator kedua dan Kepala SPPG untuk `DPR0002` dan `DPR0003`) belum ada di Profile, jadi akunnya perlu ditambahkan di seed Profile lalu ID-nya dipakai di sini.
