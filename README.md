# SIMBG5: Anggaran dan Tagihan

Backend REST API untuk modul Anggaran dan Tagihan pada Sistem Informasi Makan Bergizi Gratis. Alurnya: sekolah (milik SIMBG2) punya Anggaran, Anggaran dibagi menjadi Budget Component, pengeluaran dicatat sebagai Claim berisi Claim Item, Claim yang disetujui diterbitkan Payment Invoice, dan pembayaran Invoice dicatat sebagai Invoice Payment. Setiap Claim Item dapat dilampiri Bukti Pengeluaran dan dapat merujuk pesanan pembelian SIMBG4 untuk klaim pengadaan. SIMBG5 juga mengelola Denda Insiden yang ditetapkan dari laporan insiden SIMBG2.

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
- Service berisi seluruh aturan bisnis. Service memakai repository untuk membaca dan menyimpan data serta memanggil service lain untuk memakai aturan bisnis yang sama.
- Repository memakai Spring Data JPA.
- `GlobalExceptionHandler` menangani error dari controller. Filter Spring Security memakai format respons yang sama untuk error autentikasi dan otorisasi.

### Entitas

```mermaid
erDiagram
    ANGGARAN ||--o{ BUDGET_COMPONENT : dibagi
    ANGGARAN ||--o{ CLAIM : membiayai
    CLAIM ||--|{ CLAIM_ITEM : berisi
    BUDGET_COMPONENT ||--o{ CLAIM_ITEM : dipakai
    CLAIM ||--o| PAYMENT_INVOICE : ditagihkan
    PAYMENT_INVOICE ||--o{ INVOICE_PAYMENT : dibayar
    CLAIM_ITEM ||--o{ BUKTI_PENGELUARAN : dilampiri
    BUKTI_PENGELUARAN ||--|| BUKTI_PENGELUARAN_ISI : menyimpan
    DENDA_INSIDEN {
        string laporanInsidenId "laporan insiden SIMBG2"
    }
```

Referensi ke data service lain disimpan sebagai ID biasa tanpa foreign key: `Anggaran.sekolahId` dan `DendaInsiden.sekolahId` (SIMBG2), `DendaInsiden.laporanInsidenId` (SIMBG2), `BudgetComponent.bahanBakuId` (SIMBG4, replika bahan baku SIMBG1), `ClaimItem.pesananId` (SIMBG4), dan `Claim.dapurId` (dapur milik SIMBG3, dari token Kepala SPPG atau dari request ADMIN). Isi file bukti pengeluaran disimpan di tabel `bukti_pengeluaran_isi`, terpisah dari datanya di `bukti_pengeluaran`. Nomor terakhir ID bukti pengeluaran disimpan di tabel `id_counter` (baris `BPE`). Semua nominal uang bertipe `Long`.

### Status Claim

```mermaid
stateDiagram-v2
    [*] --> DIAJUKAN: POST /claim
    DIAJUKAN --> DISETUJUI
    DIAJUKAN --> DITOLAK
    DIAJUKAN --> DIBATALKAN
    DITOLAK --> DIAJUKAN: selama belum ditolak 3 kali
    DITOLAK --> [*]: penolakan ketiga
    DISETUJUI --> [*]
    DIBATALKAN --> [*]
```

Status Invoice dihitung dari total pembayarannya: BELUM_DIBAYAR, DIBAYAR_SEBAGIAN, atau LUNAS.

### Status Denda Insiden

```mermaid
stateDiagram-v2
    [*] --> DITETAPKAN: POST /denda
    DITETAPKAN --> LUNAS
    DITETAPKAN --> DIBATALKAN: dengan alasan
    LUNAS --> [*]
    DIBATALKAN --> [*]
```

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

Prasyarat: Java 25 dan Docker. Nama basis datanya `simbg5_db`. Postgres hanya membuat basis data saat volume masih kosong, jadi volume dari konfigurasi lama harus dihapus dulu dengan `docker compose down -v`.

```bash
docker compose up -d
cp .env.example .env
```

Isi `JWT_SECRET` di `.env` dengan secret UTF-8 minimal 32 byte yang dipakai Profile. Data sekolah diambil dari SIMBG2, jadi isi `SIMBG2_BASE_URL` (alamat tanpa `/api/internal`, bawaannya `http://localhost:8082` jika variabelnya tidak ada) dan `API_KEY` (API key bersama kelompok). Laporan insiden dan daftar sekolah milik Operator Sekolah juga diambil dari SIMBG2. `SIMBG2_BASE_URL` yang ada tetapi kosong membuat `/sekolah`, `/insiden`, `/denda`, dan semua endpoint `/anggaran` tanpa `/komponen` menjawab 500. Bahan baku dan pesanan pembelian diambil dari SIMBG4, jadi isi `SIMBG4_BASE_URL` (alamat tanpa `/api`, bawaannya `http://localhost:8084` jika variabelnya tidak ada). SIMBG4 harus memakai `JWT_SECRET` yang sama karena SIMBG5 meneruskan JWT pengguna ke SIMBG4 untuk bahan baku. Pesanan dibaca dengan `X-API-KEY`, jadi `API_KEY` SIMBG5 harus sama dengan `INTERNAL_API_KEY` SIMBG4. `SIMBG4_BASE_URL` yang ada tetapi kosong membuat `/pesanan` serta claim dan item yang memakai `pesananId` menjawab 500. `PROFILE_BASE_URL` belum dibaca aplikasi karena integrasinya belum dikerjakan.

```bash
./gradlew bootRun
```

Untuk mencoba endpoint tanpa login ke Profile, buat token uji. Script membaca `JWT_SECRET` dari environment atau `.env`, dan token berlaku 1 jam. Jika sudah kedaluwarsa, jalankan ulang script.

```bash
python3 generate_jwt.py kepala        # sub acak, pilihan role: admin, koor, kepala, gizi, petugas, operator
python3 generate_jwt.py kepala demo   # sub sama dengan akun di data seed, hanya admin, koor, kepala
```

