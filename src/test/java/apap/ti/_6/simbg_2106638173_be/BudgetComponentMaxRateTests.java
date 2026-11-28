package apap.ti._6.simbg_2106638173_be;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import apap.ti._6.simbg_2106638173_be.services.BahanBakuApiService;
import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuResponse;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.annotation.DirtiesContext;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-max-rate;MODE=PostgreSQL;LOCK_TIMEOUT=10000",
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
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BudgetComponentMaxRateTests {

	private static final String ACTOR_ID = "77777777-7777-4777-8777-777777777777";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private BahanBakuApiService bahanBakuApiService;

	@BeforeEach
	void stubSimbg4() {
		when(bahanBakuApiService.findById(anyString(), anyString())).thenReturn(BahanBakuResponse.builder()
				.id("BHN0005")
				.nama("Telur Ayam")
				.status("AKTIF")
				.build());
	}

	@Test
	void maxRateCannotDropBelowAUsedUnitPrice() throws Exception {
		updatePeralatanMakan(12_499_999L)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message")
						.value("Tarif maksimum tidak boleh lebih kecil dari harga satuan item claim yang memakai komponen ini: 12500000"));
		updatePeralatanMakan(12_500_000L).andExpect(status().isOk());
	}

	@Test
	void cancelledClaimItemsDoNotHoldTheMaxRate() throws Exception {
		mvc.perform(as(post("/anggaran/ANG0004/komponen"), "ADMIN", null).content("""
				{"bahanBakuId":"BHN0005","allocatedAmount":10000,"maxRate":5000,"rateBasis":"TOTAL"}
				""")).andExpect(status().isCreated());
		mvc.perform(as(post("/claim"), "ADMIN", null).content("""
				{"anggaranId":"ANG0004","claimDate":"2026-11-01","claimItems":[
				  {"budgetComponentId":"BGC0020","description":"Item","quantity":1,"unitPrice":5000}
				]}
				""")).andExpect(status().isCreated());
		String lowerMaxRate = """
				{"bahanBakuId":"BHN0005","allocatedAmount":10000,"maxRate":4000,"rateBasis":"TOTAL"}
				""";
		mvc.perform(as(put("/anggaran/ANG0004/komponen/BGC0020"), "ADMIN", null).content(lowerMaxRate))
				.andExpect(status().isBadRequest());

		mvc.perform(as(patch("/claim/CLM0018/status"), "ADMIN", null).content("""
				{"status":"DIBATALKAN"}
				""")).andExpect(status().isOk());

		mvc.perform(as(put("/anggaran/ANG0004/komponen/BGC0020"), "ADMIN", null).content(lowerMaxRate))
				.andExpect(status().isOk());
	}

	private ResultActions updatePeralatanMakan(long maxRate) throws Exception {
		return mvc.perform(as(put("/anggaran/ANG0001/komponen/BGC0004"), "ADMIN", null).content("""
				{"bahanBakuId":"BHN0006","allocatedAmount":15000000,"maxRate":%d,"rateBasis":"TOTAL"}
				""".formatted(maxRate)));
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
