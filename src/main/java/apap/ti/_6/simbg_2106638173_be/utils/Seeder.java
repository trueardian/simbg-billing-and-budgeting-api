package apap.ti._6.simbg_2106638173_be.utils;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaranIsi;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import apap.ti._6.simbg_2106638173_be.models.IdCounter;
import apap.ti._6.simbg_2106638173_be.models.InvoicePayment;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.BudgetComponentRepository;
import apap.ti._6.simbg_2106638173_be.repositories.BuktiPengeluaranIsiRepository;
import apap.ti._6.simbg_2106638173_be.repositories.BuktiPengeluaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.repositories.DendaInsidenRepository;
import apap.ti._6.simbg_2106638173_be.repositories.IdCounterRepository;
import apap.ti._6.simbg_2106638173_be.repositories.InvoicePaymentRepository;
import apap.ti._6.simbg_2106638173_be.repositories.PaymentInvoiceRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class Seeder implements CommandLineRunner {

	// Integrasi: ID di bawah ini milik service lain dan harus sama dengan seed service pemiliknya:
	// - SEKOLAH_*: sekolah di SIMBG2 (GET /api/internal/sekolah).
	// - DAPUR_*: dapur di SIMBG3 (GET /api/dapur), sama dengan dapurId akun Kepala SPPG di Profile.
	// - BAHAN_BAKU_*: bahan baku AKTIF di SIMBG4 (GET /api/bahan, replika SIMBG1), dan nama komponen sama dengan nama bahan bakunya.
	// - PESANAN_*: pesanan SELESAI atau DITUTUP di SIMBG4 (GET /api/internal/pesanan/{id}) dengan dapurId yang sama dan total
	//   nilai diterima minimal sebesar amount ClaimItem yang memakainya.
	// - LAPORAN_INSIDEN_*: laporan insiden di SIMBG2 (GET /api/internal/insiden/{id}) berstatus DITINJAU atau SELESAI dengan
	//   sekolahId yang sama. SIMBG2 belum punya seed laporan insiden.
	// - AKUN_*: ADMIN, KOORDINATOR_1, dan KEPALA_SPPG_1 sudah sama dengan akun seed Profile (admin, dummy_koordinator_bgn, dan
	//   dummy_kepala_sppg). AKUN_KOORDINATOR_2, AKUN_KEPALA_SPPG_2, dan AKUN_KEPALA_SPPG_3 belum ada di seed Profile, jadi
	//   tambahkan akunnya di Profile (KEPALA_SPPG dengan dapurId DPR0002 dan DPR0003) lalu pakai ID-nya di sini.
	private static final String SEKOLAH_1 = "SKL0001";
	private static final String SEKOLAH_2 = "SKL0002";
	private static final String SEKOLAH_3 = "SKL0003";
	private static final String SEKOLAH_4 = "SKL0004";
	private static final String SEKOLAH_5 = "SKL0005";
	private static final String SEKOLAH_6 = "SKL0006";
	private static final String DAPUR_1 = "DPR0001";
	private static final String DAPUR_2 = "DPR0002";
	private static final String DAPUR_3 = "DPR0003";
	private static final String BAHAN_BAKU_BERAS = "BHN0001";
	private static final String BAHAN_BAKU_AYAM = "BHN0004";
	private static final String BAHAN_BAKU_TELUR = "BHN0005";
	private static final String BAHAN_BAKU_IKAN = "BHN0006";
	private static final String BAHAN_BAKU_TAHU = "BHN0008";
	private static final String BAHAN_BAKU_TEMPE = "BHN0009";
	private static final String BAHAN_BAKU_WORTEL = "BHN0010";
	private static final String BAHAN_BAKU_BAYAM = "BHN0011";
	private static final String BAHAN_BAKU_PISANG = "BHN0012";
	private static final String PESANAN_1 = "PO0001";
	private static final String PESANAN_2 = "PO0002";
	private static final String PESANAN_3 = "PO0003";
	private static final String PESANAN_4 = "PO0004";
	private static final String PESANAN_5 = "PO0005";
	private static final String LAPORAN_INSIDEN_1 = "INS0001";
	private static final String LAPORAN_INSIDEN_2 = "INS0003";
	private static final String LAPORAN_INSIDEN_3 = "INS0004";
	private static final String LAPORAN_INSIDEN_4 = "INS0006";
	private static final String AKUN_ADMIN = "USR0001";
	private static final String AKUN_KOORDINATOR_1 = "USR0003";
	private static final String AKUN_KOORDINATOR_2 = "USR9001";
	private static final String AKUN_KEPALA_SPPG_1 = "USR0004";
	private static final String AKUN_KEPALA_SPPG_2 = "USR9002";
	private static final String AKUN_KEPALA_SPPG_3 = "USR9003";

	private final AnggaranRepository anggaranRepository;

	private final BudgetComponentRepository budgetComponentRepository;

	private final ClaimRepository claimRepository;

	private final ClaimItemRepository claimItemRepository;

	private final PaymentInvoiceRepository paymentInvoiceRepository;

	private final InvoicePaymentRepository invoicePaymentRepository;

	private final DendaInsidenRepository dendaInsidenRepository;

	private final BuktiPengeluaranRepository buktiPengeluaranRepository;

	private final BuktiPengeluaranIsiRepository buktiPengeluaranIsiRepository;

	private final IdCounterRepository idCounterRepository;

	public Seeder(AnggaranRepository anggaranRepository, BudgetComponentRepository budgetComponentRepository, ClaimRepository claimRepository, ClaimItemRepository claimItemRepository, PaymentInvoiceRepository paymentInvoiceRepository, InvoicePaymentRepository invoicePaymentRepository, DendaInsidenRepository dendaInsidenRepository, BuktiPengeluaranRepository buktiPengeluaranRepository, BuktiPengeluaranIsiRepository buktiPengeluaranIsiRepository, IdCounterRepository idCounterRepository) {
		this.anggaranRepository = anggaranRepository;
		this.budgetComponentRepository = budgetComponentRepository;
		this.claimRepository = claimRepository;
		this.claimItemRepository = claimItemRepository;
		this.paymentInvoiceRepository = paymentInvoiceRepository;
		this.invoicePaymentRepository = invoicePaymentRepository;
		this.dendaInsidenRepository = dendaInsidenRepository;
		this.buktiPengeluaranRepository = buktiPengeluaranRepository;
		this.buktiPengeluaranIsiRepository = buktiPengeluaranIsiRepository;
		this.idCounterRepository = idCounterRepository;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (anggaranRepository.count() == 0) {
			Anggaran ang1 = seedAnggaran("ANG0001", SEKOLAH_1, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 500_000_000L, "AKTIF", "Anggaran MBG semester ganjil 2026/2027");
			BudgetComponent bgc1 = seedBudgetComponent("BGC0001", ang1, "Daging Ayam Fillet", 320_000_000L, 10_000L, "PER_PORSI", "Lauk ayam untuk paket makan siang", BAHAN_BAKU_AYAM);
			BudgetComponent bgc2 = seedBudgetComponent("BGC0002", ang1, "Pisang Ambon", 60_000_000L, 4_000L, "PER_PORSI", "Satu buah pisang per porsi", BAHAN_BAKU_PISANG);
			BudgetComponent bgc3 = seedBudgetComponent("BGC0003", ang1, "Bayam Hijau", 60_000_000L, 1_000_000L, "PER_HARI", "Sayur bayam untuk seluruh siswa per hari", BAHAN_BAKU_BAYAM);
			BudgetComponent bgc4 = seedBudgetComponent("BGC0004", ang1, "Ikan Kembung Segar", 15_000_000L, 15_000_000L, "TOTAL", "Pengadaan ikan kembung per pesanan pembelian", BAHAN_BAKU_IKAN);
			BudgetComponent bgc5 = seedBudgetComponent("BGC0005", ang1, "Beras Putih Premium", 40_000_000L, 15_000_000L, "TOTAL", "Pengadaan beras per pesanan pembelian", BAHAN_BAKU_BERAS);

			Anggaran ang2 = seedAnggaran("ANG0002", SEKOLAH_2, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 380_000_000L, "AKTIF", "Anggaran MBG semester ganjil 2026/2027");
			BudgetComponent bgc6 = seedBudgetComponent("BGC0006", ang2, "Daging Ayam Fillet", 250_000_000L, 10_000L, "PER_PORSI", "Lauk ayam untuk paket makan siang", BAHAN_BAKU_AYAM);
			BudgetComponent bgc7 = seedBudgetComponent("BGC0007", ang2, "Tahu Putih", 40_000_000L, 400_000L, "PER_HARI", "Lauk tahu untuk seluruh siswa per hari", BAHAN_BAKU_TAHU);
			BudgetComponent bgc8 = seedBudgetComponent("BGC0008", ang2, "Tempe Kedelai", 60_000_000L, 1_200_000L, "PER_HARI", "Lauk tempe untuk seluruh siswa per hari", BAHAN_BAKU_TEMPE);
			BudgetComponent bgc9 = seedBudgetComponent("BGC0009", ang2, "Telur Ayam", 20_000_000L, 5_000_000L, "TOTAL", "Pengadaan telur ayam ras per pesanan pembelian", BAHAN_BAKU_TELUR);

			Anggaran ang3 = seedAnggaran("ANG0003", SEKOLAH_3, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 520_000_000L, "AKTIF", "Anggaran MBG semester ganjil 2026/2027, seluruhnya sudah dialokasikan");
			BudgetComponent bgc10 = seedBudgetComponent("BGC0010", ang3, "Daging Ayam Fillet", 400_000_000L, 10_000L, "PER_PORSI", "Lauk ayam untuk paket makan siang", BAHAN_BAKU_AYAM);
			BudgetComponent bgc11 = seedBudgetComponent("BGC0011", ang3, "Pisang Ambon", 80_000_000L, 4_000L, "PER_PORSI", "Satu buah pisang per porsi", BAHAN_BAKU_PISANG);
			BudgetComponent bgc12 = seedBudgetComponent("BGC0012", ang3, "Wortel Segar", 10_000_000L, 10_000_000L, "TOTAL", "Pengadaan wortel per pesanan pembelian", BAHAN_BAKU_WORTEL);
			BudgetComponent bgc13 = seedBudgetComponent("BGC0013", ang3, "Bayam Hijau", 30_000_000L, 1_000_000L, "PER_HARI", "Sayur bayam untuk seluruh siswa per hari", BAHAN_BAKU_BAYAM);

			seedAnggaran("ANG0004", SEKOLAH_4, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 300_000_000L, "AKTIF", null);

			Anggaran ang5 = seedAnggaran("ANG0005", SEKOLAH_1, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), 400_000_000L, "NONAKTIF", "Anggaran MBG semester genap 2025/2026 yang sudah berakhir");
			seedBudgetComponent("BGC0014", ang5, "Daging Ayam Fillet", 320_000_000L, 10_000L, "PER_PORSI", "Lauk ayam untuk paket makan siang", BAHAN_BAKU_AYAM);
			seedBudgetComponent("BGC0015", ang5, "Tahu Putih", 40_000_000L, 400_000L, "PER_HARI", "Lauk tahu untuk seluruh siswa per hari", BAHAN_BAKU_TAHU);

			Anggaran ang6 = seedAnggaran("ANG0006", SEKOLAH_5, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30), 420_000_000L, "NONAKTIF", "Rencana anggaran MBG semester genap 2026/2027, belum diaktifkan");
			seedBudgetComponent("BGC0016", ang6, "Daging Ayam Fillet", 300_000_000L, 10_000L, "PER_PORSI", "Lauk ayam untuk paket makan siang", BAHAN_BAKU_AYAM);

			Anggaran ang7 = seedAnggaran("ANG0007", SEKOLAH_6, LocalDate.of(2026, 7, 1), LocalDate.of(2027, 6, 30), 2_750_000_000L, "AKTIF", "Anggaran MBG tahun ajaran 2026/2027 untuk sekolah dengan 1.200 siswa");
			BudgetComponent bgc17 = seedBudgetComponent("BGC0017", ang7, "Daging Ayam Fillet", 1_800_000_000L, 12_000L, "PER_PORSI", "Lauk ayam untuk paket makan siang", BAHAN_BAKU_AYAM);
			BudgetComponent bgc18 = seedBudgetComponent("BGC0018", ang7, "Beras Putih Premium", 300_000_000L, 60_000_000L, "TOTAL", "Pengadaan beras per pesanan pembelian", BAHAN_BAKU_BERAS);
			BudgetComponent bgc19 = seedBudgetComponent("BGC0019", ang7, "Bayam Hijau", 150_000_000L, 1_500_000L, "PER_HARI", "Sayur bayam untuk seluruh siswa per hari", BAHAN_BAKU_BAYAM);

			Claim clm1 = claimRepository.save(Claim.builder()
					.id("CLM0001")
					.claimDate(LocalDate.of(2026, 7, 31))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 8, 1, 9, 0))
					.submittedBy(AKUN_KEPALA_SPPG_1)
					.approvedAt(LocalDateTime.of(2026, 8, 5, 14, 0))
					.approvedBy(AKUN_KOORDINATOR_1)
					.description("Klaim MBG Juli 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_1)
					.anggaran(ang1)
					.build());
			seedClaimItem("CLI0001", clm1, bgc1, "Lauk ayam fillet 500 siswa, 12 hari sekolah", 6_000, 9_500L, null);
			seedClaimItem("CLI0002", clm1, bgc2, "Pisang ambon 500 siswa, 12 hari sekolah", 6_000, 3_500L, null);
			seedClaimItem("CLI0003", clm1, bgc4, "Pembelian ikan kembung 500 kg", 1, 12_500_000L, null);
			ClaimItem cli4 = seedClaimItem("CLI0004", clm1, bgc5, "Pembelian beras 1.000 kg", 1, 13_500_000L, PESANAN_1);

			Claim clm2 = claimRepository.save(Claim.builder()
					.id("CLM0002")
					.claimDate(LocalDate.of(2026, 8, 31))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 9, 3, 8, 30))
					.submittedBy(AKUN_KEPALA_SPPG_1)
					.approvedAt(LocalDateTime.of(2026, 9, 8, 10, 15))
					.approvedBy(AKUN_KOORDINATOR_2)
					.description("Klaim MBG Agustus 2026, disetujui setelah satu kali perbaikan")
					.rejectionCount(1)
					.dapurId(DAPUR_1)
					.anggaran(ang1)
					.build());
			seedClaimItem("CLI0005", clm2, bgc1, "Lauk ayam fillet 500 siswa, 20 hari sekolah", 10_000, 9_500L, null);
			seedClaimItem("CLI0006", clm2, bgc2, "Pisang ambon 500 siswa, 20 hari sekolah", 10_000, 3_500L, null);
			seedClaimItem("CLI0007", clm2, bgc3, "Bayam hijau 20 hari", 20, 950_000L, null);
			ClaimItem cli8 = seedClaimItem("CLI0008", clm2, bgc5, "Pembelian beras 1.000 kg", 1, 13_800_000L, PESANAN_2);

			Claim clm3 = claimRepository.save(Claim.builder()
					.id("CLM0003")
					.claimDate(LocalDate.of(2026, 9, 30))
					.totalClaim(0L)
					.status("DIAJUKAN")
					.submittedAt(LocalDateTime.of(2026, 10, 1, 9, 10))
					.submittedBy(AKUN_KEPALA_SPPG_1)
					.description("Klaim MBG September 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_1)
					.anggaran(ang1)
					.build());
			seedClaimItem("CLI0009", clm3, bgc1, "Lauk ayam fillet 500 siswa, 21 hari sekolah", 10_500, 9_500L, null);
			seedClaimItem("CLI0010", clm3, bgc3, "Bayam hijau 21 hari", 21, 950_000L, null);

			Claim clm4 = claimRepository.save(Claim.builder()
					.id("CLM0004")
					.claimDate(LocalDate.of(2026, 10, 20))
					.totalClaim(0L)
					.status("DIAJUKAN")
					.submittedAt(LocalDateTime.of(2026, 10, 21, 9, 0))
					.submittedBy(AKUN_KEPALA_SPPG_1)
					.description("Klaim MBG Oktober 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_1)
					.anggaran(ang1)
					.build());
			seedClaimItem("CLI0011", clm4, bgc1, "Lauk ayam fillet 500 siswa, 12 hari sekolah", 6_000, 9_500L, null);

			Claim clm5 = claimRepository.save(Claim.builder()
					.id("CLM0005")
					.claimDate(LocalDate.of(2026, 8, 15))
					.totalClaim(0L)
					.status("DIBATALKAN")
					.submittedAt(LocalDateTime.of(2026, 8, 16, 9, 0))
					.submittedBy(AKUN_KEPALA_SPPG_1)
					.description("Klaim tambahan ikan kembung, batal karena stok masih cukup")
					.rejectionCount(0)
					.dapurId(DAPUR_1)
					.anggaran(ang1)
					.build());
			seedClaimItem("CLI0012", clm5, bgc4, "Tambahan ikan kembung 100 kg", 1, 2_500_000L, null);

			Claim clm6 = claimRepository.save(Claim.builder()
					.id("CLM0006")
					.claimDate(LocalDate.of(2026, 7, 31))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 8, 3, 10, 0))
					.submittedBy(AKUN_KEPALA_SPPG_2)
					.approvedAt(LocalDateTime.of(2026, 8, 10, 13, 30))
					.approvedBy(AKUN_KOORDINATOR_1)
					.description("Klaim MBG Juli 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_2)
					.anggaran(ang2)
					.build());
			seedClaimItem("CLI0013", clm6, bgc6, "Lauk ayam fillet 400 siswa, 12 hari sekolah", 4_800, 9_000L, null);
			seedClaimItem("CLI0014", clm6, bgc7, "Tahu putih, 12 hari", 12, 350_000L, null);
			seedClaimItem("CLI0015", clm6, bgc8, "Tempe kedelai, 12 hari", 12, 1_200_000L, null);

			Claim clm7 = claimRepository.save(Claim.builder()
					.id("CLM0007")
					.claimDate(LocalDate.of(2026, 8, 31))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 9, 2, 9, 0))
					.submittedBy(AKUN_KEPALA_SPPG_2)
					.approvedAt(LocalDateTime.of(2026, 9, 8, 11, 0))
					.approvedBy(AKUN_KOORDINATOR_1)
					.description("Klaim MBG Agustus 2026, invoice belum diterbitkan")
					.rejectionCount(0)
					.dapurId(DAPUR_2)
					.anggaran(ang2)
					.build());
			seedClaimItem("CLI0016", clm7, bgc6, "Lauk ayam fillet 400 siswa, 20 hari sekolah", 8_000, 9_000L, null);
			seedClaimItem("CLI0017", clm7, bgc7, "Tahu putih, 20 hari", 20, 350_000L, null);
			seedClaimItem("CLI0018", clm7, bgc8, "Tempe kedelai, 20 hari", 20, 1_200_000L, null);
			ClaimItem cli19 = seedClaimItem("CLI0019", clm7, bgc9, "Pembelian telur ayam 150 kg", 1, 4_200_000L, PESANAN_3);

			Claim clm8 = claimRepository.save(Claim.builder()
					.id("CLM0008")
					.claimDate(LocalDate.of(2026, 9, 30))
					.totalClaim(0L)
					.status("DITOLAK")
					.submittedAt(LocalDateTime.of(2026, 10, 1, 8, 0))
					.submittedBy(AKUN_KEPALA_SPPG_2)
					.rejectedBy(AKUN_KOORDINATOR_2)
					.rejectedReason("Jumlah porsi melebihi jumlah siswa terdaftar, mohon sesuaikan dengan daftar hadir")
					.description("Klaim MBG September 2026")
					.rejectionCount(1)
					.dapurId(DAPUR_2)
					.anggaran(ang2)
					.build());
			seedClaimItem("CLI0020", clm8, bgc6, "Lauk ayam fillet 400 siswa, 21 hari sekolah", 9_200, 9_000L, null);
			seedClaimItem("CLI0021", clm8, bgc7, "Tahu putih, 21 hari", 21, 350_000L, null);

			Claim clm9 = claimRepository.save(Claim.builder()
					.id("CLM0009")
					.claimDate(LocalDate.of(2026, 10, 15))
					.totalClaim(0L)
					.status("DIAJUKAN")
					.submittedAt(LocalDateTime.of(2026, 10, 19, 9, 30))
					.submittedBy(AKUN_KEPALA_SPPG_2)
					.description("Klaim MBG paruh pertama Oktober 2026, diajukan ulang setelah perbaikan daftar hadir")
					.rejectionCount(1)
					.dapurId(DAPUR_2)
					.anggaran(ang2)
					.build());
			seedClaimItem("CLI0022", clm9, bgc6, "Lauk ayam fillet 400 siswa, 11 hari sekolah", 4_400, 9_000L, null);
			seedClaimItem("CLI0023", clm9, bgc8, "Tempe kedelai, 11 hari", 11, 1_200_000L, null);

			Claim clm10 = claimRepository.save(Claim.builder()
					.id("CLM0010")
					.claimDate(LocalDate.of(2026, 10, 31))
					.totalClaim(0L)
					.status("DITOLAK")
					.submittedAt(LocalDateTime.of(2026, 11, 12, 14, 0))
					.submittedBy(AKUN_KEPALA_SPPG_2)
					.rejectedBy(AKUN_KOORDINATOR_1)
					.rejectedReason("Harga telur pada klaim berbeda dengan nilai barang diterima pada pesanan pembelian")
					.description("Klaim pengadaan telur dan distribusi Oktober 2026")
					.rejectionCount(2)
					.dapurId(DAPUR_2)
					.anggaran(ang2)
					.build());
			ClaimItem cli24 = seedClaimItem("CLI0024", clm10, bgc9, "Pembelian telur ayam 120 kg", 1, 3_600_000L, PESANAN_4);
			seedClaimItem("CLI0025", clm10, bgc7, "Tahu putih, 10 hari", 10, 350_000L, null);

			Claim clm11 = claimRepository.save(Claim.builder()
					.id("CLM0011")
					.claimDate(LocalDate.of(2026, 7, 31))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 8, 1, 10, 0))
					.submittedBy(AKUN_KEPALA_SPPG_3)
					.approvedAt(LocalDateTime.of(2026, 8, 6, 9, 0))
					.approvedBy(AKUN_KOORDINATOR_2)
					.description("Klaim MBG Juli 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_3)
					.anggaran(ang3)
					.build());
			seedClaimItem("CLI0026", clm11, bgc10, "Lauk ayam fillet 600 siswa, 12 hari sekolah", 7_200, 10_000L, null);
			seedClaimItem("CLI0027", clm11, bgc11, "Pisang ambon 600 siswa, 12 hari sekolah", 7_200, 4_000L, null);
			seedClaimItem("CLI0028", clm11, bgc12, "Pembelian wortel segar 650 kg", 1, 6_500_000L, null);

			Claim clm12 = claimRepository.save(Claim.builder()
					.id("CLM0012")
					.claimDate(LocalDate.of(2026, 8, 31))
					.totalClaim(0L)
					.status("DITOLAK")
					.submittedAt(LocalDateTime.of(2026, 9, 25, 13, 0))
					.submittedBy(AKUN_KEPALA_SPPG_3)
					.rejectedBy(AKUN_KOORDINATOR_2)
					.rejectedReason("Bukti belanja bahan makanan masih tidak lengkap setelah dua kali pengajuan ulang")
					.description("Klaim MBG Agustus 2026")
					.rejectionCount(3)
					.dapurId(DAPUR_3)
					.anggaran(ang3)
					.build());
			seedClaimItem("CLI0029", clm12, bgc10, "Lauk ayam fillet 600 siswa, 20 hari sekolah", 12_000, 10_000L, null);
			seedClaimItem("CLI0030", clm12, bgc13, "Bayam hijau 10 hari", 10, 1_000_000L, null);

			Claim clm13 = claimRepository.save(Claim.builder()
					.id("CLM0013")
					.claimDate(LocalDate.of(2026, 9, 30))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 10, 2, 8, 45))
					.submittedBy(AKUN_KEPALA_SPPG_3)
					.approvedAt(LocalDateTime.of(2026, 10, 9, 15, 0))
					.approvedBy(AKUN_KOORDINATOR_1)
					.description("Klaim MBG September 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_3)
					.anggaran(ang3)
					.build());
			seedClaimItem("CLI0031", clm13, bgc10, "Lauk ayam fillet 600 siswa, 21 hari sekolah", 12_600, 10_000L, null);
			seedClaimItem("CLI0032", clm13, bgc11, "Pisang ambon 600 siswa, 21 hari sekolah", 12_600, 4_000L, null);
			seedClaimItem("CLI0033", clm13, bgc13, "Bayam hijau 21 hari", 21, 950_000L, null);

			Claim clm14 = claimRepository.save(Claim.builder()
					.id("CLM0014")
					.claimDate(LocalDate.of(2026, 10, 10))
					.totalClaim(0L)
					.status("DIBATALKAN")
					.submittedAt(LocalDateTime.of(2026, 10, 11, 10, 0))
					.submittedBy(AKUN_KEPALA_SPPG_3)
					.description("Klaim MBG minggu pertama Oktober 2026, batal setelah diajukan karena salah periode")
					.rejectionCount(0)
					.dapurId(DAPUR_3)
					.anggaran(ang3)
					.build());
			seedClaimItem("CLI0034", clm14, bgc10, "Lauk ayam fillet 600 siswa, 5 hari sekolah", 3_000, 10_000L, null);

			Claim clm16 = claimRepository.save(Claim.builder()
					.id("CLM0016")
					.claimDate(LocalDate.of(2026, 8, 31))
					.totalClaim(0L)
					.status("DISETUJUI")
					.submittedAt(LocalDateTime.of(2026, 9, 1, 7, 45))
					.submittedBy(AKUN_KEPALA_SPPG_1)
					.approvedAt(LocalDateTime.of(2026, 9, 4, 16, 20))
					.approvedBy(AKUN_KOORDINATOR_1)
					.description("Klaim MBG Agustus 2026")
					.rejectionCount(0)
					.dapurId(DAPUR_1)
					.anggaran(ang7)
					.build());
			seedClaimItem("CLI0035", clm16, bgc17, "Lauk ayam fillet 1.200 siswa, 20 hari sekolah", 24_000, 11_500L, null);
			ClaimItem cli36 = seedClaimItem("CLI0036", clm16, bgc18, "Pembelian beras 4.000 kg", 1, 54_000_000L, PESANAN_5);
			seedClaimItem("CLI0037", clm16, bgc19, "Bayam hijau 20 hari", 20, 1_400_000L, null);

			Claim clm17 = claimRepository.save(Claim.builder()
					.id("CLM0017")
					.claimDate(LocalDate.of(2026, 10, 31))
					.totalClaim(0L)
					.status("DIAJUKAN")
					.submittedAt(LocalDateTime.of(2026, 11, 3, 10, 30))
					.submittedBy(AKUN_ADMIN)
					.description("Klaim MBG Oktober 2026, diinput Admin karena Kepala SPPG sedang cuti")
					.rejectionCount(0)
					.anggaran(ang7)
					.build());
			seedClaimItem("CLI0038", clm17, bgc17, "Lauk ayam fillet 1.200 siswa, 21 hari sekolah", 25_200, 11_500L, null);
			seedClaimItem("CLI0039", clm17, bgc19, "Bayam hijau 21 hari", 21, 1_400_000L, null);

			seedBuktiPengeluaran("BPE0001", cli4, "faktur-PO0001-beras.pdf", AKUN_KEPALA_SPPG_1, LocalDateTime.of(2026, 8, 1, 8, 50));
			seedBuktiPengeluaran("BPE0002", cli4, "bukti-transfer-PO0001.pdf", AKUN_KEPALA_SPPG_1, LocalDateTime.of(2026, 8, 1, 8, 55));
			seedBuktiPengeluaran("BPE0003", cli8, "faktur-PO0002-beras.pdf", AKUN_KEPALA_SPPG_1, LocalDateTime.of(2026, 9, 3, 8, 20));
			seedBuktiPengeluaran("BPE0004", cli19, "faktur-PO0003-telur.pdf", AKUN_KEPALA_SPPG_2, LocalDateTime.of(2026, 9, 2, 8, 45));
			seedBuktiPengeluaran("BPE0005", cli24, "faktur-PO0004-telur.pdf", AKUN_KEPALA_SPPG_2, LocalDateTime.of(2026, 11, 12, 13, 50));
			seedBuktiPengeluaran("BPE0006", cli36, "faktur-PO0005-beras.pdf", AKUN_KEPALA_SPPG_1, LocalDateTime.of(2026, 9, 1, 7, 30));

			PaymentInvoice inv1 = seedPaymentInvoice("INV-MBG-2026-0001", clm1, LocalDate.of(2026, 8, 7), LocalDate.of(2026, 9, 6));
			seedInvoicePayment("PAY0001", inv1, 50_000_000L, LocalDate.of(2026, 8, 20), "TRF-BNI-20260820-001", AKUN_KOORDINATOR_1);
			seedInvoicePayment("PAY0002", inv1, 54_000_000L, LocalDate.of(2026, 9, 3), "TRF-BNI-20260903-002", AKUN_KOORDINATOR_1);

			PaymentInvoice inv2 = seedPaymentInvoice("INV-MBG-2026-0002", clm11, LocalDate.of(2026, 8, 10), LocalDate.of(2026, 9, 9));
			seedInvoicePayment("PAY0003", inv2, 60_000_000L, LocalDate.of(2026, 8, 28), "TRF-BRI-20260828-001", AKUN_KOORDINATOR_2);

			PaymentInvoice inv3 = seedPaymentInvoice("INV-MBG-2026-0003", clm6, LocalDate.of(2026, 8, 14), LocalDate.of(2026, 9, 13));
			seedInvoicePayment("PAY0004", inv3, 61_800_000L, LocalDate.of(2026, 8, 30), "TRF-MANDIRI-20260830-001", AKUN_KOORDINATOR_1);

			PaymentInvoice inv4 = seedPaymentInvoice("INV-MBG-2026-0004", clm16, LocalDate.of(2026, 9, 7), LocalDate.of(2026, 10, 7));
			seedInvoicePayment("PAY0005", inv4, 150_000_000L, LocalDate.of(2026, 9, 20), "TRF-BNI-20260920-003", AKUN_KOORDINATOR_1);
			seedInvoicePayment("PAY0006", inv4, 100_000_000L, LocalDate.of(2026, 10, 15), "TRF-BNI-20261015-004", AKUN_ADMIN);

			seedPaymentInvoice("INV-MBG-2026-0005", clm2, LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10));

			seedPaymentInvoice("INV-MBG-2026-0006", clm13, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 12, 11));
		}

		if (!idCounterRepository.existsById("BPE")) {
			long lastNumber = buktiPengeluaranRepository.findLastId()
					.map(id -> Long.parseLong(id.substring("BPE".length())))
					.orElse(0L);
			idCounterRepository.save(IdCounter.builder()
					.prefix("BPE")
					.lastNumber(lastNumber)
					.build());
		}

		if (dendaInsidenRepository.count() == 0) {
			seedDendaInsiden("DND0001", LAPORAN_INSIDEN_1, SEKOLAH_1, "Kualitas Makanan", 2_500_000L, "Lauk basi ditemukan pada distribusi makan siang 14 Oktober 2026", "DITETAPKAN", LocalDateTime.of(2026, 10, 16, 10, 0), AKUN_KOORDINATOR_1, null, null, null);
			seedDendaInsiden("DND0002", LAPORAN_INSIDEN_2, SEKOLAH_2, "Keracunan Makanan", 15_000_000L, "23 siswa mengalami gejala keracunan ringan setelah makan siang 8 September 2026", "LUNAS", LocalDateTime.of(2026, 9, 22, 13, 30), AKUN_KOORDINATOR_2, null, LocalDateTime.of(2026, 10, 6, 14, 0), AKUN_KOORDINATOR_2);
			seedDendaInsiden("DND0003", LAPORAN_INSIDEN_3, SEKOLAH_3, "Alergi", 1_000_000L, "Menu mengandung kacang tanpa label alergen", "DIBATALKAN", LocalDateTime.of(2026, 11, 2, 9, 15), AKUN_KOORDINATOR_1, "Label alergen ternyata tercantum pada kemasan menu", LocalDateTime.of(2026, 11, 4, 8, 30), AKUN_KOORDINATOR_1);
			seedDendaInsiden("DND0004", LAPORAN_INSIDEN_4, SEKOLAH_6, "Kualitas Makanan", 5_000_000L, "Nasi kurang matang pada tiga kali distribusi berturut-turut", "DITETAPKAN", LocalDateTime.of(2026, 11, 18, 11, 0), AKUN_ADMIN, null, null, null);
		}
	}

	private Anggaran seedAnggaran(String id, String sekolahId, LocalDate startPeriod, LocalDate endPeriod, long totalAnggaran, String status, String description) {
		return anggaranRepository.save(Anggaran.builder()
				.id(id)
				.startPeriod(startPeriod)
				.endPeriod(endPeriod)
				.totalAnggaran(totalAnggaran)
				.status(status)
				.description(description)
				.sekolahId(sekolahId)
				.build());
	}

	private BudgetComponent seedBudgetComponent(String id, Anggaran anggaran, String componentName, long allocatedAmount, long maxRate, String rateBasis, String description, String bahanBakuId) {
		return budgetComponentRepository.save(BudgetComponent.builder()
				.id(id)
				.componentName(componentName)
				.allocatedAmount(allocatedAmount)
				.maxRate(maxRate)
				.rateBasis(rateBasis)
				.description(description)
				.bahanBakuId(bahanBakuId)
				.anggaran(anggaran)
				.build());
	}

	private ClaimItem seedClaimItem(String id, Claim claim, BudgetComponent budgetComponent, String description, int quantity, long unitPrice, String pesananId) {
		ClaimItem claimItem = claimItemRepository.save(ClaimItem.builder()
				.id(id)
				.description(description)
				.quantity(quantity)
				.unitPrice(unitPrice)
				.amount(quantity * unitPrice)
				.pesananId(pesananId)
				.activePesananId(claim.isCounted() ? pesananId : null)
				.claim(claim)
				.budgetComponent(budgetComponent)
				.build());

		claim.getClaimItems().add(claimItem);
		claim.setTotalClaim(claim.getTotalClaim() + claimItem.getAmount());
		return claimItem;
	}

	private void seedBuktiPengeluaran(String id, ClaimItem claimItem, String namaFile, String uploadedBy, LocalDateTime createdAt) {
		BuktiPengeluaran buktiPengeluaran = buktiPengeluaranRepository.save(BuktiPengeluaran.builder()
				.id(id)
				.claimItem(claimItem)
				.namaFile(namaFile)
				.fileUrl("/claim/" + claimItem.getClaim().getId() + "/item/" + claimItem.getId() + "/bukti/" + id + "/file")
				.tipeFile("application/pdf")
				.uploadedBy(uploadedBy)
				.createdAt(createdAt)
				.build());

		buktiPengeluaranIsiRepository.save(BuktiPengeluaranIsi.builder()
				.buktiPengeluaran(buktiPengeluaran)
				.isi(pdfWithText("Bukti pengeluaran " + claimItem.getId() + " pesanan " + claimItem.getPesananId()))
				.build());
		claimItem.getBuktiPengeluaran().add(buktiPengeluaran);
	}

	private byte[] pdfWithText(String text) {
		String content = "BT /F1 16 Tf 72 720 Td (" + text + ") Tj ET";
		List<String> objects = List.of(
				"<< /Type /Catalog /Pages 2 0 R >>",
				"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
				"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>",
				"<< /Length " + content.length() + " >>\nstream\n" + content + "\nendstream",
				"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");

		StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
		List<Integer> offsets = new ArrayList<>();
		for (int index = 0; index < objects.size(); index++) {
			offsets.add(pdf.length());
			pdf.append(index + 1).append(" 0 obj\n").append(objects.get(index)).append("\nendobj\n");
		}

		int xrefOffset = pdf.length();
		pdf.append("xref\n0 ").append(objects.size() + 1).append("\n0000000000 65535 f \n");
		for (int offset : offsets) {
			pdf.append(String.format("%010d 00000 n \n", offset));
		}
		pdf.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xrefOffset).append("\n%%EOF\n");

		return pdf.toString().getBytes(StandardCharsets.US_ASCII);
	}

	private PaymentInvoice seedPaymentInvoice(String invoiceNumber, Claim claim, LocalDate invoiceDate, LocalDate dueDate) {
		return paymentInvoiceRepository.save(PaymentInvoice.builder()
				.invoiceNumber(invoiceNumber)
				.invoiceDate(invoiceDate)
				.dueDate(dueDate)
				.totalAmount(claim.getTotalClaim())
				.claim(claim)
				.build());
	}

	private void seedInvoicePayment(String id, PaymentInvoice paymentInvoice, long amount, LocalDate paymentDate, String referenceNumber, String recordedBy) {
		invoicePaymentRepository.save(InvoicePayment.builder()
				.id(id)
				.amount(amount)
				.paymentDate(paymentDate)
				.referenceNumber(referenceNumber)
				.recordedBy(recordedBy)
				.paymentInvoice(paymentInvoice)
				.build());
	}

	private void seedDendaInsiden(String id, String laporanInsidenId, String sekolahId, String jenisDenda, long nominal, String alasanPenetapan, String status, LocalDateTime ditetapkanAt, String ditetapkanOleh, String alasanPembatalan, LocalDateTime statusDiubahAt, String statusDiubahOleh) {
		dendaInsidenRepository.save(DendaInsiden.builder()
				.id(id)
				.laporanInsidenId(laporanInsidenId)
				.sekolahId(sekolahId)
				.jenisDenda(jenisDenda)
				.nominal(nominal)
				.alasanPenetapan(alasanPenetapan)
				.status(status)
				.ditetapkanAt(ditetapkanAt)
				.ditetapkanOleh(ditetapkanOleh)
				.alasanPembatalan(alasanPembatalan)
				.statusDiubahAt(statusDiubahAt)
				.statusDiubahOleh(statusDiubahOleh)
				.build());
	}

}
