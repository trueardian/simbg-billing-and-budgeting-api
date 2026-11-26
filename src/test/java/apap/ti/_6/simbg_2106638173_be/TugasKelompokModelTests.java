package apap.ti._6.simbg_2106638173_be;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.services.SekolahApiService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-tk-model;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + TugasKelompokModelTests.JWT_SECRET
})
@AutoConfigureMockMvc
@Transactional
class TugasKelompokModelTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String SEEDED_KEPALA_SPPG_1 = "USR0004";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private SekolahApiService sekolahApiService;

	@BeforeEach
	void stubSimbg2() {
		when(sekolahApiService.findById(anyString())).thenReturn(SekolahResponse.builder()
				.namaSekolah("SD Negeri 01 Depok")
				.build());
	}

	@Test
	void anggaranStoresSekolahIdAndAmountsBeyondInteger() throws Exception {
		mvc.perform(as(post("/anggaran"), "ADMIN").content("""
				{"sekolahId":"SKL0099","startPeriod":"2027-07-01","endPeriod":"2028-06-30",
				 "totalAnggaran":5000000000,"status":"AKTIF"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.sekolahId").value("SKL0099"))
				.andExpect(jsonPath("$.data.totalAnggaran").value(5_000_000_000L))
				.andExpect(jsonPath("$.data.remainingAmount").value(5_000_000_000L));

		mvc.perform(as(post("/anggaran/ANG0008/komponen"), "ADMIN").content("""
				{"componentName":"Bahan Makanan","allocatedAmount":3000000000,"maxRate":12000,"rateBasis":"PER_PORSI"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.allocatedAmount").value(3_000_000_000L));
	}

	@Test
	void budgetComponentStoresBahanBakuId() throws Exception {
		mvc.perform(as(post("/anggaran/ANG0004/komponen"), "ADMIN").content("""
				{"componentName":"Beras","allocatedAmount":1000000,"maxRate":1000000,"rateBasis":"TOTAL","bahanBakuId":"BHN0001"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.bahanBakuId").value("BHN0001"));

		mvc.perform(as(put("/anggaran/ANG0001/komponen/BGC0005"), "ADMIN").content("""
				{"componentName":"Beras","allocatedAmount":40000000,"maxRate":15000000,"rateBasis":"TOTAL"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.bahanBakuId").doesNotExist());
	}

	@Test
	void claimItemStoresPesananId() throws Exception {
		mvc.perform(as(post("/claim/CLM0004/item"), "ADMIN").content("""
				{"budgetComponentId":"BGC0005","description":"Pembelian beras 500 kg","quantity":1,"unitPrice":6750000,"pesananId":"PO0006"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.pesananId").value("PO0006"))
				.andExpect(jsonPath("$.data.amount").value(6_750_000));

		mvc.perform(as(put("/claim/CLM0004/item/CLI0011"), "ADMIN").content("""
				{"budgetComponentId":"BGC0001","description":"Paket makan siang","quantity":6000,"unitPrice":9500,"pesananId":"PO0007"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.pesananId").value("PO0007"));
	}

	@Test
	void claimItemAmountThatOverflowsIsRejected() throws Exception {
		mvc.perform(as(post("/anggaran/ANG0004/komponen"), "ADMIN").content("""
				{"componentName":"Komponen tanpa batas tarif","allocatedAmount":1000,"maxRate":9223372036854775807,"rateBasis":"TOTAL"}
				"""))
				.andExpect(status().isCreated());
		mvc.perform(as(post("/claim"), "ADMIN").content("""
				{"anggaranId":"ANG0004","claimDate":"2026-11-01"}
				"""))
				.andExpect(status().isCreated());

		mvc.perform(as(post("/claim/CLM0018/item"), "ADMIN").content("""
				{"budgetComponentId":"BGC0020","description":"Item","quantity":2,"unitPrice":9223372036854775807}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Total claim item tidak boleh melebihi alokasi dana komponen anggaran"));
	}

	@Test
	void homeCountsEveryInvoiceForAdmin() throws Exception {
		mvc.perform(as(get("/home"), "ADMIN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.jumlahSekolah").value(6))
				.andExpect(jsonPath("$.data.totalAnggaran").value(5_270_000_000L))
				.andExpect(jsonPath("$.data.jumlahInvoice").value(6))
				.andExpect(jsonPath("$.data.totalNominalInvoice").value(990_250_000L));
	}

	@Test
	void homeCountsOnlyTheirOwnInvoicesForKepalaSppg() throws Exception {
		mvc.perform(as(get("/home"), "KEPALA_SPPG", SEEDED_KEPALA_SPPG_1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.jumlahInvoice").value(3))
				.andExpect(jsonPath("$.data.totalNominalInvoice").value(624_800_000L));
	}

	@Test
	void invoiceStatusFollowsThePayments() throws Exception {
		mvc.perform(as(get("/invoice/INV-MBG-2026-0001"), "ADMIN"))
				.andExpect(jsonPath("$.data.status").value("LUNAS"))
				.andExpect(jsonPath("$.data.paidAmount").value(104_000_000L))
				.andExpect(jsonPath("$.data.remainingAmount").value(0))
				.andExpect(jsonPath("$.data.payments[*].id").value(contains("PAY0001", "PAY0002")))
				.andExpect(jsonPath("$.data.payments[0].recordedBy").value("USR0003"));
		mvc.perform(as(get("/invoice/INV-MBG-2026-0004"), "ADMIN"))
				.andExpect(jsonPath("$.data.status").value("DIBAYAR_SEBAGIAN"))
				.andExpect(jsonPath("$.data.paidAmount").value(250_000_000L))
				.andExpect(jsonPath("$.data.remainingAmount").value(108_000_000L));
		mvc.perform(as(get("/invoice/INV-MBG-2026-0005"), "ADMIN"))
				.andExpect(jsonPath("$.data.status").value("BELUM_DIBAYAR"))
				.andExpect(jsonPath("$.data.paidAmount").value(0));
	}

	@Test
	void newInvoiceIsUnpaid() throws Exception {
		mvc.perform(as(post("/invoice"), "KOORDINATOR_BGN").content("""
				{"claimId":"CLM0007","invoiceDate":"2026-11-25","dueDate":"2026-12-25"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.invoiceNumber").value("INV-MBG-2026-0007"))
				.andExpect(jsonPath("$.data.totalAmount").value(107_200_000L))
				.andExpect(jsonPath("$.data.status").value("BELUM_DIBAYAR"))
				.andExpect(jsonPath("$.data.payments").isEmpty());
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String role) {
		return as(request, role, "44444444-4444-4444-8444-444444444444");
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String role, String subject) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(subject)
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", role)
				.claim("dapurId", "DPR0001")
				.build();
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String jwt = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).contentType(MediaType.APPLICATION_JSON);
	}

}
