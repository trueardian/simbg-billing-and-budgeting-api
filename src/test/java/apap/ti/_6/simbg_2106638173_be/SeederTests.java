package apap.ti._6.simbg_2106638173_be;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import apap.ti._6.simbg_2106638173_be.models.InvoicePayment;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.BudgetComponentRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.repositories.DendaInsidenRepository;
import apap.ti._6.simbg_2106638173_be.repositories.InvoicePaymentRepository;
import apap.ti._6.simbg_2106638173_be.repositories.PaymentInvoiceRepository;
import apap.ti._6.simbg_2106638173_be.utils.Seeder;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-seeder;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=test-only-simbg5-signing-secret-32-bytes"
})
@Transactional
class SeederTests {

	private static final LocalDate TODAY = LocalDate.of(2026, 11, 25);

	@Autowired
	private Seeder seeder;

	@Autowired
	private AnggaranRepository anggaranRepository;

	@Autowired
	private BudgetComponentRepository budgetComponentRepository;

	@Autowired
	private ClaimRepository claimRepository;

	@Autowired
	private ClaimItemRepository claimItemRepository;

	@Autowired
	private PaymentInvoiceRepository paymentInvoiceRepository;

	@Autowired
	private InvoicePaymentRepository invoicePaymentRepository;

	@Autowired
	private DendaInsidenRepository dendaInsidenRepository;

	@Test
	void seedsEveryEntity() {
		assertEquals(7, anggaranRepository.count());
		assertEquals(19, budgetComponentRepository.count());
		assertEquals(17, claimRepository.count());
		assertEquals(39, claimItemRepository.count());
		assertEquals(6, paymentInvoiceRepository.count());
		assertEquals(6, invoicePaymentRepository.count());
		assertEquals(4, dendaInsidenRepository.count());
	}

	@Test
	void secondRunDoesNotDuplicateData() throws Exception {
		seeder.run();

		seedsEveryEntity();
	}

	@Test
	void seedsEveryStatus() {
		List<Claim> claims = claimRepository.findAll();
		assertEquals(Set.of("DRAFT", "DIAJUKAN", "DISETUJUI", "DITOLAK", "DIBATALKAN"),
				claims.stream().map(Claim::getStatus).collect(Collectors.toSet()));
		assertTrue(claims.stream().anyMatch(Claim::isFinallyRejected));
		assertTrue(claims.stream().anyMatch(claim -> claim.getStatus().equals("DITOLAK") && !claim.isFinallyRejected()));
		assertTrue(claims.stream().anyMatch(claim -> claim.getStatus().equals("DIAJUKAN") && claim.getRejectionCount() > 0));
		assertTrue(claims.stream().anyMatch(claim -> claim.getStatus().equals("DIBATALKAN") && claim.getSubmittedAt() == null));
		assertTrue(claims.stream().anyMatch(claim -> claim.getStatus().equals("DIBATALKAN") && claim.getSubmittedAt() != null));

		assertEquals(Set.of("BELUM_DIBAYAR", "DIBAYAR_SEBAGIAN", "LUNAS"),
				paymentInvoiceRepository.findAll().stream().map(PaymentInvoice::calculateStatus).collect(Collectors.toSet()));
		assertEquals(Set.of("DITETAPKAN", "LUNAS", "DIBATALKAN"),
				dendaInsidenRepository.findAll().stream().map(DendaInsiden::getStatus).collect(Collectors.toSet()));
	}

	@Test
	void anggaranAndComponentsFollowTheAllocationRules() {
		for (Anggaran anggaran : anggaranRepository.findAll()) {
			assertFalse(anggaran.getEndPeriod().isBefore(anggaran.getStartPeriod()), anggaran.getId());
			long totalAllocated = anggaran.getBudgetComponents().stream().mapToLong(BudgetComponent::getAllocatedAmount).sum();
			assertTrue(totalAllocated <= anggaran.getTotalAnggaran(), anggaran.getId());
		}
		for (BudgetComponent budgetComponent : budgetComponentRepository.findAll()) {
			assertTrue(budgetComponent.calculateUsedAmount() <= budgetComponent.getAllocatedAmount(), budgetComponent.getId());
		}
	}

