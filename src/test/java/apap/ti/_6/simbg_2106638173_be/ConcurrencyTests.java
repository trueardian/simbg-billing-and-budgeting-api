package apap.ti._6.simbg_2106638173_be;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.CreateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimStatusRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.UpdateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.BuktiPengeluaranNotEditableException;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.services.BuktiPengeluaranService;
import apap.ti._6.simbg_2106638173_be.services.PesananApiService;
import java.nio.charset.StandardCharsets;
import org.springframework.mock.web.MockMultipartFile;
import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.CreateDendaInsidenRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.invoicepayment.CreateInvoicePaymentRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InvalidClaimStatusTransitionException;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.PaymentExceedsRemainingAmountException;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.repositories.DendaInsidenRepository;
import apap.ti._6.simbg_2106638173_be.services.AnggaranService;
import apap.ti._6.simbg_2106638173_be.services.ClaimItemService;
import apap.ti._6.simbg_2106638173_be.services.ClaimService;
import apap.ti._6.simbg_2106638173_be.services.DendaInsidenService;
import apap.ti._6.simbg_2106638173_be.services.LaporanInsidenApiService;
import apap.ti._6.simbg_2106638173_be.services.InvoicePaymentService;
import apap.ti._6.simbg_2106638173_be.services.PaymentInvoiceService;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.services.SekolahApiService;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-concurrency;MODE=PostgreSQL;LOCK_TIMEOUT=10000",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=test-only-simbg5-signing-secret-32-bytes"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ConcurrencyTests {

	private final ExecutorService executor = Executors.newFixedThreadPool(2);

	@MockitoBean
	private SekolahApiService sekolahApiService;

	@MockitoBean
	private LaporanInsidenApiService laporanInsidenApiService;

	@MockitoBean
	private PesananApiService pesananApiService;

	@BeforeEach
	void stubSimbg2() {
		when(sekolahApiService.findById(anyString())).thenReturn(SekolahResponse.builder()
				.namaSekolah("SD Negeri 01 Depok")
				.build());
	}

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private AnggaranService anggaranService;

	@Autowired
	private ClaimService claimService;

	@Autowired
	private ClaimItemService claimItemService;

	@Autowired
	private PaymentInvoiceService paymentInvoiceService;

	@Autowired
	private InvoicePaymentService invoicePaymentService;

	@Autowired
	private DendaInsidenService dendaInsidenService;

	@Autowired
	private DendaInsidenRepository dendaInsidenRepository;

	@Autowired
	private BuktiPengeluaranService buktiPengeluaranService;

	@Autowired
	private ClaimItemRepository claimItemRepository;

	@AfterEach
	void shutDownExecutor() {
		executor.shutdownNow();
	}

	@Test
	void aClaimGetsOnlyOneDecision() throws Exception {
		Throwable failure = failureOfSecond(
				() -> claimService.updateStatus("CLM0003", status("DISETUJUI"), "USR0001", null),
				() -> claimService.updateStatus("CLM0003", status("DITOLAK"), "USR0003", null));

		assertInstanceOf(InvalidClaimStatusTransitionException.class, failure);
		assertEquals("DISETUJUI", find("CLM0003").status());
		assertEquals(0, find("CLM0003").rejectionCount());
	}

	@Test
	void aRejectionIsCountedOnce() throws Exception {
		Throwable failure = failureOfSecond(
				() -> claimService.updateStatus("CLM0003", status("DITOLAK"), "USR0001", null),
				() -> claimService.updateStatus("CLM0003", status("DITOLAK"), "USR0003", null));

		assertInstanceOf(InvalidClaimStatusTransitionException.class, failure);
		assertEquals(1, find("CLM0003").rejectionCount());
	}

	@Test
	void anItemCannotBeAddedAfterAConcurrentApproval() throws Exception {
		Throwable failure = failureOfSecond(
				() -> claimService.updateStatus("CLM0004", status("DISETUJUI"), "USR0003", null),
				() -> claimItemService.create("CLM0004", item(), null));

		assertInstanceOf(apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimNotEditableException.class, failure);
		assertEquals(57_000_000L, find("CLM0004").totalClaim());
	}

	@Test
	void aClaimCannotBeEditedAfterAConcurrentApproval() throws Exception {
		UpdateClaimRequest update = new UpdateClaimRequest();
		update.setClaimDate(LocalDate.of(2026, 10, 21));

		Throwable failure = failureOfSecond(
				() -> claimService.updateStatus("CLM0004", status("DISETUJUI"), "USR0003", null),
				() -> claimService.update("CLM0004", update, null));

		assertInstanceOf(ClaimNotEditableException.class, failure);
		assertEquals("DISETUJUI", find("CLM0004").status());
	}

	@Test
	void concurrentItemsAreBothCountedInTheTotal() throws Exception {
		CountDownLatch firstSaved = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);
		Future<?> first = hold(() -> claimItemService.create("CLM0004", item(), null), firstSaved, releaseFirst);
		firstSaved.await();
		Future<?> second = executor.submit(() -> claimItemService.create("CLM0004", item(), null));

		assertBlocked(second);
		releaseFirst.countDown();
		first.get();
		second.get();

		assertEquals(57_007_000L, find("CLM0004").totalClaim());
	}

	@Test
	void concurrentPaymentsCannotExceedTheTotalAmount() throws Exception {
		Throwable failure = failureOfSecond(
				() -> invoicePaymentService.create("INV-MBG-2026-0004", payment("TRF-1"), "USR0001"),
				() -> invoicePaymentService.create("INV-MBG-2026-0004", payment("TRF-2"), "USR0003"));

		assertInstanceOf(PaymentExceedsRemainingAmountException.class, failure);
		transactionTemplate.executeWithoutResult(transaction -> assertEquals(350_000_000L,
				paymentInvoiceService.findByInvoiceNumber("INV-MBG-2026-0004", null).calculatePaidAmount()));
	}

	@Test
	void concurrentAnggaranNeverOverwriteEachOther() throws Exception {
		Throwable failure = failureOfSecond(
				() -> anggaranService.create(anggaran("SKL0101")),
				() -> anggaranService.create(anggaran("SKL0102")));

		assertInstanceOf(DataIntegrityViolationException.class, failure);
		assertEquals("SKL0101", anggaranService.findById("ANG0008").getSekolahId());
		assertEquals(8, anggaranService.findAll().size());
	}

	@Test
	void concurrentClaimsNeverOverwriteEachOther() throws Exception {
		Throwable failure = failureOfSecond(
				() -> claimService.create(claim("ANG0001", "BGC0002"), "USR0001", "DPR0001"),
				() -> claimService.create(claim("ANG0002", "BGC0006"), "USR0001", "DPR0002"));

		assertInstanceOf(DataIntegrityViolationException.class, failure);
		assertEquals("DPR0001", find("CLM0018").dapurId());
	}

	@Test
	void aLaporanGetsOnlyOneDendaEvenWhenRequestsArriveTogether() throws Exception {
		when(laporanInsidenApiService.findById("INS0002")).thenReturn(LaporanInsidenResponse.builder()
				.id("INS0002")
				.sekolahId("SKL0002")
				.status("DITINJAU")
				.build());

		Throwable failure = failureOfSecond(
				() -> dendaInsidenService.create(denda("INS0002"), "USR0001"),
				() -> dendaInsidenService.create(denda("INS0002"), "USR0003"));

		assertInstanceOf(DataIntegrityViolationException.class, failure);
		assertEquals(5, dendaInsidenRepository.count());
		assertEquals("USR0001", dendaInsidenRepository.findByLaporanInsidenId("INS0002").orElseThrow().getDitetapkanOleh());
	}

	@Test
	void aPesananIsClaimedOnceEvenWhenClaimsOnDifferentAnggaranArriveTogether() throws Exception {
		when(pesananApiService.findById("PO0006")).thenReturn(PesananResponse.builder()
				.id("PO0006")
				.dapurId("DPR0001")
				.status("SELESAI")
				.totalNilaiDiterima(7_000_000L)
				.build());
		String otherClaimId = transactionTemplate.execute(transaction ->
				claimService.create(claim("ANG0007", "BGC0017"), "USR0001", "DPR0001").getId());

		Throwable failure = failureOfSecond(
				() -> claimItemService.create("CLM0004", pesananItem("BGC0005"), null),
				() -> claimItemService.update(otherClaimId, "CLI0040", pesananUpdate("BGC0018"), null));

		assertInstanceOf(DataIntegrityViolationException.class, failure);
		transactionTemplate.executeWithoutResult(transaction ->
				assertEquals("CLI0041", claimItemRepository.findByActivePesananId("PO0006").orElseThrow().getId()));
	}

	@Test
	void aProofCannotBeUploadedAfterAConcurrentApproval() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "nota.pdf", "application/pdf", "%PDF-1.4".getBytes(StandardCharsets.US_ASCII));

		Throwable failure = failureOfSecond(
				() -> claimService.updateStatus("CLM0004", status("DISETUJUI"), "USR0003", null),
				() -> buktiPengeluaranService.create("CLM0004", "CLI0011", file, "USR0004", null));

		assertInstanceOf(BuktiPengeluaranNotEditableException.class, failure);
		transactionTemplate.executeWithoutResult(transaction ->
				assertEquals(0, buktiPengeluaranService.findAll("CLM0004", "CLI0011", null).size()));
	}

	@Test
	void concurrentProofsOnDifferentClaimsGetDifferentIds() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "nota.pdf", "application/pdf", "%PDF-1.4".getBytes(StandardCharsets.US_ASCII));
		CountDownLatch firstSaved = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);
		Future<?> first = hold(() -> buktiPengeluaranService.create("CLM0004", "CLI0011", file, "USR0004", null), firstSaved, releaseFirst);
		firstSaved.await();
		Future<?> second = executor.submit(() -> buktiPengeluaranService.create("CLM0017", "CLI0038", file, "USR0001", null));

		assertBlocked(second);
		releaseFirst.countDown();
		first.get();
		second.get();

		transactionTemplate.executeWithoutResult(transaction -> {
			assertEquals(List.of("BPE0007"), buktiPengeluaranService.findAll("CLM0004", "CLI0011", null).stream().map(BuktiPengeluaran::getId).toList());
			assertEquals(List.of("BPE0008"), buktiPengeluaranService.findAll("CLM0017", "CLI0038", null).stream().map(BuktiPengeluaran::getId).toList());
		});
	}

	private Throwable failureOfSecond(Runnable firstAction, Runnable secondAction) throws Exception {
		CountDownLatch firstSaved = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);
		Future<?> first = hold(firstAction, firstSaved, releaseFirst);
		firstSaved.await();
		Future<?> second = executor.submit(secondAction);

		assertBlocked(second);
		releaseFirst.countDown();
		first.get();
		return assertThrows(ExecutionException.class, second::get).getCause();
	}

	void assertBlocked(Future<?> future) throws Exception {
		assertThrows(TimeoutException.class, () -> future.get(500, TimeUnit.MILLISECONDS));
	}

	Future<?> hold(Runnable action, CountDownLatch saved, CountDownLatch release) {
		return executor.submit(() -> transactionTemplate.executeWithoutResult(transaction -> {
			action.run();
			transaction.flush();
			saved.countDown();
			try {
				release.await();
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		}));
	}

	private ClaimSnapshot find(String id) {
		return transactionTemplate.execute(transaction -> {
			Claim claim = claimService.findById(id, null);
			return new ClaimSnapshot(claim.getStatus(), claim.getRejectionCount(), claim.getTotalClaim(), claim.getDapurId());
		});
	}

	private record ClaimSnapshot(String status, int rejectionCount, long totalClaim, String dapurId) {
	}

	private static UpdateClaimStatusRequest status(String status) {
		UpdateClaimStatusRequest request = new UpdateClaimStatusRequest();
		request.setStatus(status);
		request.setRejectedReason("Alasan test");
		return request;
	}

	private static CreateClaimItemRequest item() {
		CreateClaimItemRequest request = new CreateClaimItemRequest();
		request.setBudgetComponentId("BGC0002");
		request.setDescription("Pisang ambon tambahan");
		request.setQuantity(1);
		request.setUnitPrice(3_500L);
		return request;
	}

	private static CreateClaimItemRequest pesananItem(String componentId) {
		CreateClaimItemRequest request = new CreateClaimItemRequest();
		request.setBudgetComponentId(componentId);
		request.setDescription("Pembelian beras");
		request.setQuantity(1);
		request.setUnitPrice(3_000_000L);
		request.setPesananId("PO0006");
		return request;
	}

	private static UpdateClaimItemRequest pesananUpdate(String componentId) {
		UpdateClaimItemRequest request = new UpdateClaimItemRequest();
		request.setBudgetComponentId(componentId);
		request.setDescription("Pembelian beras");
		request.setQuantity(1);
		request.setUnitPrice(3_000_000L);
		request.setPesananId("PO0006");
		return request;
	}

	private static CreateInvoicePaymentRequest payment(String referenceNumber) {
		CreateInvoicePaymentRequest request = new CreateInvoicePaymentRequest();
		request.setAmount(100_000_000L);
		request.setPaymentDate(LocalDate.of(2026, 11, 25));
		request.setReferenceNumber(referenceNumber);
		return request;
	}

	private static CreateDendaInsidenRequest denda(String laporanInsidenId) {
		CreateDendaInsidenRequest request = new CreateDendaInsidenRequest();
		request.setLaporanInsidenId(laporanInsidenId);
		request.setJenisDenda("Keracunan Makanan");
		request.setNominal(7_500_000L);
		request.setAlasanPenetapan("12 siswa dirawat setelah makan siang");
		return request;
	}

	private static CreateAnggaranRequest anggaran(String sekolahId) {
		CreateAnggaranRequest request = new CreateAnggaranRequest();
		request.setSekolahId(sekolahId);
		request.setStartPeriod(LocalDate.of(2027, 7, 1));
		request.setEndPeriod(LocalDate.of(2027, 12, 31));
		request.setTotalAnggaran(1_000_000L);
		request.setStatus("AKTIF");
		return request;
	}

	private static CreateClaimRequest claim(String anggaranId, String componentId) {
		CreateClaimRequest request = new CreateClaimRequest();
		request.setAnggaranId(anggaranId);
		request.setClaimDate(LocalDate.of(2026, 11, 1));
		CreateClaimItemRequest item = item();
		item.setBudgetComponentId(componentId);
		request.setClaimItems(List.of(item));
		return request;
	}

}
