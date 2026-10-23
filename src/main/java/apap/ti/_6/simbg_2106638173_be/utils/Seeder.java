package apap.ti._6.simbg_2106638173_be.utils;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.BudgetComponentRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.repositories.PaymentInvoiceRepository;
import apap.ti._6.simbg_2106638173_be.repositories.SekolahRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class Seeder implements CommandLineRunner {

	private final SekolahRepository sekolahRepository;

	private final AnggaranRepository anggaranRepository;

	private final BudgetComponentRepository budgetComponentRepository;

	private final ClaimRepository claimRepository;

	private final ClaimItemRepository claimItemRepository;

	private final PaymentInvoiceRepository paymentInvoiceRepository;

	public Seeder(SekolahRepository sekolahRepository, AnggaranRepository anggaranRepository, BudgetComponentRepository budgetComponentRepository, ClaimRepository claimRepository, ClaimItemRepository claimItemRepository, PaymentInvoiceRepository paymentInvoiceRepository) {
		this.sekolahRepository = sekolahRepository;
		this.anggaranRepository = anggaranRepository;
		this.budgetComponentRepository = budgetComponentRepository;
		this.claimRepository = claimRepository;
		this.claimItemRepository = claimItemRepository;
		this.paymentInvoiceRepository = paymentInvoiceRepository;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (sekolahRepository.count() == 0) {
			Faker faker = new Faker(Locale.of("id", "ID"));

			for (int i = 1; i <= 10; i++) {
				String educationLevel = faker.options().option("SD", "SMP", "SMA", "SMK");
				Sekolah sekolah = Sekolah.builder()
						.id(String.format("SKL%04d", i))
						.nama(educationLevel + " " + faker.address().cityName())
						.educationLevel(educationLevel)
						.address(faker.address().fullAddress())
						.build();
				sekolahRepository.save(sekolah);
			}
		}

		if (anggaranRepository.count() > 0) {
			return;
		}

		List<Sekolah> sekolahs = sekolahRepository.findAllByOrderByIdAsc();

		Anggaran ang1 = seedAnggaran("ANG0001", sekolahs.get(0), LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 480_000_000, "AKTIF", "Anggaran MBG semester ganjil 2026/2027");
		BudgetComponent bgc1 = seedBudgetComponent("BGC0001", ang1, "Bahan Makanan", 330_000_000, 10_000, "PER_PORSI", "Beras, lauk pauk, sayur, dan buah");
		BudgetComponent bgc2 = seedBudgetComponent("BGC0002", ang1, "Susu", 60_000_000, 4_000, "PER_PORSI", "Susu kotak 200 ml");
		BudgetComponent bgc3 = seedBudgetComponent("BGC0003", ang1, "Operasional Dapur", 60_000_000, 1_000_000, "PER_HARI", "Gas, air, listrik, dan kebersihan dapur");
		BudgetComponent bgc4 = seedBudgetComponent("BGC0004", ang1, "Peralatan Makan", 15_000_000, 15_000_000, "TOTAL", "Ompreng, sendok, dan wadah distribusi");

		Anggaran ang2 = seedAnggaran("ANG0002", sekolahs.get(1), LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 380_000_000, "AKTIF", "Anggaran MBG semester ganjil 2026/2027");
		BudgetComponent bgc5 = seedBudgetComponent("BGC0005", ang2, "Bahan Makanan", 250_000_000, 10_000, "PER_PORSI", "Beras, lauk pauk, sayur, dan buah");
		BudgetComponent bgc6 = seedBudgetComponent("BGC0006", ang2, "Distribusi Makanan", 40_000_000, 400_000, "PER_HARI", "Sewa kendaraan pengantar ke sekolah");
		BudgetComponent bgc7 = seedBudgetComponent("BGC0007", ang2, "Honor Relawan Dapur", 60_000_000, 1_200_000, "PER_HARI", "Honor harian empat relawan dapur");

		Anggaran ang3 = seedAnggaran("ANG0003", sekolahs.get(2), LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 520_000_000, "AKTIF", "Anggaran MBG semester ganjil 2026/2027, seluruhnya sudah dialokasikan");
		BudgetComponent bgc8 = seedBudgetComponent("BGC0008", ang3, "Bahan Makanan", 400_000_000, 10_000, "PER_PORSI", "Beras, lauk pauk, sayur, dan buah");
		BudgetComponent bgc9 = seedBudgetComponent("BGC0009", ang3, "Susu", 80_000_000, 4_000, "PER_PORSI", "Susu kotak 200 ml");
		BudgetComponent bgc10 = seedBudgetComponent("BGC0010", ang3, "Sosialisasi Gizi", 10_000_000, 10_000_000, "TOTAL", "Penyuluhan gizi untuk siswa dan orang tua");
		BudgetComponent bgc11 = seedBudgetComponent("BGC0011", ang3, "Operasional Dapur", 30_000_000, 1_000_000, "PER_HARI", "Gas, air, listrik, dan kebersihan dapur");

		seedAnggaran("ANG0004", sekolahs.get(3), LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31), 300_000_000, "AKTIF", null);

		Anggaran ang5 = seedAnggaran("ANG0005", sekolahs.get(0), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), 400_000_000, "NONAKTIF", "Anggaran MBG semester genap 2025/2026 yang sudah berakhir");
		seedBudgetComponent("BGC0012", ang5, "Bahan Makanan", 320_000_000, 10_000, "PER_PORSI", "Beras, lauk pauk, sayur, dan buah");
		seedBudgetComponent("BGC0013", ang5, "Distribusi Makanan", 40_000_000, 400_000, "PER_HARI", "Sewa kendaraan pengantar ke sekolah");

		Anggaran ang6 = seedAnggaran("ANG0006", sekolahs.get(4), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30), 420_000_000, "NONAKTIF", "Rencana anggaran MBG semester genap 2026/2027, belum diaktifkan");
		seedBudgetComponent("BGC0014", ang6, "Bahan Makanan", 300_000_000, 10_000, "PER_PORSI", "Beras, lauk pauk, sayur, dan buah");

		Claim clm1 = claimRepository.save(Claim.builder()
				.id("CLM0001")
				.claimDate(LocalDate.of(2026, 7, 31))
				.totalClaim(0)
				.status("DISETUJUI")
				.submittedAt(LocalDateTime.of(2026, 8, 1, 9, 0))
				.approvedAt(LocalDateTime.of(2026, 8, 5, 14, 0))
				.approvedBy("Rina Wulandari")
				.description("Klaim MBG Juli 2026")
				.rejectionCount(0)
				.anggaran(ang1)
				.build());
		seedClaimItem("CLI0001", clm1, bgc1, "Paket makan siang 500 siswa, 12 hari sekolah", 6_000, 9_500);
		seedClaimItem("CLI0002", clm1, bgc2, "Susu kotak 500 siswa, 12 hari sekolah", 6_000, 3_500);
		seedClaimItem("CLI0003", clm1, bgc4, "Pengadaan 500 set ompreng stainless", 1, 12_500_000);
		seedPaymentInvoice("INV-MBG-2026-0001", clm1, LocalDate.of(2026, 8, 7), LocalDate.of(2026, 9, 6));

		Claim clm2 = claimRepository.save(Claim.builder()
				.id("CLM0002")
				.claimDate(LocalDate.of(2026, 8, 31))
				.totalClaim(0)
				.status("DISETUJUI")
				.submittedAt(LocalDateTime.of(2026, 9, 1, 8, 30))
				.approvedAt(LocalDateTime.of(2026, 9, 4, 10, 15))
				.approvedBy("Rina Wulandari")
				.description("Klaim MBG Agustus 2026")
				.rejectionCount(0)
				.anggaran(ang1)
				.build());
		seedClaimItem("CLI0004", clm2, bgc1, "Paket makan siang 500 siswa, 20 hari sekolah", 10_000, 9_500);
		seedClaimItem("CLI0005", clm2, bgc2, "Susu kotak 500 siswa, 20 hari sekolah", 10_000, 3_500);
		seedClaimItem("CLI0006", clm2, bgc3, "Operasional dapur 20 hari", 20, 950_000);

		Claim clm3 = claimRepository.save(Claim.builder()
				.id("CLM0003")
				.claimDate(LocalDate.of(2026, 9, 30))
				.totalClaim(0)
				.status("DIVERIFIKASI")
				.submittedAt(LocalDateTime.of(2026, 10, 1, 9, 10))
				.description("Klaim MBG September 2026")
				.rejectionCount(0)
				.anggaran(ang1)
				.build());
		seedClaimItem("CLI0007", clm3, bgc1, "Paket makan siang 500 siswa, 21 hari sekolah", 10_500, 9_500);
		seedClaimItem("CLI0008", clm3, bgc3, "Operasional dapur 21 hari", 21, 950_000);

		Claim clm4 = claimRepository.save(Claim.builder()
				.id("CLM0004")
				.claimDate(LocalDate.of(2026, 10, 20))
				.totalClaim(0)
				.status("DRAFT")
				.description("Klaim MBG Oktober 2026")
				.rejectionCount(0)
				.anggaran(ang1)
				.build());
		seedClaimItem("CLI0009", clm4, bgc1, "Paket makan siang 500 siswa, 12 hari sekolah", 6_000, 9_500);

		Claim clm5 = claimRepository.save(Claim.builder()
				.id("CLM0005")
				.claimDate(LocalDate.of(2026, 8, 15))
				.totalClaim(0)
				.status("DIBATALKAN")
				.description("Klaim tambahan peralatan makan, batal karena ompreng masih cukup")
				.rejectionCount(0)
				.anggaran(ang1)
				.build());
		seedClaimItem("CLI0010", clm5, bgc4, "Tambahan 100 set ompreng stainless", 1, 2_500_000);

		Claim clm6 = claimRepository.save(Claim.builder()
				.id("CLM0006")
				.claimDate(LocalDate.of(2026, 7, 31))
				.totalClaim(0)
				.status("DISETUJUI")
				.submittedAt(LocalDateTime.of(2026, 8, 3, 10, 0))
				.approvedAt(LocalDateTime.of(2026, 8, 10, 13, 30))
				.approvedBy("Agus Pratama")
				.description("Klaim MBG Juli 2026")
				.rejectionCount(0)
				.anggaran(ang2)
				.build());
		seedClaimItem("CLI0011", clm6, bgc5, "Paket makan siang 400 siswa, 12 hari sekolah", 4_800, 9_000);
		seedClaimItem("CLI0012", clm6, bgc6, "Sewa mobil boks pengantar, 12 hari", 12, 350_000);
		seedClaimItem("CLI0013", clm6, bgc7, "Honor relawan dapur, 12 hari", 12, 1_200_000);
		seedPaymentInvoice("INV-MBG-2026-0003", clm6, LocalDate.of(2026, 8, 14), LocalDate.of(2026, 9, 13));

		Claim clm7 = claimRepository.save(Claim.builder()
				.id("CLM0007")
				.claimDate(LocalDate.of(2026, 8, 31))
				.totalClaim(0)
				.status("DISETUJUI")
				.submittedAt(LocalDateTime.of(2026, 9, 2, 9, 0))
				.approvedAt(LocalDateTime.of(2026, 9, 8, 11, 0))
				.approvedBy("Agus Pratama")
				.description("Klaim MBG Agustus 2026")
				.rejectionCount(0)
				.anggaran(ang2)
				.build());
		seedClaimItem("CLI0014", clm7, bgc5, "Paket makan siang 400 siswa, 20 hari sekolah", 8_000, 9_000);
		seedClaimItem("CLI0015", clm7, bgc6, "Sewa mobil boks pengantar, 20 hari", 20, 350_000);
		seedClaimItem("CLI0016", clm7, bgc7, "Honor relawan dapur, 20 hari", 20, 1_200_000);

		Claim clm8 = claimRepository.save(Claim.builder()
				.id("CLM0008")
				.claimDate(LocalDate.of(2026, 9, 30))
				.totalClaim(0)
				.status("DITOLAK")
				.submittedAt(LocalDateTime.of(2026, 10, 1, 8, 0))
				.rejectedReason("Jumlah porsi melebihi jumlah siswa terdaftar, mohon sesuaikan dengan daftar hadir")
				.description("Klaim MBG September 2026")
				.rejectionCount(1)
				.anggaran(ang2)
				.build());
		seedClaimItem("CLI0017", clm8, bgc5, "Paket makan siang 400 siswa, 21 hari sekolah", 9_200, 9_000);
		seedClaimItem("CLI0018", clm8, bgc6, "Sewa mobil boks pengantar, 21 hari", 21, 350_000);

		Claim clm9 = claimRepository.save(Claim.builder()
				.id("CLM0009")
				.claimDate(LocalDate.of(2026, 10, 15))
				.totalClaim(0)
				.status("DIAJUKAN")
				.submittedAt(LocalDateTime.of(2026, 10, 19, 9, 30))
				.description("Klaim MBG paruh pertama Oktober 2026, diajukan ulang setelah perbaikan bukti belanja")
				.rejectionCount(1)
				.anggaran(ang2)
				.build());
		seedClaimItem("CLI0019", clm9, bgc5, "Paket makan siang 400 siswa, 11 hari sekolah", 4_400, 9_000);
		seedClaimItem("CLI0020", clm9, bgc7, "Honor relawan dapur, 11 hari", 11, 1_200_000);

		Claim clm10 = claimRepository.save(Claim.builder()
				.id("CLM0010")
				.claimDate(LocalDate.of(2026, 7, 31))
				.totalClaim(0)
				.status("DISETUJUI")
				.submittedAt(LocalDateTime.of(2026, 8, 1, 10, 0))
				.approvedAt(LocalDateTime.of(2026, 8, 6, 9, 0))
				.approvedBy("Dewi Lestari")
				.description("Klaim MBG Juli 2026")
				.rejectionCount(0)
				.anggaran(ang3)
				.build());
		seedClaimItem("CLI0021", clm10, bgc8, "Paket makan siang 600 siswa, 12 hari sekolah", 7_200, 10_000);
		seedClaimItem("CLI0022", clm10, bgc9, "Susu kotak 600 siswa, 12 hari sekolah", 7_200, 4_000);
		seedClaimItem("CLI0023", clm10, bgc10, "Penyuluhan gizi bersama puskesmas", 1, 6_500_000);
		seedPaymentInvoice("INV-MBG-2026-0002", clm10, LocalDate.of(2026, 8, 10), LocalDate.of(2026, 9, 9));

		Claim clm11 = claimRepository.save(Claim.builder()
				.id("CLM0011")
				.claimDate(LocalDate.of(2026, 8, 31))
				.totalClaim(0)
				.status("DITOLAK")
				.submittedAt(LocalDateTime.of(2026, 9, 25, 13, 0))
				.rejectedReason("Bukti belanja bahan makanan masih tidak lengkap setelah tiga kali pengajuan ulang")
				.description("Klaim MBG Agustus 2026")
				.rejectionCount(4)
				.anggaran(ang3)
				.build());
		seedClaimItem("CLI0024", clm11, bgc8, "Paket makan siang 600 siswa, 20 hari sekolah", 12_000, 10_000);
		seedClaimItem("CLI0025", clm11, bgc11, "Operasional dapur 10 hari", 10, 1_000_000);

		Claim clm12 = claimRepository.save(Claim.builder()
				.id("CLM0012")
				.claimDate(LocalDate.of(2026, 9, 30))
				.totalClaim(0)
				.status("DIVERIFIKASI")
				.submittedAt(LocalDateTime.of(2026, 10, 2, 8, 45))
				.description("Klaim MBG September 2026")
				.rejectionCount(0)
				.anggaran(ang3)
				.build());
		seedClaimItem("CLI0026", clm12, bgc8, "Paket makan siang 600 siswa, 21 hari sekolah", 12_600, 10_000);
		seedClaimItem("CLI0027", clm12, bgc9, "Susu kotak 600 siswa, 21 hari sekolah", 12_600, 4_000);
		seedClaimItem("CLI0028", clm12, bgc11, "Operasional dapur 21 hari", 21, 950_000);

		Claim clm13 = claimRepository.save(Claim.builder()
				.id("CLM0013")
				.claimDate(LocalDate.of(2026, 10, 10))
				.totalClaim(0)
				.status("DIBATALKAN")
				.submittedAt(LocalDateTime.of(2026, 10, 11, 10, 0))
				.description("Klaim MBG minggu pertama Oktober 2026, batal karena salah periode")
				.rejectionCount(0)
				.anggaran(ang3)
				.build());
		seedClaimItem("CLI0029", clm13, bgc8, "Paket makan siang 600 siswa, 5 hari sekolah", 3_000, 10_000);

		claimRepository.save(Claim.builder()
				.id("CLM0014")
				.claimDate(LocalDate.of(2026, 10, 22))
				.totalClaim(0)
				.status("DRAFT")
				.description("Klaim MBG Oktober 2026, item belum diisi")
				.rejectionCount(0)
				.anggaran(ang3)
				.build());

		seedPaymentInvoice("INV-MBG-2026-0004", clm2, LocalDate.of(2026, 9, 7), LocalDate.of(2026, 10, 7));
	}

	private Anggaran seedAnggaran(String id, Sekolah sekolah, LocalDate startPeriod, LocalDate endPeriod, int totalAnggaran, String status, String description) {
		return anggaranRepository.save(Anggaran.builder()
				.id(id)
				.startPeriod(startPeriod)
				.endPeriod(endPeriod)
				.totalAnggaran(totalAnggaran)
				.status(status)
				.description(description)
				.sekolah(sekolah)
				.build());
	}

	private BudgetComponent seedBudgetComponent(String id, Anggaran anggaran, String componentName, int allocatedAmount, int maxRate, String rateBasis, String description) {
		return budgetComponentRepository.save(BudgetComponent.builder()
				.id(id)
				.componentName(componentName)
				.allocatedAmount(allocatedAmount)
				.maxRate(maxRate)
				.rateBasis(rateBasis)
				.description(description)
				.anggaran(anggaran)
				.build());
	}

	private void seedClaimItem(String id, Claim claim, BudgetComponent budgetComponent, String description, int quantity, int unitPrice) {
		ClaimItem claimItem = claimItemRepository.save(ClaimItem.builder()
				.id(id)
				.description(description)
				.quantity(quantity)
				.unitPrice(unitPrice)
				.amount(quantity * unitPrice)
				.claim(claim)
				.budgetComponent(budgetComponent)
				.build());

		claim.getClaimItems().add(claimItem);
		claim.setTotalClaim(claim.getTotalClaim() + claimItem.getAmount());
	}

	private void seedPaymentInvoice(String invoiceNumber, Claim claim, LocalDate invoiceDate, LocalDate dueDate) {
		paymentInvoiceRepository.save(PaymentInvoice.builder()
				.invoiceNumber(invoiceNumber)
				.invoiceDate(invoiceDate)
				.dueDate(dueDate)
				.totalAmount(claim.getTotalClaim())
				.status("BELUM_DIBAYAR")
				.claim(claim)
				.build());
	}

}
