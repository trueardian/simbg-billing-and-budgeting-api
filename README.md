# SIMBG MBG5: Anggaran dan Tagihan

## Design Rationale

Beberapa bagian spesifikasi saling bertentangan atau kurang lengkap atau kurang jelas. Berikut keputusan yang saya ambil.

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
- Spesifikasi hanya menyebut `usedAmount` sebagai total ClaimItem yang telah memakai komponen, tanpa membedakan status claim. Saya tidak menghitung ClaimItem dari claim berstatus DIBATALKAN karena claim yang dibatalkan sudah final dan tidak akan dibayar. ClaimItem dari claim berstatus DITOLAK tetap dihitung karena claim tersebut masih bisa diajukan ulang.
- Formulir tambah komponen hanya memberi tanda wajib pada Nama komponen dan Alokasi dana, tapi teks fitur hanya menyebut deskripsi sebagai isian opsional. `maxRate` juga dibutuhkan untuk memeriksa `unitPrice ≤ maxRate` pada ClaimItem. Jadi saya buat `maxRate` dan `rateBasis` wajib diisi.
- Teks fitur tambah claim hanya menyebut `claimDate` dan `description` sebagai isian, tapi formulirnya punya dropdown Anggaran yang wajib diisi. Jadi request tambah claim saya buat mewajibkan `anggaranId`.
- Spesifikasi tidak mengatur claim untuk anggaran berstatus NONAKTIF. Saya hanya mengizinkan claim baru dibuat pada anggaran AKTIF, karena anggaran yang nonaktif tidak seharusnya dipakai untuk pengeluaran baru. Komponen pada anggaran NONAKTIF tetap bisa ditambah dan diubah.
- Contoh respons fitur detail claim memakai pesan "Claim updated successfully", padahal fitur tersebut hanya mengambil data. Saya pakai "Claim retrieved successfully", sama seperti fitur detail lainnya.
