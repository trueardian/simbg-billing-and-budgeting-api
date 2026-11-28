package apap.ti._6.simbg_2106638173_be.utils;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaranIsi;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import apap.ti._6.simbg_2106638173_be.models.InvoicePayment;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(name = "app.demo.seed-enabled", havingValue = "true")
@Order(0)
public class DemoSeeder implements CommandLineRunner {

	private static final String FIXTURE_PATH = "demo/simbg5.json";

	private final ObjectMapper objectMapper;
	private final EntityManager entityManager;

	public DemoSeeder(ObjectMapper objectMapper, EntityManager entityManager) {
		this.objectMapper = objectMapper;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional
	public void run(String... args) {
		DemoData data;
		try (InputStream input = new ClassPathResource(FIXTURE_PATH).getInputStream()) {
			data = objectMapper.readValue(input, DemoFixture.class).data();
		} catch (IOException exception) {
			throw new IllegalStateException("Gagal membaca fixture seed demo " + FIXTURE_PATH, exception);
		}

		for (AnggaranRow row : data.anggaran()) {
			insertOrVerify(Anggaran.class, row.id(), Anggaran.builder()
					.id(row.id())
					.sekolahId(row.sekolahId())
					.startPeriod(row.startPeriod())
					.endPeriod(row.endPeriod())
					.totalAnggaran(row.totalAnggaran())
					.status(row.status())
					.description(row.description())
					.build());
		}

		for (BudgetComponentRow row : data.budgetComponent()) {
			insertOrVerify(BudgetComponent.class, row.id(), BudgetComponent.builder()
					.id(row.id())
					.anggaran(entityManager.getReference(Anggaran.class, row.anggaranId()))
					.bahanBakuId(row.bahanBakuId())
					.componentName(row.componentName())
					.allocatedAmount(row.allocatedAmount())
					.maxRate(row.maxRate())
					.rateBasis(row.rateBasis())
					.description(row.description())
					.build());
		}

		for (ClaimRow row : data.claim()) {
			insertOrVerify(Claim.class, row.id(), Claim.builder()
					.id(row.id())
					.anggaran(entityManager.getReference(Anggaran.class, row.anggaranId()))
					.dapurId(row.dapurId())
					.claimDate(row.claimDate())
					.totalClaim(row.totalClaim())
					.status(row.status())
					.submittedAt(row.submittedAt())
					.submittedBy(row.submittedBy())
					.approvedAt(row.approvedAt())
					.approvedBy(row.approvedBy())
					.rejectionCount(row.rejectionCount())
					.description(row.description())
					.build());
		}

		for (ClaimItemRow row : data.claimItem()) {
			insertOrVerify(ClaimItem.class, row.id(), ClaimItem.builder()
					.id(row.id())
					.claim(entityManager.getReference(Claim.class, row.claimId()))
					.budgetComponent(entityManager.getReference(BudgetComponent.class, row.budgetComponentId()))
					.description(row.description())
					.quantity(row.quantity())
					.unitPrice(row.unitPrice())
					.amount(row.amount())
					.pesananId(row.pesananId())
					.activePesananId(row.activePesananId())
					.build());
		}

		for (BuktiPengeluaranRow row : data.buktiPengeluaran()) {
			ClaimItem claimItem = entityManager.getReference(ClaimItem.class, row.claimItemId());
			BuktiPengeluaran expected = BuktiPengeluaran.builder()
					.id(row.id())
					.claimItem(claimItem)
					.namaFile(row.namaFile())
					.tipeFile(row.tipeFile())
					.uploadedBy(row.uploadedBy())
					.createdAt(row.createdAt())
					.fileUrl(row.fileUrl())
					.build();
			BuktiPengeluaran existing = entityManager.find(BuktiPengeluaran.class, row.id());
			if (existing == null) {
				entityManager.persist(expected);
			} else if (!expected.equals(existing) || !row.claimItemId().equals(existing.getClaimItem().getId())) {
				throw new IllegalStateException("Konflik seed demo untuk ID " + row.id());
			}

			byte[] isi = Base64.getDecoder().decode(row.isiBase64());
			BuktiPengeluaranIsi existingIsi = entityManager.find(BuktiPengeluaranIsi.class, row.id());
			if (existingIsi == null) {
				entityManager.persist(BuktiPengeluaranIsi.builder()
						.buktiPengeluaran(existing == null ? expected : existing)
						.isi(isi)
						.build());
			} else if (!Arrays.equals(isi, existingIsi.getIsi())) {
				throw new IllegalStateException("Konflik seed demo untuk ID " + row.id() + " pada isi file");
			}
		}

		for (PaymentInvoiceRow row : data.paymentInvoice()) {
			insertOrVerify(PaymentInvoice.class, row.invoiceNumber(), PaymentInvoice.builder()
					.invoiceNumber(row.invoiceNumber())
					.claim(entityManager.getReference(Claim.class, row.claimId()))
					.invoiceDate(row.invoiceDate())
					.dueDate(row.dueDate())
					.totalAmount(row.totalAmount())
					.build());
		}

		for (InvoicePaymentRow row : data.invoicePayment()) {
			insertOrVerify(InvoicePayment.class, row.id(), InvoicePayment.builder()
					.id(row.id())
					.paymentInvoice(entityManager.getReference(PaymentInvoice.class, row.invoiceNumber()))
					.amount(row.amount())
					.paymentDate(row.paymentDate())
					.referenceNumber(row.referenceNumber())
					.recordedBy(row.recordedBy())
					.build());
		}

		for (DendaInsidenRow row : data.dendaInsiden()) {
			insertOrVerify(DendaInsiden.class, row.id(), DendaInsiden.builder()
					.id(row.id())
					.laporanInsidenId(row.laporanInsidenId())
					.sekolahId(row.sekolahId())
					.jenisDenda(row.jenisDenda())
					.nominal(row.nominal())
					.alasanPenetapan(row.alasanPenetapan())
					.status(row.status())
					.ditetapkanAt(row.ditetapkanAt())
					.ditetapkanOleh(row.ditetapkanOleh())
					.build());
		}
	}

	private <T> void insertOrVerify(Class<T> type, String id, T expected) {
		T existing = entityManager.find(type, id);
		if (existing == null) {
			entityManager.persist(expected);
		} else if (!expected.equals(existing)) {
			throw new IllegalStateException("Konflik seed demo untuk ID " + id);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record DemoFixture(DemoData data) {
	}

	private record DemoData(List<AnggaranRow> anggaran, List<BudgetComponentRow> budgetComponent,
			List<ClaimRow> claim, List<ClaimItemRow> claimItem, List<BuktiPengeluaranRow> buktiPengeluaran,
			List<PaymentInvoiceRow> paymentInvoice, List<InvoicePaymentRow> invoicePayment,
			List<DendaInsidenRow> dendaInsiden) {
	}

	@JsonIgnoreProperties("namaSekolah")
	private record AnggaranRow(String id, String sekolahId, LocalDate startPeriod, LocalDate endPeriod,
			long totalAnggaran, String status, String description) {
	}

	private record BudgetComponentRow(String id, String anggaranId, String bahanBakuId, String componentName,
			long allocatedAmount, long maxRate, String rateBasis, String description) {
	}

	private record ClaimRow(String id, String anggaranId, String dapurId, LocalDate claimDate, long totalClaim,
			String status, LocalDateTime submittedAt, String submittedBy, LocalDateTime approvedAt,
			String approvedBy, int rejectionCount, String description) {
	}

	private record ClaimItemRow(String id, String claimId, String budgetComponentId, String description,
			int quantity, long unitPrice, long amount, String pesananId, String activePesananId) {
	}

	private record BuktiPengeluaranRow(String id, String claimItemId, String namaFile, String tipeFile,
			String uploadedBy, LocalDateTime createdAt, String fileUrl, String isiBase64) {
	}

	private record PaymentInvoiceRow(String invoiceNumber, String claimId, LocalDate invoiceDate, LocalDate dueDate,
			long totalAmount) {
	}

	private record InvoicePaymentRow(String id, String invoiceNumber, long amount, LocalDate paymentDate,
			String referenceNumber, String recordedBy) {
	}

	private record DendaInsidenRow(String id, String laporanInsidenId, String sekolahId, String jenisDenda,
			long nominal, String alasanPenetapan, String status, LocalDateTime ditetapkanAt, String ditetapkanOleh) {
	}
}
