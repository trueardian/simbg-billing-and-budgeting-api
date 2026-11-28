package apap.ti._6.simbg_2106638173_be;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananResponse;
import apap.ti._6.simbg_2106638173_be.services.LaporanInsidenApiService;
import apap.ti._6.simbg_2106638173_be.services.PesananApiService;
import apap.ti._6.simbg_2106638173_be.utils.DemoSeeder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
		"app.demo.seed-enabled=true",
		"spring.datasource.url=jdbc:h2:mem:simbg-demo-seeder;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + DemoSeederTest.JWT_SECRET
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DemoSeederTest {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";

	@Autowired
	private DemoSeeder demoSeeder;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private PesananApiService pesananApiService;

	@MockitoBean
	private LaporanInsidenApiService laporanInsidenApiService;

	@Test
	void seedsTheVazhaFixtureAtStartupAndRepeatsWithoutDuplicates() throws Exception {
		assertDemoCounts();
		demoSeeder.run();
		assertDemoCounts();
		assertEquals(List.of("ANG0901:SKL0901", "ANG0902:SKL0902"), jdbc.queryForList(
				"SELECT id || ':' || sekolah_id FROM anggaran ORDER BY id", String.class));
		assertEquals(List.of("BGC0901:ANG0901:BHN0901", "BGC0902:ANG0901:BHN0902", "BGC0903:ANG0902:BHN0904"),
				jdbc.queryForList("SELECT id || ':' || anggaran_id || ':' || bahan_baku_id FROM budget_component ORDER BY id", String.class));

		when(pesananApiService.findById("PO0901")).thenReturn(PesananResponse.builder()
				.id("PO0901").dapurId("DPR0901").status("SELESAI").totalNilaiDiterima(150_000L).build());
		when(pesananApiService.findById("PO0902")).thenReturn(PesananResponse.builder()
				.id("PO0902").dapurId("DPR0901").status("SELESAI").totalNilaiDiterima(330_000L).build());
		when(laporanInsidenApiService.findById("INS0901")).thenReturn(LaporanInsidenResponse.builder()
				.id("INS0901").sekolahId("SKL0901").status("DITINJAU").build());

		String coordinator = bearerToken("USR0902", "KOORDINATOR_BGN", null);
		mvc.perform(get("/pesanan/PO0901").header(HttpHeaders.AUTHORIZATION, coordinator))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.claimItemId").value("CLI0901"));
		mvc.perform(get("/pesanan/PO0902").header(HttpHeaders.AUTHORIZATION, coordinator))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.claimItemId").doesNotExist());
		mvc.perform(get("/claim/CLM0901").header(HttpHeaders.AUTHORIZATION, coordinator))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.anggaranId").value("ANG0901"))
				.andExpect(jsonPath("$.data.dapurId").value("DPR0901"))
				.andExpect(jsonPath("$.data.submittedBy").value("USR0903"))
				.andExpect(jsonPath("$.data.approvedBy").value("USR0902"))
				.andExpect(jsonPath("$.data.claimItems[0].id").value("CLI0901"))
				.andExpect(jsonPath("$.data.claimItems[0].pesananId").value("PO0901"))
				.andExpect(jsonPath("$.data.claimItems[0].budgetComponentId").value("BGC0901"))
				.andExpect(jsonPath("$.data.claimItems[0].buktiPengeluaran[0].uploadedBy").value("USR0903"));
		mvc.perform(get("/denda/DND0901").header(HttpHeaders.AUTHORIZATION, coordinator))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.sekolahId").value("SKL0901"))
				.andExpect(jsonPath("$.data.ditetapkanOleh").value("USR0902"))
				.andExpect(jsonPath("$.data.laporanInsidenId").value("INS0901"))
				.andExpect(jsonPath("$.data.laporanInsiden.dendaId").value("DND0901"));
		mvc.perform(get("/invoice/INV-MBG-2026-0901").header(HttpHeaders.AUTHORIZATION, coordinator))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.claimId").value("CLM0901"))
				.andExpect(jsonPath("$.data.totalAmount").value(150_000))
				.andExpect(jsonPath("$.data.remainingAmount").value(75_000))
				.andExpect(jsonPath("$.data.status").value("DIBAYAR_SEBAGIAN"))
				.andExpect(jsonPath("$.data.payments[0].id").value("PAY0901"))
				.andExpect(jsonPath("$.data.payments[0].recordedBy").value("USR0902"));

		byte[] pdf = mvc.perform(get("/claim/CLM0901/item/CLI0901/bukti/BPE0901/file")
						.header(HttpHeaders.AUTHORIZATION, coordinator))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						org.hamcrest.Matchers.startsWith("inline;")))
				.andReturn().getResponse().getContentAsByteArray();
		assertEquals("74eb2459dc6535391015e4e1c1abc88cc5611aa7b2bf9bd1a7c6375662deefc4",
				HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pdf)));

		String kepalaSppg = bearerToken("USR0903", "KEPALA_SPPG", "DPR0901");
		mvc.perform(post("/claim").header(HttpHeaders.AUTHORIZATION, kepalaSppg)
						.contentType(MediaType.APPLICATION_JSON).content("""
								{"anggaranId":"ANG0901","claimDate":"2026-11-27","claimItems":[
								  {"budgetComponentId":"BGC0902","description":"Ayam Demo Lazuardi",
								   "quantity":1,"unitPrice":330000,"pesananId":"PO0902"}
								]}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("CLM0902"))
				.andExpect(jsonPath("$.data.claimItems[0].id").value("CLI0902"));
		mvc.perform(multipart("/claim/CLM0902/item/CLI0902/bukti")
						.file(new MockMultipartFile("file", "bukti-demo.pdf", "application/pdf", pdf))
						.header(HttpHeaders.AUTHORIZATION, kepalaSppg))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("BPE0902"));
	}

	@Test
	void rejectsConflictingIdsWithoutWritingAnyOfTheFixture() {
		assertEquals(1, jdbc.update("DELETE FROM budget_component WHERE id = 'BGC0903'"));
		assertEquals(1, jdbc.update("UPDATE denda_insiden SET laporan_insiden_id = 'INS0999' WHERE id = 'DND0901'"));

		assertThatThrownBy(() -> demoSeeder.run()).hasMessageContaining("Konflik seed demo untuk ID DND0901");

		assertEquals(2, count("budget_component"));
		assertEquals("INS0999", jdbc.queryForObject(
				"SELECT laporan_insiden_id FROM denda_insiden WHERE id = 'DND0901'", String.class));
	}

	private void assertDemoCounts() {
		assertEquals(2, count("anggaran"));
		assertEquals(3, count("budget_component"));
		assertEquals(1, count("claim"));
		assertEquals(1, count("claim_item"));
		assertEquals(1, count("bukti_pengeluaran"));
		assertEquals(1, count("bukti_pengeluaran_isi"));
		assertEquals(1, count("payment_invoice"));
		assertEquals(1, count("invoice_payment"));
		assertEquals(1, count("denda_insiden"));
	}

	private int count(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}

	private static String bearerToken(String subject, String role, String dapurId) {
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.subject(subject)
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", role);
		if (dapurId != null) {
			claims.claim("dapurId", dapurId);
		}
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String token = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
				.getTokenValue();
		return "Bearer " + token;
	}
}