Mode biasa membuat `sub` acak, jadi pengguna tersebut tidak punya data sendiri di data seed. Mode `demo` memakai akun data seed yang juga dibuat oleh seed Profile: `USR0001` (admin), `USR0003` (dummy_koordinator_bgn), dan `USR0004` (dummy_kepala_sppg). Jadi claim, persetujuan, dan invoice milik akun tersebut langsung tampil, misalnya di `/home` untuk Kepala SPPG. Token `kepala` di kedua mode membawa `dapurId` `DPR0001`, seperti token Kepala SPPG dari Profile. Token `gizi` dan `petugas` juga membawanya. Role `gizi` dan `petugas` tidak punya akses ke SIMBG5, jadi tokennya untuk mengetes 403. Role `operator` hanya bisa membaca laporan insiden dan denda. Karena `sub`-nya acak, SIMBG2 tidak mencatatnya sebagai operator sekolah mana pun, jadi daftarnya kosong.

API berjalan di `http://localhost:8085`. PostgreSQL berjalan di port `15432`.

Untuk skema dari versi sebelum ANG5, sesuaikan data claim dan ganti check constraint `claim_status_valid` agar hanya menerima `DIAJUKAN`, `DISETUJUI`, `DITOLAK`, dan `DIBATALKAN`. Mode `ddl-auto: update` mempertahankan check constraint yang sudah ada. Untuk database pengembangan yang hanya berisi data contoh, skema bisa dibuat ulang agar Hibernate dan Seeder menerapkan aturan terbaru.

Saat aplikasi start, Seeder mengisi data contoh yang konsisten dengan aturan bisnis:

- Saat tabel anggaran kosong: 7 anggaran (AKTIF dan NONAKTIF, satu di atas batas Integer), 19 komponen (masing-masing memakai bahan baku AKTIF dari seed SIMBG1 yang direplikasi SIMBG4, dengan nama komponen sama dengan nama bahan bakunya), 16 claim dengan semua status (termasuk claim yang ditolak final dan yang diajukan ulang), 39 item, 6 bukti pengeluaran PDF pada item yang merujuk pesanan, 6 invoice dengan semua status, dan 6 pembayaran.
- Saat tabel denda insiden kosong: 4 denda dengan semua status.
- Saat baris `BPE` di `id_counter` belum ada: baris itu dibuat dengan nomor terakhir sama dengan ID bukti pengeluaran tertinggi yang sudah tersimpan (0 bila belum ada), jadi database yang sudah berisi bukti melanjutkan nomornya tanpa mengubah ID lama.

Start berikutnya tidak menambah data. Pelaku pada data seed memakai ID akun seed Profile, ditambah tiga akun (`USR9001` sampai `USR9003`) yang belum ada di Profile.

## Tes

```bash
./gradlew test
```

Tes memakai H2 di memori. Cek coverage Jacoco ikut dijalankan dan build gagal jika line coverage di bawah 80%. Laporannya ada di `build/reports/jacoco/test/html/index.html`.

Skenario konkurensi dan lock juga bisa dijalankan ke PostgreSQL. Tes ini terpisah dari `./gradlew test` dan hanya membaca tiga environment variable berikut, bukan `.env`:

```bash
POSTGRES_TEST_URL='jdbc:postgresql://<host>/<database>?sslmode=require' \
POSTGRES_TEST_USERNAME='<username>' \
POSTGRES_TEST_PASSWORD='<password>' \
./gradlew postgresTest
```

Tabelnya dibuat di skema `simbg5_test` dan dihapus lagi setelah tes, jadi data di skema `public` tidak disentuh. User database butuh izin membuat skema. Untuk Neon, pakai host tanpa `-pooler` karena tes menyetel `lock_timeout` per sesi. Untuk PostgreSQL dari `docker-compose.yml`, URL-nya `jdbc:postgresql://localhost:15432/simbg5_db`.

## Deployment

Setiap push menjalankan pipeline GitLab CI/CD di `.gitlab-ci.yml`. Job `test` menjalankan tes beserta cek coverage, dan job berikutnya tidak jalan jika gagal. Job `build` membuat image dengan Buildah lalu mengirimnya ke Docker Hub. Job `deploy` hanya jalan di `main`, masuk ke VM lewat SSH, membuat network dan container PostgreSQL bila belum ada, lalu mengganti container aplikasi dengan image yang baru. Semua alamat, nama container, dan kredensial diambil dari variabel CI/CD GitLab.

Waktu yang dicatat aplikasi (`createdAt`, `submittedAt`, `approvedAt`, dan sejenisnya) disimpan tanpa zona waktu dan mengikuti zona JVM. Image menyetel `TZ=Asia/Jakarta`, jadi di container semuanya WIB. Saat dijalankan tanpa container, zonanya mengikuti komputer.

## Dokumentasi API

Dokumentasi lengkap beserta contoh request dan response tersedia di Swagger UI: `http://localhost:8085/docs`.

Setiap endpoint (kecuali Swagger) wajib membawa JWT dari Profile di header `Authorization: Bearer <token>`. Role dibaca dari claim `role`. Di Bruno, isi `simbg5-url` dengan base URL SIMBG5 dan `simbg-token` dengan JWT.

