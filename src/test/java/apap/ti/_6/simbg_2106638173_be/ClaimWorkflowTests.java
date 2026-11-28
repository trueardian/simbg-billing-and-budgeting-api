package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-claim-workflow;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + ClaimWorkflowTests.JWT_SECRET
})
@AutoConfigureMockMvc
@Transactional
class ClaimWorkflowTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String KEPALA_SPPG_ID = "11111111-1111-4111-8111-111111111111";
	private static final String KOORDINATOR_ID = "22222222-2222-4222-8222-222222222222";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void newClaimSubmitsBothItemsAndRecordsTheActor() throws Exception {
		mvc.perform(as(post("/claim"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002")
				.content("""
						{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
						  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":2,"unitPrice":3500},
						  {"budgetComponentId":"BGC0002","description":"Pisang tambahan","quantity":1,"unitPrice":3500}
						]}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("DIAJUKAN"))
				.andExpect(jsonPath("$.data.submittedBy").value(KEPALA_SPPG_ID))
				.andExpect(jsonPath("$.data.submittedAt").isString())
				.andExpect(jsonPath("$.data.dapurId").value("DPR0002"))
				.andExpect(jsonPath("$.data.anggaranId").value("ANG0001"))
				.andExpect(jsonPath("$.data.totalClaim").value(10_500L))
				.andExpect(jsonPath("$.data.claimItems.length()").value(2));

		mvc.perform(as(get("/claim"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[?(@.id == 'CLM0018')].claimDate").value(contains("2026-11-01")))
				.andExpect(jsonPath("$.data[?(@.id == 'CLM0018')].totalClaim").value(contains(10500)))
				.andExpect(jsonPath("$.data[?(@.id == 'CLM0018')].status").value(contains("DIAJUKAN")));

		mvc.perform(as(get("/claim/CLM0018"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.claimItems[0].amount").value(7_000L))
				.andExpect(jsonPath("$.data.claimItems[1].amount").value(3_500L));
	}

	@Test
	void newClaimByAnAccountWithoutDapurHasNoDapur() throws Exception {
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null)
				.content("""
						{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
						  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":1,"unitPrice":3500}
						]}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.dapurId").value(nullValue()));
	}

	@Test
	void claimRequiresAtLeastOneValidItem() throws Exception {
		for (String body : new String[] {
				"""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01"}
				""",
				"""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[]}
				"""
		}) {
			mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content(body))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message").value("Claim harus memiliki minimal satu claim item sebelum diajukan"));
		}
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[null]}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Claim item wajib diisi"));
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
				  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":0,"unitPrice":3500}
				]}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Jumlah harus lebih dari 0"));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void itemsOfTheSameClaimShareTheAllocationAndRollBackTogether() throws Exception {
		int claimsBefore = jdbcTemplate.queryForObject("SELECT count(*) FROM claim", Integer.class);
		int itemsBefore = jdbcTemplate.queryForObject("SELECT count(*) FROM claim_item", Integer.class);
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
				  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":1000,"unitPrice":3500},
				  {"budgetComponentId":"BGC0002","description":"Pisang tambahan","quantity":1000,"unitPrice":3500}
				]}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Total claim item tidak boleh melebihi alokasi dana komponen anggaran"));

		assertEquals(claimsBefore, jdbcTemplate.queryForObject("SELECT count(*) FROM claim", Integer.class));
		assertEquals(itemsBefore, jdbcTemplate.queryForObject("SELECT count(*) FROM claim_item", Integer.class));
	}

	@Test
	void onlyAuthorizedRolesCanSubmitAndDecideClaims() throws Exception {
		mvc.perform(as(post("/claim"), "KOORDINATOR_BGN", KOORDINATOR_ID, null).content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
				  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":1,"unitPrice":3500}
				]}
				"""))
				.andExpect(status().isForbidden());
		changeStatus("CLM0008", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DIAJUKAN"}
				""").andExpect(status().isForbidden());
		for (String target : new String[] { "DISETUJUI", "DITOLAK", "DIBATALKAN" }) {
			changeStatus("CLM0009", "KEPALA_SPPG", KEPALA_SPPG_ID, """
					{"status":"%s","rejectedReason":"Bukti kurang"}
					""".formatted(target)).andExpect(status().isForbidden());
		}
	}

	@Test
	void claimAndItemsNeedResubmissionBeforeTheyCanBeEdited() throws Exception {
		String claimBody = """
				{"claimDate":"2026-10-16","description":"Klaim yang diperbaiki"}
				""";
		String itemBody = """
				{"budgetComponentId":"BGC0006","description":"Ayam","quantity":1,"unitPrice":9000}
				""";
		for (String claimId : new String[] { "CLM0008", "CLM0006", "CLM0014" }) {
			mvc.perform(as(put("/claim/" + claimId), "ADMIN", KEPALA_SPPG_ID, null).content(claimBody))
					.andExpect(status().isBadRequest());
			mvc.perform(as(post("/claim/" + claimId + "/item"), "ADMIN", KEPALA_SPPG_ID, null).content(itemBody))
					.andExpect(status().isBadRequest());
		}
		mvc.perform(as(put("/claim/CLM0008/item/CLI0020"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002").content(itemBody))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Claim item hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: DITOLAK"));

		changeStatus("CLM0008", "KEPALA_SPPG", KEPALA_SPPG_ID, """
				{"status":"DIAJUKAN"}
				""").andExpect(status().isOk());
		mvc.perform(as(put("/claim/CLM0008"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002").content(claimBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.description").value("Klaim yang diperbaiki"));
		mvc.perform(as(put("/claim/CLM0008/item/CLI0020"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002").content(itemBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.amount").value(9_000L));
	}

	@Test
	void aClaimNeedsAnExistingActiveBudget() throws Exception {
		String body = """
				{"anggaranId":"%s","claimDate":"2026-11-01","claimItems":[
				  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":1,"unitPrice":3500}
				]}
				""";
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content(body.formatted("ANG9999")))
				.andExpect(status().isNotFound());
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content(body.formatted("ANG0005")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Claim hanya dapat dibuat pada anggaran berstatus AKTIF: ANG0005"));
	}

	@Test
	void itemEndpointsDistinguishForeignAndMissingComponents() throws Exception {
		String foreignComponent = """
				{"budgetComponentId":"BGC0006","description":"Ayam","quantity":1,"unitPrice":9000}
				""";
		String message = "Komponen anggaran BGC0006 bukan bagian dari anggaran claim ANG0001";
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[%s]}
				""".formatted(foreignComponent)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(message));
		mvc.perform(as(post("/claim/CLM0004/item"), "ADMIN", KEPALA_SPPG_ID, null).content(foreignComponent))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(message));
		mvc.perform(as(put("/claim/CLM0004/item/CLI0011"), "ADMIN", KEPALA_SPPG_ID, null).content(foreignComponent))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(message));
		mvc.perform(as(post("/claim/CLM0004/item"), "ADMIN", KEPALA_SPPG_ID, null)
				.content(foreignComponent.replace("BGC0006", "BGC9999")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Budget component tidak ditemukan: BGC9999"));
	}

	@Test
	void newClaimRejectsAnItemAboveTheMaximumRate() throws Exception {
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null).content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
				  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":1,"unitPrice":4001}
				]}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Harga satuan tidak boleh melebihi tarif maksimum komponen anggaran"));
	}

	@Test
	void editingAnItemReusesItsOwnAllocation() throws Exception {
		mvc.perform(as(put("/claim/CLM0004/item/CLI0011"), "ADMIN", KEPALA_SPPG_ID, null).content("""
				{"budgetComponentId":"BGC0001","description":"Ayam","quantity":6825,"unitPrice":10000}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.amount").value(68_250_000L));
		mvc.perform(as(get("/claim/CLM0004"), "ADMIN", KEPALA_SPPG_ID, null))
				.andExpect(jsonPath("$.data.totalClaim").value(68_250_000L));
		mvc.perform(as(get("/anggaran/ANG0001/komponen/BGC0001"), "ADMIN", KEPALA_SPPG_ID, null))
				.andExpect(jsonPath("$.data.usedAmount").value(320_000_000L));
	}

	@Test
	void approvalRecordsTheApproverFromTheTokenAndIgnoresTheRequest() throws Exception {
		changeStatus("CLM0003", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DISETUJUI","approvedBy":"Orang lain"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DISETUJUI"))
				.andExpect(jsonPath("$.data.approvedBy").value(KOORDINATOR_ID))
				.andExpect(jsonPath("$.data.approvedAt").isString());
	}

	@Test
	void rejectionRecordsTheRejecterAndCountsIt() throws Exception {
		changeStatus("CLM0009", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DITOLAK","rejectedReason":"Daftar hadir belum ditandatangani"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DITOLAK"))
				.andExpect(jsonPath("$.data.rejectedBy").value(KOORDINATOR_ID))
				.andExpect(jsonPath("$.data.rejectedReason").value("Daftar hadir belum ditandatangani"))
				.andExpect(jsonPath("$.data.rejectionCount").value(2));
	}

	@Test
	void resubmissionClearsTheRejection() throws Exception {
		changeStatus("CLM0008", "KEPALA_SPPG", KEPALA_SPPG_ID, """
				{"status":"DIAJUKAN"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DIAJUKAN"))
				.andExpect(jsonPath("$.data.submittedBy").value(KEPALA_SPPG_ID))
				.andExpect(jsonPath("$.data.submittedAt").isString())
				.andExpect(jsonPath("$.data.rejectedBy").value(nullValue()))
				.andExpect(jsonPath("$.data.rejectedReason").value(nullValue()))
				.andExpect(jsonPath("$.data.rejectionCount").value(1));
	}

	@Test
	void theThirdRejectionIsFinal() throws Exception {
		changeStatus("CLM0010", "KEPALA_SPPG", KEPALA_SPPG_ID, """
				{"status":"DIAJUKAN"}
				""")
				.andExpect(status().isOk());
		changeStatus("CLM0010", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DITOLAK","rejectedReason":"Harga telur masih berbeda"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.rejectionCount").value(3));

		changeStatus("CLM0010", "KEPALA_SPPG", KEPALA_SPPG_ID, """
				{"status":"DIAJUKAN"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Claim sudah ditolak 3 kali dan tidak dapat diajukan kembali. silakan buat claim baru"));
		mvc.perform(as(put("/claim/CLM0010"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002")
				.content("""
						{"claimDate":"2026-10-31"}
						"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void verificationIsNoLongerAStatus() throws Exception {
		changeStatus("CLM0003", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DIVERIFIKASI"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Status harus DIAJUKAN, DISETUJUI, DITOLAK, atau DIBATALKAN"));
	}

	@Test
	void invalidStatusTransitionsAreRejected() throws Exception {
		changeStatus("CLM0008", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DISETUJUI"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Perubahan status claim dari DITOLAK ke DISETUJUI tidak diperbolehkan"));
		changeStatus("CLM0003", "ADMIN", KEPALA_SPPG_ID, """
				{"status":"DIAJUKAN"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Perubahan status claim dari DIAJUKAN ke DIAJUKAN tidak diperbolehkan"));
	}

	@Test
	void finallyRejectedClaimDoesNotUseTheComponent() throws Exception {
		mvc.perform(as(get("/anggaran/ANG0003/komponen/BGC0010"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.usedAmount").value(198_000_000L))
				.andExpect(jsonPath("$.data.remainingAmount").value(202_000_000L));
	}

	private ResultActions changeStatus(String claimId, String role, String subject, String body) throws Exception {
		return mvc.perform(as(patch("/claim/" + claimId + "/status"), role, subject, "DPR0002").content(body));
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String role, String subject, String dapurId) {
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.subject(subject)
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", role);
		if (dapurId != null) {
			claims.claim("dapurId", dapurId);
		}
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String jwt = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).contentType(MediaType.APPLICATION_JSON);
	}

}
