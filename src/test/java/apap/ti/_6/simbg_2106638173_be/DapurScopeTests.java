package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.services.SekolahApiService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-dapur-scope;MODE=PostgreSQL;LOCK_TIMEOUT=10000",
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
class DapurScopeTests {

	private static final String ACTOR_ID = "55555555-5555-4555-8555-555555555555";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private SekolahApiService sekolahApiService;

	@Test
	void kepalaSppgListsOnlyClaimsOfTheirDapur() throws Exception {
		mvc.perform(as(get("/claim"), "KEPALA_SPPG", "DPR0001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].id").value(contains("CLM0001", "CLM0002", "CLM0003", "CLM0004", "CLM0005", "CLM0016")));
	}

	@Test
	void kepalaSppgListsOnlyInvoicesOfTheirDapur() throws Exception {
		mvc.perform(as(get("/invoice"), "KEPALA_SPPG", "DPR0001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].invoiceNumber")
						.value(contains("INV-MBG-2026-0001", "INV-MBG-2026-0004", "INV-MBG-2026-0005")));
	}

	@Test
	void adminAndCoordinatorSeeEveryDapur() throws Exception {
		for (String role : new String[] { "ADMIN", "KOORDINATOR_BGN" }) {
			mvc.perform(as(get("/claim"), role, null)).andExpect(jsonPath("$.data").value(hasSize(16)));
			mvc.perform(as(get("/invoice"), role, null)).andExpect(jsonPath("$.data").value(hasSize(6)));
			mvc.perform(as(get("/claim/CLM0017"), role, null)).andExpect(status().isOk());
		}
	}

	@Test
	void kepalaSppgReadsTheirOwnDapur() throws Exception {
		mvc.perform(as(get("/claim/CLM0004"), "KEPALA_SPPG", "DPR0001")).andExpect(status().isOk());
		mvc.perform(as(get("/claim/CLM0004/item"), "KEPALA_SPPG", "DPR0001")).andExpect(status().isOk());
		mvc.perform(as(get("/claim/CLM0004/item/CLI0011"), "KEPALA_SPPG", "DPR0001")).andExpect(status().isOk());
		mvc.perform(as(get("/invoice/INV-MBG-2026-0001"), "KEPALA_SPPG", "DPR0001")).andExpect(status().isOk());
	}

	@Test
	void otherDapurIsNotFound() throws Exception {
		notFound(get("/claim/CLM0008"), "Claim tidak ditemukan: CLM0008");
		notFound(get("/claim/CLM0017"), "Claim tidak ditemukan: CLM0017");
		notFound(get("/claim/CLM0008/item"), "Claim tidak ditemukan: CLM0008");
		notFound(get("/claim/CLM0008/item/CLI0020"), "Claim tidak ditemukan: CLM0008");
		notFound(get("/invoice/INV-MBG-2026-0003"), "Invoice tidak ditemukan: INV-MBG-2026-0003");
		notFound(put("/claim/CLM0008").content("""
				{"claimDate":"2026-09-30"}
				"""), "Claim tidak ditemukan: CLM0008");
		notFound(patch("/claim/CLM0008/status").content("""
				{"status":"DIAJUKAN"}
				"""), "Claim tidak ditemukan: CLM0008");
		notFound(post("/claim/CLM0008/item").content("""
				{"budgetComponentId":"BGC0006","description":"Item","quantity":1,"unitPrice":1000}
				"""), "Claim tidak ditemukan: CLM0008");
		notFound(put("/claim/CLM0008/item/CLI0020").content("""
				{"budgetComponentId":"BGC0006","description":"Item","quantity":1,"unitPrice":1000}
				"""), "Claim tidak ditemukan: CLM0008");
	}

	@Test
	void kepalaSppgReadsEveryAnggaran() throws Exception {
		mvc.perform(as(get("/anggaran"), "KEPALA_SPPG", "DPR0001")).andExpect(jsonPath("$.data").value(hasSize(7)));
		mvc.perform(as(get("/anggaran/ANG0002/komponen"), "KEPALA_SPPG", "DPR0001")).andExpect(status().isOk());
	}

	private void notFound(MockHttpServletRequestBuilder request, String message) throws Exception {
		mvc.perform(as(request, "KEPALA_SPPG", "DPR0001"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value(message));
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