| Method | Path                                   | Keterangan                                                              | Role                                   |
| ------ | -------------------------------------- | ----------------------------------------------------------------------- | -------------------------------------- |
| GET    | `/home`                                | Ringkasan beranda (invoice KEPALA_SPPG hanya dari claim yang ia ajukan) | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/sekolah`                             | Daftar sekolah dari SIMBG2                                              | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/sekolah/{id}`                        | Detail sekolah dari SIMBG2                                              | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/anggaran`                            | Daftar anggaran beserta nama sekolah dari SIMBG2                        | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/anggaran/{id}`                       | Detail anggaran beserta alokasi, sisa dana, dan nama sekolah            | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/anggaran`                            | Tambah anggaran untuk sekolah yang ada di SIMBG2                        | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/anggaran/{anggaranId}/komponen`      | Daftar komponen anggaran                                                | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/anggaran/{anggaranId}/komponen/{id}` | Detail komponen                                                         | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/anggaran/{anggaranId}/komponen`      | Tambah komponen dari bahan baku SIMBG4                                  | ADMIN, KOORDINATOR_BGN                 |
| PUT    | `/anggaran/{anggaranId}/komponen/{id}` | Ubah komponen dari bahan baku SIMBG4                                    | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/claim`                               | Daftar claim dengan ID, tanggal, total nominal, dan status               | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/claim/{id}`                          | Detail claim beserta daftar item                                        | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/claim`                               | Buat dan ajukan claim beserta minimal satu item                          | ADMIN, KEPALA_SPPG                     |
| PUT    | `/claim/{id}`                          | Ubah tanggal atau deskripsi claim berstatus DIAJUKAN                     | ADMIN, KEPALA_SPPG                     |
| PATCH  | `/claim/{id}/status`                   | Ubah status claim                                                       | Tergantung status tujuan (lihat bawah) |
| GET    | `/claim/{claimId}/item`                | Daftar item claim                                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/claim/{claimId}/item/{id}`           | Detail item claim                                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/claim/{claimId}/item`                | Tambah item pada claim berstatus DIAJUKAN                                | ADMIN, KEPALA_SPPG                     |
| PUT    | `/claim/{claimId}/item/{id}`           | Ubah item pada claim berstatus DIAJUKAN                                  | ADMIN, KEPALA_SPPG                     |
| GET    | `/claim/{claimId}/item/{claimItemId}/bukti` | Daftar bukti pengeluaran item                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/claim/{claimId}/item/{claimItemId}/bukti/{id}` | Detail bukti pengeluaran                                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/claim/{claimId}/item/{claimItemId}/bukti/{id}/file` | Isi file bukti pengeluaran                                | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/claim/{claimId}/item/{claimItemId}/bukti` | Unggah bukti pengeluaran pada claim berstatus DIAJUKAN              | ADMIN, KEPALA_SPPG                     |
| DELETE | `/claim/{claimId}/item/{claimItemId}/bukti/{id}` | Hapus bukti pengeluaran pada claim berstatus DIAJUKAN          | ADMIN, KEPALA_SPPG                     |
| GET    | `/pesanan`                             | Daftar pesanan SELESAI atau DITUTUP dari SIMBG4                          | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/pesanan/{id}`                        | Detail pesanan beserta nilai barang diterima dari SIMBG4                 | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/invoice`                             | Daftar invoice                                                          | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| GET    | `/invoice/{invoiceNumber}`             | Detail invoice beserta claim dasar dan pembayaran                       | ADMIN, KOORDINATOR_BGN, KEPALA_SPPG    |
| POST   | `/invoice`                             | Terbitkan invoice                                                       | ADMIN, KOORDINATOR_BGN                 |
| POST   | `/invoice/{invoiceNumber}/payment`     | Catat pembayaran invoice                                                | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/invoice/statistik`                   | Statistik claim dan invoice                                             | ADMIN, KOORDINATOR_BGN                 |
| GET    | `/insiden`                             | Daftar laporan insiden dari SIMBG2 beserta penanda denda                | ADMIN, KOORDINATOR_BGN, OPERATOR_SEKOLAH |
| GET    | `/insiden/{id}`                        | Detail laporan insiden dari SIMBG2                                      | ADMIN, KOORDINATOR_BGN, OPERATOR_SEKOLAH |
| GET    | `/denda`                               | Daftar denda insiden beserta laporan sumbernya                          | ADMIN, KOORDINATOR_BGN, OPERATOR_SEKOLAH |
| GET    | `/denda/{id}`                          | Detail denda insiden beserta laporan sumbernya                          | ADMIN, KOORDINATOR_BGN, OPERATOR_SEKOLAH |
| POST   | `/denda`                               | Tetapkan denda dari laporan insiden SIMBG2                               | ADMIN, KOORDINATOR_BGN                 |
| PATCH  | `/denda/{id}/status`                   | Ubah status denda menjadi LUNAS atau DIBATALKAN                          | ADMIN, KOORDINATOR_BGN                 |

Kedua endpoint sekolah mengembalikan `id`, `namaSekolah`, `jenjang`, dan `alamat`.

Respons anggaran memuat `sekolahId`, `namaSekolah`, `totalAllocated` (total alokasi komponen), dan `remainingAmount` (sisa dana yang belum dialokasikan). Daftar anggaran mengambil daftar sekolah dari SIMBG2 satu kali per request lalu mencocokkan ID-nya, sedangkan detail mengambil satu sekolah. Jika SIMBG2 gagal atau timeout, atau sekolahnya tidak ada lagi di SIMBG2, daftar dan detail tetap dijawab 200 dari data lokal dengan `namaSekolah` `null`. Tambah anggaran memeriksa sekolah di SIMBG2 setelah validasi body dan periode lolos. Sekolah yang tidak ditemukan dijawab 404 dan SIMBG2 yang gagal atau timeout dijawab 503. Pada keduanya anggaran tidak disimpan. `GET /home` tidak memanggil SIMBG2. Jumlah sekolahnya dihitung dari `sekolahId` anggaran di SIMBG5.

Body tambah dan ubah komponen:

```json
{
  "bahanBakuId": "BHN0005",
  "allocatedAmount": 5000000,
  "maxRate": 2500000,
  "rateBasis": "TOTAL",
  "description": "Pengadaan telur ayam per pesanan pembelian"
}
```

`bahanBakuId`, `allocatedAmount` (lebih dari 0), `maxRate` (lebih dari 0), dan `rateBasis` (`PER_PORSI`, `PER_HARI`, atau `TOTAL`) wajib diisi. `componentName` tidak diterima dari request. Setelah body lolos validasi serta anggaran dan komponennya ditemukan, SIMBG5 memanggil `GET {SIMBG4_BASE_URL}/api/bahan` dengan JWT pengguna (batas waktu koneksi 2 detik dan baca 3 detik), mencari `bahanBakuId` di daftar tersebut, lalu mengisi `componentName` dengan `nama` bahan baku. Bahan baku yang tidak ada dijawab 404. Bahan baku berstatus selain `AKTIF` dijawab 400 saat tambah, dan saat ubah yang mengganti bahan baku. Ubah yang tetap memakai bahan baku lama boleh walaupun bahan bakunya sudah nonaktif. SIMBG4 yang gagal, menolak request, mengirim respons yang tidak bisa dibaca, atau timeout dijawab 503. Pada semua penolakan itu komponen tidak disimpan atau diubah. Setelah itu baru aturan alokasi diperiksa dengan anggaran terkunci: total alokasi tidak boleh melebihi `totalAnggaran`, alokasi tidak boleh di bawah `usedAmount`, dan `maxRate` tidak boleh di bawah harga satuan item claim yang masih dihitung. Daftar dan detail komponen hanya membaca data SIMBG5, jadi tetap berjalan saat SIMBG4 tidak tersedia.

`POST /claim` membuat claim berstatus `DIAJUKAN` pada anggaran `AKTIF`. Kirim `anggaranId`, `claimDate`, deskripsi opsional, `dapurId` opsional untuk ADMIN, dan minimal satu item dalam `claimItems`. Claim dan semua item disimpan dalam satu transaksi. Respons 201 berisi detail claim beserta item dan total nominalnya.

```json
{
  "anggaranId": "ANG0001",
  "claimDate": "2026-11-20",
  "description": "Klaim MBG November 2026",
  "claimItems": [
    {
      "budgetComponentId": "BGC0002",
      "description": "Pisang ambon untuk 100 porsi",
      "quantity": 100,
      "unitPrice": 3500
    },
    {
      "budgetComponentId": "BGC0005",
      "description": "Pembelian beras 500 kg",
      "quantity": 1,
      "unitPrice": 6750000,
      "pesananId": "PO0006"
    }
  ]
}
```

Setiap item wajib mengisi `budgetComponentId`, `description`, `quantity`, dan `unitPrice`. `pesananId` opsional dan tidak boleh kosong atau berisi spasi jika dikirim. Aturan item berlaku untuk pembuatan claim, penambahan item, dan pengubahan item. Setiap komponen harus berasal dari `anggaranId` claim. Harga satuan paling tinggi sebesar `maxRate`. Nominal item dihitung dari `quantity × unitPrice` dan penggunaan komponen tidak boleh melebihi `allocatedAmount`. Item dari claim yang dibatalkan atau ditolak untuk ketiga kalinya tidak ikut dihitung. Saat item diubah pada komponen yang sama, pemakaian lamanya dikurangkan sebelum nominal baru diperiksa. Penambahan dan pengubahan item memperbarui `totalClaim`.

Item dengan `pesananId` diperiksa setelah aturan tarif dan alokasi lolos. Pesanan yang sudah dipakai item lain dijawab 409, lalu SIMBG5 mengambil pesanan dari `GET {SIMBG4_BASE_URL}/api/internal/pesanan/{id}` dengan `X-API-KEY` (batas waktu koneksi 2 detik dan baca 3 detik). Pesanan harus berstatus `SELESAI` atau `DITUTUP`, `dapurId`-nya harus sama dengan `dapurId` claim, dan `amount` item tidak boleh melebihi `totalNilaiDiterima` pesanan. Pesanan yang tidak ada di SIMBG4 dijawab 404, sedangkan SIMBG4 yang gagal, menolak request, mengirim respons yang tidak bisa dibaca, atau timeout dijawab 503. Pada semua penolakan itu claim dan item tidak disimpan atau diubah, termasuk item lain dalam payload yang sama. Satu pesanan hanya bisa dipakai satu item dari claim yang masih dihitung, termasuk dua item dalam satu payload dan request bersamaan (kolom `active_pesanan_id` unik). Item boleh tetap memakai pesanannya saat diubah, dan item yang melepas `pesananId` membebaskan pesanannya. Pesanan dari claim yang dibatalkan atau ditolak untuk ketiga kalinya bisa dipakai lagi oleh claim baru, sedangkan item lama tetap menyimpan `pesananId`. Item tanpa `pesananId` tidak memanggil SIMBG4.

`GET /pesanan` meneruskan ke `GET {SIMBG4_BASE_URL}/api/internal/pesanan` dan `GET /pesanan/{id}` ke `/api/internal/pesanan/{id}` dengan `X-API-KEY` dan batas waktu yang sama. SIMBG4 hanya mengembalikan pesanan `SELESAI` atau `DITUTUP`. Respons memuat `id`, `dapurId`, `pemasok` (`id` dan `nama`), `tanggalPesanan`, `status`, `detail` (`bahanBakuId`, `namaBahan`, `jumlahDiterima`, `hargaSatuan`, `nilaiDiterima` = `jumlahDiterima × hargaSatuan`), `totalNilaiDiterima`, dan `claimItemId`, yaitu item claim yang sedang memakai pesanan itu atau `null`. ADMIN dan KOORDINATOR_BGN dapat memfilter dengan `?dapurId=`. Untuk KEPALA_SPPG filter selalu `dapurId` token, dan detail pesanan dapur lain dijawab 404. Pesanan yang tidak ditemukan dijawab 404 dan SIMBG4 yang gagal atau timeout dijawab 503.

Bukti pengeluaran diunggah sebagai `multipart/form-data` dengan satu file pada part `file`:

```bash
curl -X POST "$SIMBG5/claim/CLM0004/item/CLI0011/bukti" -H "Authorization: Bearer $TOKEN" -F "file=@nota.pdf"
```

Satu item bisa punya banyak bukti. File wajib PDF, JPG, atau PNG dengan ukuran paling besar 5 MB, dan formatnya dibaca dari isi file, bukan dari nama atau Content-Type kiriman. Respons memuat `id` (`BPE0001`), `claimItemId`, `namaFile` (nama file tanpa path), `fileUrl` (path endpoint isi file), `tipeFile` (`application/pdf`, `image/jpeg`, atau `image/png`), `uploadedBy` (dari `sub` JWT), dan `createdAt` (waktu unggah). Isi file disimpan di database, jadi tetap tersedia setelah aplikasi dimulai ulang atau di-deploy ulang. `GET .../bukti/{id}/file` mengirim isi file dengan `Content-Type` sesuai `tipeFile` dan `Content-Disposition: inline`. Unggah dan hapus hanya untuk claim berstatus `DIAJUKAN`, dan claim dikunci selama prosesnya supaya tidak bentrok dengan persetujuan bersamaan. Nomor ID diambil dari baris `BPE` di `id_counter` yang dikunci sampai unggahan selesai, jadi unggahan bersamaan pada claim berbeda tetap berhasil dengan ID berbeda, dan ID bukti yang sudah dihapus tidak dipakai lagi. Detail claim dan item memuat daftar `buktiPengeluaran` per item. Item yang bukan bagian dari claim, atau bukti yang bukan milik item, dijawab 404.

ADMIN dan KEPALA_SPPG dapat mengajukan claim baru, mengajukan ulang claim yang ditolak kurang dari tiga kali, serta mengubah tanggal, deskripsi, dan item selama statusnya `DIAJUKAN`. Claim yang ditolak harus diajukan ulang sebelum bisa diubah. ADMIN dan KOORDINATOR_BGN dapat menyetujui, menolak, dan membatalkan claim berstatus `DIAJUKAN`. Penolakan membutuhkan `rejectedReason`. Penolakan ketiga bersifat final.

Setiap pengajuan mengisi `submittedAt` dan `submittedBy`. Pengaju, penyetuju, dan penolak diambil dari `sub` JWT. `dapurId` claim baru dari KEPALA_SPPG selalu diambil dari klaim `dapurId` JWT, dan `dapurId` di body diabaikan. Untuk ADMIN, `dapurId` diambil dari body. Claim ADMIN tanpa `dapurId` tetap bisa dibuat, tetapi tidak bisa memakai pesanan.

KEPALA_SPPG hanya melihat dan mengubah claim, item, bukti pengeluaran, pesanan, dan invoice milik dapurnya. Data dapur lain dijawab 404. Token KEPALA_SPPG tanpa klaim `dapurId` dijawab 401.

Body catat pembayaran invoice, responsnya invoice terbaru:

```json
{
  "amount": 1000000,
  "paymentDate": "2026-11-25",
  "referenceNumber": "TRF-BNI-20261125-001"
}
```

Laporan insiden dibaca dari `GET {SIMBG2_BASE_URL}/api/internal/insiden` dan `/api/internal/insiden/{id}` dengan `X-API-KEY` (batas waktu koneksi 2 detik dan baca 3 detik). Respons `/insiden` memuat `id`, `sekolahId`, `namaSekolah`, `tanggalKejadian`, `jenis` (kategori insiden), `tingkatKeparahan`, `jumlahTerdampak`, `deskripsi`, dan `status` dari SIMBG2, ditambah `dendaId` (denda SIMBG5 untuk laporan itu, atau `null`) dan `dapatDidenda`. `dapatDidenda` bernilai `true` hanya untuk laporan berstatus `DITINJAU` atau `SELESAI` yang belum punya denda. Laporan yang tidak ada di SIMBG2 dijawab 404, sedangkan SIMBG2 yang gagal, menolak request, atau timeout dijawab 503.

Body tetapkan denda:

```json
{
  "laporanInsidenId": "INS0002",
  "jenisDenda": "Keracunan Makanan",
  "nominal": 7500000,
  "alasanPenetapan": "12 siswa dirawat setelah makan siang"
}
```

Semua field wajib diisi dan `nominal` harus lebih dari 0. `jenisDenda` berupa teks bebas. Setelah body lolos validasi, SIMBG5 menolak laporan yang sudah punya denda (409), lalu mengambil laporan dari SIMBG2 (404 jika tidak ada, 503 jika SIMBG2 gagal atau timeout) dan menolak laporan yang belum berstatus `DITINJAU` atau `SELESAI` (400). Pada semua penolakan itu denda tidak disimpan. `sekolahId` diambil dari laporan, `ditetapkanOleh` dari `sub` JWT, `ditetapkanAt` dari waktu server, dan status awalnya `DITETAPKAN`. Kolom `laporan_insiden_id` unik, jadi dua permintaan bersamaan untuk laporan yang sama hanya menghasilkan satu denda dan yang lain dijawab 409.

Body ubah status denda:

```json
{
  "status": "DIBATALKAN",
  "alasanPembatalan": "Laporan terbukti keliru"
}
```

`status` hanya boleh `LUNAS` atau `DIBATALKAN`, dan hanya dari `DITETAPKAN`. `alasanPembatalan` wajib saat membatalkan. Perubahan status mengisi `statusDiubahAt` dan `statusDiubahOleh` (dari `sub` JWT), dan denda dikunci selama diubah supaya dua perubahan bersamaan tidak saling menimpa.

Respons denda memuat `laporanInsiden`, yaitu laporan sumber dari SIMBG2. Daftar denda mengambil daftar laporan satu kali per request, sedangkan detail mengambil satu laporan. Jika SIMBG2 gagal atau laporannya tidak ada lagi, daftar dan detail denda tetap dijawab 200 dari data lokal dengan `laporanInsiden` `null`.

OPERATOR_SEKOLAH hanya melihat laporan dan denda dari sekolah yang ia operasikan, yaitu sekolah dengan `operatorSekolahId` sama dengan `sub` di SIMBG2 (`GET /api/internal/sekolah?operatorSekolahId={sub}`). Laporan dan denda sekolah lain dijawab 404. Jika daftar sekolah itu gagal diambil, request operator dijawab 503.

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
| Claim diajukan tanpa item | 400 | Claim harus memiliki minimal satu claim item sebelum diajukan |
| Anggaran claim nonaktif | 400 | Claim hanya dapat dibuat pada anggaran berstatus AKTIF: ANG0005 |
| Komponen berasal dari anggaran lain | 400 | Komponen anggaran BGC0006 bukan bagian dari anggaran claim ANG0001 |
| Harga satuan melebihi tarif maksimum | 400 | Harga satuan tidak boleh melebihi tarif maksimum komponen anggaran |
| Nominal item overflow atau penggunaan melebihi alokasi komponen | 400 | Total claim item tidak boleh melebihi alokasi dana komponen anggaran |
| Ubah claim di luar status DIAJUKAN | 400 | Claim hanya dapat diubah saat berstatus DIAJUKAN, status saat ini: DITOLAK |
| Tambah atau ubah item di luar status DIAJUKAN | 400 | Claim item hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: DITOLAK |
| Transisi status tidak diizinkan | 400 | Perubahan status claim dari DITOLAK ke DISETUJUI tidak diperbolehkan |
| Penolakan tanpa alasan | 400 | Alasan penolakan wajib diisi saat claim ditolak |
| Pengajuan ulang setelah penolakan ketiga | 400 | Claim sudah ditolak 3 kali dan tidak dapat diajukan kembali. silakan buat claim baru |
| Laporan insiden belum DITINJAU atau SELESAI saat tetapkan denda | 400 | Denda hanya dapat ditetapkan untuk laporan insiden berstatus DITINJAU atau SELESAI: INS0005 berstatus DILAPORKAN |
| Transisi status denda tidak diizinkan | 400 | Perubahan status denda dari LUNAS ke DIBATALKAN tidak diperbolehkan |
| Pembatalan denda tanpa alasan | 400 | Alasan pembatalan wajib diisi saat denda dibatalkan |
| Komponen item tidak ditemukan | 404 | Budget component tidak ditemukan: BGC9999 |
| Pesanan belum SELESAI atau DITUTUP | 400 | Pesanan hanya dapat diklaim saat berstatus SELESAI atau DITUTUP: PO0001 berstatus SEBAGIAN_DITERIMA |
| Dapur pesanan berbeda dengan dapur claim | 400 | Pesanan PO0006 bukan milik dapur claim |
| Nominal item melebihi nilai barang diterima | 400 | Nominal claim item tidak boleh melebihi nilai barang diterima pesanan PO0006 |
| Pesanan sudah dipakai item lain | 409 | Pesanan sudah diklaim: PO0001 |
| Pesanan tidak ada di SIMBG4 atau di luar dapur Kepala SPPG | 404 | Pesanan tidak ditemukan: PO0099 |
| File bukti kosong atau tidak dikirim | 400 | File bukti pengeluaran wajib diunggah |
| File bukti bukan PDF, JPG, atau PNG | 400 | Format file bukti pengeluaran harus PDF, JPG, atau PNG |
| File bukti lebih dari 5 MB | 400 | Ukuran file bukti pengeluaran maksimal 5 MB |
| Nama file bukti kosong atau lebih dari 255 karakter | 400 | Nama file bukti pengeluaran wajib diisi dan maksimal 255 karakter |
| Unggah atau hapus bukti di luar status DIAJUKAN | 400 | Bukti pengeluaran hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: DISETUJUI |
| Bukti tidak ada atau bukan milik item | 404 | Bukti pengeluaran tidak ditemukan: BPE0099 |
| Data tidak ditemukan                          | 404    | Contoh: Anggaran tidak ditemukan: ANG0099                |
| Sekolah tidak ada di SIMBG2 (detail sekolah, tambah anggaran) | 404 | Sekolah tidak ditemukan: SKL0099              |
| Bahan baku tidak ada di SIMBG4 (tambah dan ubah komponen) | 404 | Bahan baku tidak ditemukan: BHN0099                  |
| Laporan insiden tidak ada di SIMBG2 atau di luar sekolah operator | 404 | Laporan insiden tidak ditemukan: INS0099 |
| Denda tidak ada atau di luar sekolah operator | 404 | Denda insiden tidak ditemukan: DND0099 |
| Bahan baku nonaktif dipilih untuk komponen    | 400    | Bahan baku nonaktif tidak dapat dipilih: BHN0013         |
| Endpoint tidak ada                            | 404    | Endpoint tidak ditemukan: /...                           |
| Method tidak didukung                         | 405    | Metode ... tidak didukung (header `Allow` berisi method yang boleh) |
| Accept bukan JSON                             | 406    | Accept tidak didukung, gunakan application/json          |
| Content-Type bukan JSON (atau bukan multipart untuk unggah bukti) | 415 | Content-Type tidak didukung, gunakan application/json (atau multipart/form-data) |
| Data bentrok di database                      | 409    | Data bentrok dengan data lain. silakan coba lagi         |
| Gagal mengunci data atau konflik konkurensi   | 409    | Data sedang diubah oleh request lain. silakan coba lagi  |
| Nomor referensi pembayaran sudah dipakai      | 409    | Contoh: Nomor referensi sudah pernah dicatat: TRF-001    |
| Laporan insiden sudah punya denda             | 409    | Laporan insiden sudah memiliki denda: INS0001            |
| SIMBG2 gagal, tidak tersedia, atau timeout (sekolah, tambah anggaran, sekolah milik operator) | 503 | Layanan sekolah (SIMBG2) tidak tersedia. silakan coba lagi |
| SIMBG2 gagal, menolak request, atau timeout (laporan insiden, tetapkan denda) | 503 | Layanan laporan insiden (SIMBG2) tidak tersedia. silakan coba lagi |
| SIMBG4 gagal, menolak request, atau timeout (tambah dan ubah komponen) | 503 | Layanan bahan baku (SIMBG4) tidak tersedia. silakan coba lagi |
| SIMBG4 gagal, menolak request, atau timeout (pesanan, claim dan item dengan `pesananId`) | 503 | Layanan pesanan pembelian (SIMBG4) tidak tersedia. silakan coba lagi |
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
- Teks fitur ubah claim hanya mengizinkan perubahan saat DRAFT, tapi screenshot claim yang ditolak masih menampilkan tombol "Ubah klaim", "+ Tambah item", dan "Edit" per item, serta tombol "Ajukan ulang". Jadi claim dan item-nya bisa diubah saat DRAFT atau DITOLAK
- Daftar perpindahan status tidak mencantumkan DITOLAK ke DIAJUKAN, padahal teks yang sama mengizinkan claim yang ditolak diajukan kembali maksimal 3 kali. Saya tambahkan perpindahan itu. `rejectionCount` bertambah setiap kali claim ditolak, jadi penolakan keempat bersifat final. `rejectionCount` juga saya tampilkan di respons claim untuk keterangan "Pengajuan ulang n/3".
- Spesifikasi menyebut sistem mengisi `approvedBy`, tapi aplikasi ini tidak punya login. Jadi `approvedBy` saya minta di request saat status diubah ke DISETUJUI dan wajib diisi.
- Format nomor invoice INV-MBG-TAHUN-NNNN tidak menjelaskan tahun mana yang dipakai. Saya ambil tahun dari `invoiceDate`, dan nomor urut NNNN dimulai lagi dari 0001 setiap tahun.
- Contoh respons fitur penerbitan invoice tidak memuat `status`, padahal contoh respons daftar dan detail invoice memuatnya. Saya tetap menyertakan `status` agar semua respons invoice punya bentuk yang sama.
- Contoh respons statistik memakai field `status` untuk bulan penerbitan invoice, misalnya "2024-06-01". Saya ikuti contoh itu: `invoiceStatistics` dikelompokkan per bulan `invoiceDate` dan bulannya ditulis sebagai tanggal 1 di field `status`. `claimStatistics` hanya memuat status DIAJUKAN, DISETUJUI, DITOLAK, dan DIBATALKAN, sesuai contohnya.

### Tugas Kelompok

- Soal TK (hlm. 67–68) mencantumkan empat endpoint `/api/internal/` untuk SIMBG5. Saya pilih untuk tidak menyediakannya karena PBI SIMBG5 tidak mensyaratkannya dan backlog serta naskah modul lain tidak mencantumkan pemanggilnya. SIMBG5 tidak menerima `X-API-KEY` pada request masuk. Soal juga meminta prefix `/api` untuk endpoint publik. Saya pakai rute tanpa prefix itu karena SIMBG5 punya host dan port sendiri.
- Bagian alur dan fitur di naskah masih merinci evaluasi ketepatan distribusi MBG3 dan evaluasi penggunaan anggaran. Saya pilih untuk tidak mengimplementasikan keduanya karena ringkasan naskah (hlm. 60–61) mencoretnya dan PBI resmi tidak mencantumkannya.
- Bukti pengeluaran per item klaim dan penggunaan pesanan MBG4 untuk klaim pengadaan belum tercantum di PBI SIMBG5. Saya pilih mengerjakan keduanya karena naskah memuatnya tanpa coretan (hlm. 60–66, 69) dan keduanya selaras dengan PBI yang ada.
- Soal TK menyebut denda insiden milik SIMBG2, tetapi backlog ANG10 meminta SIMBG5 menyimpan DendaInsiden dan MBG2-42 menyatakan SIMBG2 tidak menyimpan denda. Saya ikut backlog, jadi DendaInsiden disimpan di SIMBG5.
- Backlog ANG10 melarang denda ganda "sesuai aturan yang ditetapkan" tanpa menyebut aturannya. Saya batasi satu denda per laporan, apa pun statusnya, termasuk yang DIBATALKAN, supaya tidak ada denda ganda.
- Backlog ANG10 dan FE ANG20 menyebut laporan yang "memenuhi syarat" tanpa menentukan syaratnya. Saya pilih laporan berstatus DITINJAU atau SELESAI, karena laporan DILAPORKAN belum ditinjau Admin atau Koordinator BGN di SIMBG2 (MBG2-37) sehingga kejadiannya belum diperiksa.
- Backlog ANG10 meminta perubahan status denda tanpa menentukan status dan transisinya. Saya pakai DITETAPKAN sebagai status awal yang hanya bisa berubah menjadi LUNAS atau DIBATALKAN, keduanya final, oleh ADMIN dan KOORDINATOR_BGN (peran yang sama dengan penetapan di FE ANG21). Pembatalan wajib beralasan, karena FE ANG22 meminta alasan pembatalan bila backend mensyaratkannya dan pembatalan menggugurkan denda yang ditetapkan dengan alasan.
- Profile memasukkan `sekolahId` ke token Operator Sekolah, sedangkan MBG2-34 menentukan sekolah operator dari `operatorSekolahId` di SIMBG2. Saya ikut SIMBG2, supaya laporan yang dilihat operator di SIMBG5 sama dengan yang ia lihat di SIMBG2 dan pergantian operator sekolah di SIMBG2 langsung berlaku.
- Backlog ANG10 meminta error yang sesuai saat MBG2 gagal tanpa membedakan baca dan penetapan. Saya jawab 503 untuk laporan insiden dan penetapan denda, tetapi daftar dan detail denda tetap 200 dengan `laporanInsiden` `null`, karena dendanya disimpan di SIMBG5 dan tetap bisa ditampilkan.
- FE ANG15 menampilkan badge DIBATALKAN untuk invoice, tetapi ANG7 hanya punya BELUM_DIBAYAR, DIBAYAR_SEBAGIAN, dan LUNAS, dan tidak ada aturan yang menghasilkan DIBATALKAN. Saya ikut ANG7.
- Backlog ANG2 dan ANG3 tidak memberi Kepala SPPG akses ke anggaran, padahal Kepala SPPG harus memilih anggaran dan komponen saat membuat claim. Saya izinkan KEPALA_SPPG membaca daftar dan detail anggaran serta komponennya. Tambah dan ubah tetap hanya ADMIN dan KOORDINATOR_BGN.
- Backlog ANG23 membatasi data sesuai scope dapur pengguna tanpa menentukan status untuk data dapur lain. Saya pakai 404, bukan 403, supaya keberadaan datanya tidak bocor.
- Soal tidak mengatur token KEPALA_SPPG tanpa `dapurId`. Saya anggap token itu tidak valid (401), supaya Kepala SPPG tidak pernah membaca semua dapur atau membuat claim tanpa dapur.
- Backlog ANG4 tidak mengatur penurunan `maxRate` di bawah `unitPrice` item claim yang sudah ada. Saya tolak perubahan itu untuk item yang masih dihitung ke `usedAmount`, supaya item yang sudah ada tidak melanggar tarif maksimum.
- Backlog ANG3 meminta nama komponen berasal dari bahan baku "MBG 1/4", tetapi endpoint internal bahan baku SIMBG1 menurut backlog MBG1-27 dan soal hanya untuk backend SIMBG4, dan soal tidak mencantumkan endpoint bahan baku yang dipanggil SIMBG5. Saya pilih `GET /api/bahan` SIMBG4 dengan meneruskan JWT pengguna, karena endpoint itu publik untuk ADMIN dan KOORDINATOR_BGN (peran yang boleh menambah dan mengubah komponen) dan datanya replika SIMBG1 dengan status AKTIF atau NONAKTIF.
- Backlog ANG3 menyatakan nama komponen hanya bisa berasal dari bahan baku, sedangkan FE ANG6 menampilkan bahan baku terkait "jika ada". Saya ikut backlog BE: `bahanBakuId` wajib dan `componentName` selalu diisi dari nama bahan baku, bukan dari request.
- Backlog ANG4 melarang bahan baku nonaktif dipilih untuk komponen baru tanpa mengatur komponen yang bahan bakunya baru dinonaktifkan. Saya tetap mengizinkan ubah komponen yang mempertahankan bahan baku lamanya, supaya alokasi komponen itu masih bisa diubah. Mengganti ke bahan baku nonaktif tetap ditolak.
- Soal dan backlog ANG2 tidak mengatur detail anggaran yang sekolahnya sudah tidak ada di SIMBG2. Saya pilih detail tetap dijawab 200 dengan `namaSekolah` `null`, bukan 404, karena anggarannya sendiri masih ada di SIMBG5. Daftar anggaran juga begitu.
- Naskah meminta validasi format dan ukuran file bukti pengeluaran tanpa menyebut format dan batasnya. Saya pilih PDF, JPG, dan PNG paling besar 5 MB, karena bukti pengeluaran berupa nota, faktur, atau foto struk. Format dibaca dari isi file, bukan dari nama atau Content-Type kiriman, supaya file lain tidak lolos hanya dengan mengganti ekstensi.
- Naskah menyebut `fileUrl` sebagai lokasi penyimpanan dokumen tanpa menentukan tempat penyimpanannya. Saya simpan isi file di database dan mengisi `fileUrl` dengan path endpoint isi file, karena container aplikasi diganti setiap deploy tanpa volume sedangkan database punya volume sendiri, dan unggahan yang gagal ikut batal bersama transaksinya.
- Naskah menyatakan pengelolaan bukti pengeluaran mengikuti status Claim dan hak akses tanpa merincinya. Saya izinkan ADMIN dan KEPALA_SPPG mengunggah dan menghapus bukti hanya saat claim DIAJUKAN, sama dengan aturan ubah item ANG5, sedangkan ADMIN, KOORDINATOR_BGN, dan KEPALA_SPPG dapat melihatnya untuk pemeriksaan dan persetujuan.
- Soal dan backlog SIMBG5 tidak menentukan dapur untuk claim yang dibuat ADMIN, padahal pesanan harus cocok dengan dapur claim. Saya ikut aturan SIMBG4 bahwa ADMIN memilih dapur dan mengirim `dapurId` pada request, sedangkan Kepala SPPG selalu memakai `dapurId` token. `dapurId` dari ADMIN tidak dicek ke SIMBG3, tetapi claim yang memakai pesanan tetap harus cocok dengan dapur pesanan dari SIMBG4.
- Backlog tambahan melarang klaim ganda pesanan tanpa mengatur claim yang dibatalkan atau ditolak final. Saya anggap pesanan pada claim DIBATALKAN atau yang ditolak ketiga kali tidak lagi diklaim, sama dengan aturan `usedAmount`, karena claim itu tidak akan dibayar dan Kepala SPPG harus membuat claim baru untuk pengeluaran yang sama.
- Naskah memakai nilai barang diterima sebagai referensi klaim pengadaan tanpa aturan pembandingnya. Saya batasi `amount` item paling tinggi `totalNilaiDiterima` pesanan, karena satu pesanan hanya dipakai satu item sehingga seluruh nilai pesanan berada di item itu.

## Integration Note

Pekerjaan integrasi yang ditunda. Setiap entri punya komentar `// Integrasi` di lokasi yang disebut.

