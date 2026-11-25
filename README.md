# SIMBG5: Anggaran dan Tagihan

Backend REST API untuk modul Anggaran dan Tagihan pada Sistem Informasi Makan Bergizi Gratis. Alurnya: sekolah punya Anggaran, Anggaran dibagi menjadi Budget Component, pengeluaran dicatat sebagai Claim berisi Claim Item, dan Claim yang disetujui diterbitkan Payment Invoice.

## Teknologi

Java 25, Spring Boot 4, Spring Data JPA, PostgreSQL, Lombok, Jakarta Validation, DataFaker, dan springdoc-openapi.

## Arsitektur

```mermaid
flowchart LR
    Client[Web / Bruno] --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> DB[(PostgreSQL)]
    Controller -. exception .-> Handler[GlobalExceptionHandler]
    Seeder --> Repository
```

- Controller menerima request, memvalidasi body dengan `@Valid`, lalu mengubah entitas menjadi DTO lewat `toResponse()`.
- Service berisi seluruh aturan bisnis. Service hanya memakai repository miliknya sendiri, dan memanggil service lain untuk entitas lain.
- Repository memakai Spring Data JPA.
- `GlobalExceptionHandler` menangani error dari controller. Filter Spring Security memakai format respons yang sama untuk error autentikasi dan otorisasi.

### Entitas

```mermaid
erDiagram
    SEKOLAH ||--o{ ANGGARAN : memiliki
    ANGGARAN ||--o{ BUDGET_COMPONENT : dibagi
    ANGGARAN ||--o{ CLAIM : membiayai
    CLAIM ||--o{ CLAIM_ITEM : berisi
    BUDGET_COMPONENT ||--o{ CLAIM_ITEM : dipakai
    CLAIM ||--o| PAYMENT_INVOICE : ditagihkan
```

### Status Claim

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> DIAJUKAN
    DRAFT --> DIBATALKAN
    DIAJUKAN --> DIVERIFIKASI
    DIAJUKAN --> DIBATALKAN
    DIVERIFIKASI --> DISETUJUI
    DIVERIFIKASI --> DITOLAK
    DITOLAK --> DIAJUKAN: maksimal 3 kali
    DISETUJUI --> [*]
    DIBATALKAN --> [*]
```

## Struktur Proyek

```
src/main/java/.../simbg_2106638173_be
├── config         CORS dan OpenAPI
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

API berjalan di `http://localhost:8085`. PostgreSQL berjalan di port `15432`. Saat tabel sekolah masih kosong, Seeder mengisi data sekolah secara otomatis.

## Deployment

Setiap push ke `main` menjalankan pipeline GitLab CI/CD di `.gitlab-ci.yml`. Job `build` membuat image dengan Buildah lalu mengirimnya ke Docker Hub. Job `deploy` masuk ke VM lewat SSH, membuat network dan container PostgreSQL bila belum ada, lalu mengganti container aplikasi dengan image yang baru. Semua alamat, nama container, dan kredensial diambil dari variabel CI/CD GitLab.

## Dokumentasi API

Dokumentasi lengkap beserta contoh request dan response tersedia di Swagger UI: `http://localhost:8085/docs`.

Kirim JWT dari Profile melalui header `Authorization: Bearer <token>`. Di Bruno, isi `simbg5-url` dengan base URL SIMBG5 dan `simbg-token` dengan JWT Profile.

| Method | Path                                   | Keterangan                  |
| ------ | -------------------------------------- | --------------------------- |
| GET    | `/home`                                | Ringkasan beranda           |
| GET    | `/sekolah`                             | Daftar sekolah              |
| GET    | `/anggaran`                            | Daftar anggaran             |
| GET    | `/anggaran/{id}`                       | Detail anggaran             |
| POST   | `/anggaran`                            | Tambah anggaran             |
| GET    | `/anggaran/{anggaranId}/komponen`      | Daftar komponen anggaran    |
| GET    | `/anggaran/{anggaranId}/komponen/{id}` | Detail komponen             |
| POST   | `/anggaran/{anggaranId}/komponen`      | Tambah komponen             |
| PUT    | `/anggaran/{anggaranId}/komponen/{id}` | Ubah komponen               |
| GET    | `/claim`                               | Daftar claim                |
| GET    | `/claim/{id}`                          | Detail claim                |
| POST   | `/claim`                               | Tambah claim                |
| PUT    | `/claim/{id}`                          | Ubah claim                  |
| PATCH  | `/claim/{id}/status`                   | Ubah status claim           |
| GET    | `/claim/{claimId}/item`                | Daftar item claim           |
| GET    | `/claim/{claimId}/item/{id}`           | Detail item claim           |
| POST   | `/claim/{claimId}/item`                | Tambah item claim           |
| PUT    | `/claim/{claimId}/item/{id}`           | Ubah item claim             |
| GET    | `/invoice`                             | Daftar invoice              |
| GET    | `/invoice/{invoiceNumber}`             | Detail invoice              |
| POST   | `/invoice`                             | Terbitkan invoice           |
| GET    | `/invoice/statistik`                   | Statistik claim dan invoice |

Semua respons, termasuk error, memakai bentuk yang sama:

```json
{
  "status": 404,
  "message": "Anggaran tidak ditemukan: ANG0099",
  "timestamp": "2026-10-23T10:00:00.000+07:00",
  "data": null
}
```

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
