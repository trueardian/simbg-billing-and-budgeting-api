package apap.ti._6.simbg_2106638173_be;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.utils.BuktiPengeluaranCounterInitializer;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-bukti-pengeluaran;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + BuktiPengeluaranTests.JWT_SECRET
})
@AutoConfigureMockMvc
@Transactional
class BuktiPengeluaranTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String KEPALA_SPPG_ID = "11111111-1111-4111-8111-111111111111";
	private static final String KOORDINATOR_ID = "22222222-2222-4222-8222-222222222222";
	private static final String UPLOAD_URL = "/claim/CLM0004/item/CLI0011/bukti";
	private static final byte[] PDF = "%PDF-1.4\nnota pembelian".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};
	private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private BuktiPengeluaranCounterInitializer counterInitializer;

	@Test
	void kepalaSppgUploadsSeveralProofsForOneItemAndTheContentIsStoredInTheDatabase() throws Exception {
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota-beras.pdf", "application/octet-stream", PDF)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("BPE0007"))
				.andExpect(jsonPath("$.data.claimItemId").value("CLI0011"))
				.andExpect(jsonPath("$.data.namaFile").value("nota-beras.pdf"))
				.andExpect(jsonPath("$.data.tipeFile").value("application/pdf"))
				.andExpect(jsonPath("$.data.fileUrl").value(UPLOAD_URL + "/BPE0007/file"))
				.andExpect(jsonPath("$.data.uploadedBy").value(KEPALA_SPPG_ID))
				.andExpect(jsonPath("$.data.createdAt").isString());
		mvc.perform(as(multipart(UPLOAD_URL).file(file("foto-struk.png", "image/png", PNG)), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.tipeFile").value("image/png"))
				.andExpect(jsonPath("$.data.uploadedBy").value(KOORDINATOR_ID));
		mvc.perform(as(multipart(UPLOAD_URL).file(file("C:\\Users\\kepala\\struk.jpg", "image/jpeg", JPEG)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.namaFile").value("struk.jpg"))
				.andExpect(jsonPath("$.data.tipeFile").value("image/jpeg"));

		mvc.perform(as(get(UPLOAD_URL), "KOORDINATOR_BGN", KOORDINATOR_ID, null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(3));
		mvc.perform(as(get("/claim/CLM0004"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.claimItems[0].id").value("CLI0011"))
				.andExpect(jsonPath("$.data.claimItems[0].buktiPengeluaran.length()").value(3))
				.andExpect(jsonPath("$.data.claimItems[0].buktiPengeluaran[0].namaFile").value("nota-beras.pdf"));

		byte[] stored = jdbcTemplate.queryForObject("SELECT isi FROM bukti_pengeluaran_isi WHERE bukti_pengeluaran_id = 'BPE0007'", byte[].class);
		assertArrayEquals(PDF, stored);
	}

	@Test
	void reviewersOpenTheStoredFile() throws Exception {
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota beras.pdf", "application/pdf", PDF)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isCreated());

		mvc.perform(as(get(UPLOAD_URL + "/BPE0007"), "KOORDINATOR_BGN", KOORDINATOR_ID, null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.namaFile").value("nota beras.pdf"));
		mvc.perform(as(get(UPLOAD_URL + "/BPE0007/file"), "KOORDINATOR_BGN", KOORDINATOR_ID, null))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"nota beras.pdf\"; filename*=UTF-8''nota%20beras.pdf"))
				.andExpect(content().bytes(PDF));
	}

	@Test
	void seededProofsCanBeOpened() throws Exception {
		mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].id").value("BPE0001"));
		byte[] seededPdf = mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti/BPE0001/file"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
				.andReturn().getResponse().getContentAsByteArray();
		assertEquals("%PDF-", new String(seededPdf, 0, 5, StandardCharsets.US_ASCII));
	}

	@Test
	void rejectsFilesOutsideTheAllowedFormatAndSize() throws Exception {
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota.pdf", "application/pdf", "bukan pdf".getBytes(StandardCharsets.UTF_8))), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Format file bukti pengeluaran harus PDF, JPG, atau PNG"));

		byte[] tooLarge = new byte[5 * 1024 * 1024 + 1];
		System.arraycopy(PDF, 0, tooLarge, 0, PDF.length);
		mvc.perform(as(multipart(UPLOAD_URL).file(file("besar.pdf", "application/pdf", tooLarge)), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Ukuran file bukti pengeluaran maksimal 5 MB"));

		mvc.perform(as(multipart(UPLOAD_URL).file(file("kosong.pdf", "application/pdf", new byte[0])), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("File bukti pengeluaran wajib diunggah"));
		mvc.perform(as(multipart(UPLOAD_URL), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("File bukti pengeluaran wajib diunggah"));

		mvc.perform(as(post(UPLOAD_URL).contentType(MediaType.APPLICATION_JSON).content("{}"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.message").value("Content-Type tidak didukung, gunakan multipart/form-data"));

		assertEquals(6, jdbcTemplate.queryForObject("SELECT count(*) FROM bukti_pengeluaran", Integer.class));
		assertEquals(6, jdbcTemplate.queryForObject("SELECT count(*) FROM bukti_pengeluaran_isi", Integer.class));
	}

	@Test
	void onlyAdminAndKepalaSppgManageProofsWhileTheyCanBeRead() throws Exception {
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota.pdf", "application/pdf", PDF)), "KOORDINATOR_BGN", KOORDINATOR_ID, null))
				.andExpect(status().isForbidden());
		mvc.perform(as(delete("/claim/CLM0001/item/CLI0004/bukti/BPE0001"), "KOORDINATOR_BGN", KOORDINATOR_ID, null))
				.andExpect(status().isForbidden());
		mvc.perform(as(get(UPLOAD_URL), "OPERATOR_SEKOLAH", KOORDINATOR_ID, null))
				.andExpect(status().isForbidden());
		mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti/BPE0001/file"), "AHLI_GIZI", KOORDINATOR_ID, "DPR0001"))
				.andExpect(status().isForbidden());
	}

	@Test
	void kepalaSppgOfAnotherDapurDoesNotSeeOrManageTheProofs() throws Exception {
		mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Claim tidak ditemukan: CLM0001"));
		mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti/BPE0001/file"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002"))
				.andExpect(status().isNotFound());
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota.pdf", "application/pdf", PDF)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0002"))
				.andExpect(status().isNotFound());
		mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isOk());
	}

	@Test
	void proofsFollowTheClaimStatus() throws Exception {
		mvc.perform(as(multipart("/claim/CLM0001/item/CLI0004/bukti").file(file("nota.pdf", "application/pdf", PDF)), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Bukti pengeluaran hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: DISETUJUI"));
		mvc.perform(as(delete("/claim/CLM0001/item/CLI0004/bukti/BPE0001"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Bukti pengeluaran hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: DISETUJUI"));
		mvc.perform(as(multipart("/claim/CLM0008/item/CLI0020/bukti").file(file("nota.pdf", "application/pdf", PDF)), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Bukti pengeluaran hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: DITOLAK"));
	}

	@Test
	void proofsBelongToAValidItemOfTheClaim() throws Exception {
		mvc.perform(as(multipart("/claim/CLM0004/item/CLI0001/bukti").file(file("nota.pdf", "application/pdf", PDF)), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Claim item tidak ditemukan: CLI0001"));
		mvc.perform(as(get("/claim/CLM0001/item/CLI0003/bukti/BPE0001"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Bukti pengeluaran tidak ditemukan: BPE0001"));
		mvc.perform(as(get("/claim/CLM0099/item/CLI0004/bukti"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Claim tidak ditemukan: CLM0099"));
	}

	@Test
	void aDeletedProofIsGoneWithItsContent() throws Exception {
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota.pdf", "application/pdf", PDF)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isCreated());

		mvc.perform(as(delete(UPLOAD_URL + "/BPE0007"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Expense proof deleted successfully"));

		mvc.perform(as(get(UPLOAD_URL + "/BPE0007/file"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Bukti pengeluaran tidak ditemukan: BPE0007"));
		mvc.perform(as(get(UPLOAD_URL), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(jsonPath("$.data.length()").value(0));
		assertEquals(0, jdbcTemplate.queryForObject("SELECT count(*) FROM bukti_pengeluaran_isi WHERE bukti_pengeluaran_id = 'BPE0007'", Integer.class));
		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota.pdf", "application/pdf", PDF)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("BPE0008"));
	}

	@Test
	void aDatabaseThatAlreadyHasProofsContinuesAfterTheHighestId() throws Exception {
		jdbcTemplate.update("DELETE FROM id_counter");
		jdbcTemplate.update("""
				INSERT INTO bukti_pengeluaran (id, claim_item_id, nama_file, file_url, tipe_file, uploaded_by, created_at)
				VALUES ('BPE0042', 'CLI0011', 'lama.pdf', '/claim/CLM0004/item/CLI0011/bukti/BPE0042/file', 'application/pdf', 'USR0004', CURRENT_TIMESTAMP)
				""");
		counterInitializer.run();

		mvc.perform(as(multipart(UPLOAD_URL).file(file("nota.pdf", "application/pdf", PDF)), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("BPE0043"));
		mvc.perform(as(get(UPLOAD_URL), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].id").value("BPE0042"))
				.andExpect(jsonPath("$.data[1].id").value("BPE0043"));
		mvc.perform(as(get("/claim/CLM0001/item/CLI0004/bukti"), "ADMIN", KOORDINATOR_ID, null))
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].id").value("BPE0001"))
				.andExpect(jsonPath("$.data[1].id").value("BPE0002"));
	}

	private static MockMultipartFile file(String name, String contentType, byte[] bytes) {
		return new MockMultipartFile("file", name, contentType, bytes);
	}

	private static <B extends AbstractMockHttpServletRequestBuilder<B>> B as(B request, String role, String subject, String dapurId) {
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
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt);
	}

}
