package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.nullValue;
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

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-claim-workflow;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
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

	@Test
	void newClaimStartsAsDraftWithTheDapurFromTheToken() throws Exception {
		mvc.perform(as(post("/claim"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002")
				.content("""
						{"anggaranId":"ANG0001","claimDate":"2026-11-01"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("DRAFT"))
				.andExpect(jsonPath("$.data.dapurId").value("DPR0002"))
				.andExpect(jsonPath("$.data.totalClaim").value(0));
	}

	@Test
	void newClaimByAnAccountWithoutDapurHasNoDapur() throws Exception {
		mvc.perform(as(post("/claim"), "ADMIN", KEPALA_SPPG_ID, null)
				.content("""
						{"anggaranId":"ANG0001","claimDate":"2026-11-01"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.dapurId").value(nullValue()));
	}

	@Test
	void submissionRecordsTheSubmitterFromTheToken() throws Exception {
		mvc.perform(as(patch("/claim/CLM0004/status"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001")
				.content("""
						{"status":"DIAJUKAN"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DIAJUKAN"))
				.andExpect(jsonPath("$.data.submittedBy").value(KEPALA_SPPG_ID))
				.andExpect(jsonPath("$.data.submittedAt").isString());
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
	void submittedClaimCanBeApprovedOrRejectedDirectly() throws Exception {
		changeStatus("CLM0004", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DISETUJUI"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Perubahan status claim dari DRAFT ke DISETUJUI tidak diperbolehkan"));
		changeStatus("CLM0017", "KOORDINATOR_BGN", KOORDINATOR_ID, """
				{"status":"DITOLAK","rejectedReason":"Lampiran kurang"}
				""")
				.andExpect(status().isOk());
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
