package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-invoice-payment;MODE=PostgreSQL;LOCK_TIMEOUT=10000",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=test-only-simbg5-signing-secret-32-bytes"
})
@AutoConfigureMockMvc
@Transactional
class InvoicePaymentTests {

	private static final String ACTOR_ID = "66666666-6666-4666-8666-666666666666";

	@Autowired
	private MockMvc mvc;

	@Test
	void paymentsMoveTheInvoiceFromUnpaidToPaid() throws Exception {
		pay("INV-MBG-2026-0006", 1_000_000L, "TRF-1")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("DIBAYAR_SEBAGIAN"))
				.andExpect(jsonPath("$.data.paidAmount").value(1_000_000))
				.andExpect(jsonPath("$.data.payments").value(hasSize(1)))
				.andExpect(jsonPath("$.data.payments[0].id").value("PAY0007"))
				.andExpect(jsonPath("$.data.payments[0].paymentDate").value("2026-11-25"))
				.andExpect(jsonPath("$.data.payments[0].referenceNumber").value("TRF-1"))
				.andExpect(jsonPath("$.data.payments[0].recordedBy").value(ACTOR_ID));

		pay("INV-MBG-2026-0006", 196_350_000L - 1_000_000L, "TRF-2")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("LUNAS"))
				.andExpect(jsonPath("$.data.remainingAmount").value(0));

		pay("INV-MBG-2026-0006", 1L, "TRF-3")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invoice sudah LUNAS: INV-MBG-2026-0006"));
	}

	@Test
	void paymentCannotExceedTheRemainingAmount() throws Exception {
		pay("INV-MBG-2026-0004", 108_000_001L, "TRF-1")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Nominal pembayaran melebihi sisa tagihan: 108000000"));
	}

	@Test
	void paymentMustBePositive() throws Exception {
		for (long amount : new long[] { 0L, -1L }) {
			pay("INV-MBG-2026-0006", amount, "TRF-1")
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message").value("Nominal pembayaran harus lebih dari 0"));
		}
	}

	@Test
	void paymentRequiresEveryField() throws Exception {
		mvc.perform(as(post("/invoice/INV-MBG-2026-0006/payment"), "ADMIN", null).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message")
						.value("Nominal pembayaran wajib diisi, Nomor referensi wajib diisi, Tanggal pembayaran wajib diisi"));
	}

	@Test
	void referenceNumberCannotBeRecordedTwice() throws Exception {
		pay("INV-MBG-2026-0006", 1_000L, "TRF-BNI-20260820-001")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Nomor referensi sudah pernah dicatat: TRF-BNI-20260820-001"));
	}

	@Test
	void unknownInvoiceIsNotFound() throws Exception {
		pay("INV-MBG-2026-0099", 1_000L, "TRF-1")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Invoice tidak ditemukan: INV-MBG-2026-0099"));
	}

	@Test
	void invoiceDetailShowsTheClaimBehindIt() throws Exception {
		mvc.perform(as(get("/invoice/INV-MBG-2026-0001"), "ADMIN", null))
				.andExpect(jsonPath("$.data.claimId").value("CLM0001"))
				.andExpect(jsonPath("$.data.claimDate").value("2026-07-31"))
				.andExpect(jsonPath("$.data.claimStatus").value("DISETUJUI"))
				.andExpect(jsonPath("$.data.claimSubmittedBy").value("USR0004"))
				.andExpect(jsonPath("$.data.claimApprovedBy").value("USR0003"))
				.andExpect(jsonPath("$.data.claimApprovedAt").value("2026-08-05T14:00:00.000000"))
				.andExpect(jsonPath("$.data.anggaranId").value("ANG0001"));
	}

	private ResultActions pay(String invoiceNumber, long amount, String referenceNumber) throws Exception {
		return mvc.perform(as(post("/invoice/" + invoiceNumber + "/payment"), "KOORDINATOR_BGN", null).content("""
				{"amount":%d,"paymentDate":"2026-11-25","referenceNumber":"%s"}
				""".formatted(amount, referenceNumber)));
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String role, String dapurId) {
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.subject(ACTOR_ID)
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", role);
		if (dapurId != null) {
			claims.claim("dapurId", dapurId);
		}
		SecretKeySpec key = new SecretKeySpec("test-only-simbg5-signing-secret-32-bytes".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String jwt = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).contentType(MediaType.APPLICATION_JSON);
	}

}
