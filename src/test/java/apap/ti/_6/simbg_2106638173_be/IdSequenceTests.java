package apap.ti._6.simbg_2106638173_be;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.paymentinvoice.CreatePaymentInvoiceRequest;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.repositories.PaymentInvoiceRepository;
import apap.ti._6.simbg_2106638173_be.services.AnggaranService;
import apap.ti._6.simbg_2106638173_be.services.PaymentInvoiceService;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.services.SekolahApiService;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-id-sequence;MODE=PostgreSQL;LOCK_TIMEOUT=10000",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=test-only-simbg5-signing-secret-32-bytes"
})
@Transactional
class IdSequenceTests {

	@MockitoBean
	private SekolahApiService sekolahApiService;

	@BeforeEach
	void stubSimbg2() {
		when(sekolahApiService.findById(anyString())).thenReturn(SekolahResponse.builder()
				.namaSekolah("SD Negeri 01 Depok")
				.build());
	}

	@Autowired
	private AnggaranService anggaranService;

	@Autowired
	private PaymentInvoiceService paymentInvoiceService;

	@Autowired
	private AnggaranRepository anggaranRepository;

	@Autowired
	private ClaimRepository claimRepository;

	@Autowired
	private PaymentInvoiceRepository paymentInvoiceRepository;

	@Test
	void idsKeepIncreasingAfter9999() {
		saveAnggaran("ANG9999");
		saveAnggaran("ANG10000");
		CreateAnggaranRequest request = new CreateAnggaranRequest();
		request.setSekolahId("SKL0002");
		request.setStartPeriod(LocalDate.of(2027, 7, 1));
		request.setEndPeriod(LocalDate.of(2027, 12, 31));
		request.setTotalAnggaran(2_000L);
		request.setStatus("AKTIF");

		assertEquals("ANG10001", anggaranService.create(request).getId());
		assertEquals("SKL0001", anggaranService.findById("ANG10000").getSekolahId());
	}

	@Test
	void invoiceNumbersKeepIncreasingAfter9999PerYear() {
		saveInvoice("INV-MBG-2027-9999", "CLM0003");
		saveInvoice("INV-MBG-2027-10000", "CLM0004");
		CreatePaymentInvoiceRequest request = new CreatePaymentInvoiceRequest();
		request.setClaimId("CLM0007");
		request.setInvoiceDate(LocalDate.of(2027, 1, 5));
		request.setDueDate(LocalDate.of(2027, 2, 5));

		assertEquals("INV-MBG-2027-10001", paymentInvoiceService.create(request).getInvoiceNumber());
	}

	private void saveAnggaran(String id) {
		anggaranRepository.save(Anggaran.builder()
				.id(id)
				.startPeriod(LocalDate.of(2027, 1, 1))
				.endPeriod(LocalDate.of(2027, 6, 30))
				.totalAnggaran(1_000L)
				.status("AKTIF")
				.sekolahId("SKL0001")
				.build());
	}

	private void saveInvoice(String invoiceNumber, String claimId) {
		paymentInvoiceRepository.save(PaymentInvoice.builder()
				.invoiceNumber(invoiceNumber)
				.invoiceDate(LocalDate.of(2027, 1, 1))
				.dueDate(LocalDate.of(2027, 2, 1))
				.totalAmount(1_000L)
				.claim(claimRepository.findById(claimId).orElseThrow())
				.build());
	}

}