- `utils/Seeder.java`, konstanta ID referensi: ganti dengan ID dari seed service pemiliknya. Sekolah dari SIMBG2 (`GET /api/internal/sekolah`), dapur dari SIMBG3 (`GET /api/dapur`, sama dengan `dapurId` akun Kepala SPPG di Profile), pesanan SELESAI atau DITUTUP dari SIMBG4 dengan `dapurId` yang sama dan `totalNilaiDiterima` minimal sebesar `amount` item (seed SIMBG4 saat ini hanya punya `PO0001` berstatus SEBAGIAN_DITERIMA), dan laporan insiden dari SIMBG2 dengan `sekolahId` yang cocok dan status DITINJAU atau SELESAI. SIMBG2 belum punya seed laporan insiden, jadi seed-nya perlu memuat `INS0001` (`SKL0001`), `INS0003` (`SKL0002`), `INS0004` (`SKL0003`), dan `INS0006` (`SKL0006`). Akun `USR0001`, `USR0003`, dan `USR0004` sudah sama dengan seed Profile. `USR9001` sampai `USR9003` (koordinator kedua dan Kepala SPPG untuk `DPR0002` dan `DPR0003`) belum ada di Profile, jadi akunnya perlu ditambahkan di seed Profile lalu ID-nya dipakai di sini.