	@Test
	void claimsFollowTheClaimRules() {
		for (Claim claim : claimRepository.findAll()) {
			String id = claim.getId();
			Anggaran anggaran = claim.getAnggaran();
			assertEquals("AKTIF", anggaran.getStatus(), id);
			assertFalse(claim.getClaimDate().isBefore(anggaran.getStartPeriod()), id);
			assertFalse(claim.getClaimDate().isAfter(anggaran.getEndPeriod()), id);
			assertEquals(claim.getClaimItems().stream().mapToLong(ClaimItem::getAmount).sum(), claim.getTotalClaim(), id);
			assertTrue(claim.getRejectionCount() <= Claim.MAX_REJECTIONS, id);

			for (ClaimItem claimItem : claim.getClaimItems()) {
				BudgetComponent budgetComponent = claimItem.getBudgetComponent();
				assertEquals(anggaran.getId(), budgetComponent.getAnggaran().getId(), claimItem.getId());
				assertTrue(claimItem.getUnitPrice() <= budgetComponent.getMaxRate(), claimItem.getId());
				assertEquals(claimItem.getQuantity() * claimItem.getUnitPrice(), claimItem.getAmount(), claimItem.getId());
			}

			if (claim.getSubmittedAt() == null) {
				assertNull(claim.getSubmittedBy(), id);
				assertEquals(0, claim.getRejectionCount(), id);
				assertTrue(claim.getStatus().equals("DRAFT") || claim.getStatus().equals("DIBATALKAN"), id);
			} else {
				assertNotNull(claim.getSubmittedBy(), id);
				assertFalse(claim.getClaimItems().isEmpty(), id);
				assertFalse(claim.getSubmittedAt().toLocalDate().isBefore(claim.getClaimDate()), id);
			}

			if (claim.getStatus().equals("DISETUJUI")) {
				assertNotNull(claim.getApprovedBy(), id);
				assertTrue(claim.getApprovedAt().isAfter(claim.getSubmittedAt()), id);
			} else {
				assertNull(claim.getApprovedBy(), id);
				assertNull(claim.getApprovedAt(), id);
			}

			if (claim.getStatus().equals("DITOLAK")) {
				assertNotNull(claim.getRejectedBy(), id);
				assertFalse(claim.getRejectedReason().isBlank(), id);
				assertTrue(claim.getRejectionCount() >= 1, id);
			} else {
				assertNull(claim.getRejectedBy(), id);
				assertNull(claim.getRejectedReason(), id);
			}
		}
	}

	@Test
	void invoicesAndPaymentsFollowTheInvoiceRules() {
		for (PaymentInvoice paymentInvoice : paymentInvoiceRepository.findAll()) {
			String invoiceNumber = paymentInvoice.getInvoiceNumber();
			Claim claim = paymentInvoice.getClaim();
			assertEquals("DISETUJUI", claim.getStatus(), invoiceNumber);
			assertEquals(claim.getTotalClaim(), paymentInvoice.getTotalAmount(), invoiceNumber);
			assertTrue(paymentInvoice.getDueDate().isAfter(paymentInvoice.getInvoiceDate()), invoiceNumber);
			assertFalse(paymentInvoice.getInvoiceDate().isBefore(claim.getApprovedAt().toLocalDate()), invoiceNumber);
			assertTrue(invoiceNumber.startsWith("INV-MBG-" + paymentInvoice.getInvoiceDate().getYear() + "-"), invoiceNumber);
			assertTrue(paymentInvoice.calculatePaidAmount() <= paymentInvoice.getTotalAmount(), invoiceNumber);

			for (InvoicePayment invoicePayment : paymentInvoice.getPayments()) {
				assertFalse(invoicePayment.getPaymentDate().isBefore(paymentInvoice.getInvoiceDate()), invoicePayment.getId());
				assertFalse(invoicePayment.getPaymentDate().isAfter(TODAY), invoicePayment.getId());
			}
		}
	}

}
