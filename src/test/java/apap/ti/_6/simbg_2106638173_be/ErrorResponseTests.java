package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-error-response;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + ErrorResponseTests.JWT_SECRET
})
@AutoConfigureMockMvc
@Import(ErrorResponseTests.FailingController.class)
@Transactional
class ErrorResponseTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private SekolahApiService sekolahApiService;

	@Test
	void invalidBodyListsEveryInvalidField() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.APPLICATION_JSON).content("{}")),
				400, "Akhir periode wajib diisi, Mulai periode wajib diisi, Sekolah wajib diisi, "
						+ "Status wajib diisi, Total anggaran wajib diisi");
	}

	@Test
	void malformedJsonIsRejected() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"sekolahId\":")), 400, "Format JSON tidak valid");
	}

	@Test
	void bodyThatIsNotAnObjectIsRejected() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.APPLICATION_JSON)
				.content("[]")), 400, "Format JSON tidak valid");
	}

	@Test
	void nonNumericValueNamesTheField() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"sekolahId":"SKL0001","startPeriod":"2028-01-01","endPeriod":"2028-06-30",
						 "totalAnggaran":"lima juta","status":"AKTIF"}
						""")), 400, "Format field totalAnggaran tidak valid");
	}

	@Test
	void invalidDateNamesTheField() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"sekolahId":"SKL0001","startPeriod":"2028-13-01","endPeriod":"2028-06-30",
						 "totalAnggaran":5000000,"status":"AKTIF"}
						""")), 400, "Format field startPeriod tidak valid");
	}

	@Test
	void missingBodyIsRejected() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.APPLICATION_JSON)),
				400, "Body request wajib diisi");
	}

	@Test
	void unknownEndpointIsNotFound() throws Exception {
		assertError(mvc.perform(asAdmin(get("/tidak-ada"))), 404, "Endpoint tidak ditemukan: /tidak-ada");
	}

	@Test
	void unsupportedMethodListsTheAllowedMethods() throws Exception {
		assertError(mvc.perform(asAdmin(delete("/anggaran/ANG0001"))), 405, "Metode DELETE tidak didukung")
				.andExpect(header().string(HttpHeaders.ALLOW, "GET"));
	}

	@Test
	void unsupportedContentTypeIsRejected() throws Exception {
		assertError(mvc.perform(asAdmin(post("/anggaran")).contentType(MediaType.TEXT_PLAIN).content("anggaran")),
				415, "Content-Type tidak didukung, gunakan application/json");
	}

	@Test
	void unsupportedAcceptStillGetsAJsonBody() throws Exception {
		assertError(mvc.perform(asAdmin(get("/anggaran")).accept(MediaType.APPLICATION_XML)),
				406, "Accept tidak didukung, gunakan application/json");
	}

	@Test
	void databaseConstraintViolationIsAConflict() throws Exception {
		assertError(mvc.perform(asAdmin(get("/test/constraint-violation"))),
				409, "Data bentrok dengan data lain. silakan coba lagi");
	}

	@Test
	void databaseLockFailureIsAConflict() throws Exception {
		assertError(mvc.perform(asAdmin(get("/test/lock-failure"))),
				409, "Data sedang diubah oleh request lain. silakan coba lagi");
		assertError(mvc.perform(asAdmin(get("/test/stale-data"))),
				409, "Data sedang diubah oleh request lain. silakan coba lagi");
	}

	@Test
	void unexpectedErrorDoesNotLeakDetails() throws Exception {
		assertError(mvc.perform(asAdmin(get("/test/unexpected-error"))), 500, "Terjadi kesalahan pada server");
	}

	private static ResultActions assertError(ResultActions response, int statusCode, String message) throws Exception {
		return response.andExpect(status().is(statusCode))
				.andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
				.andExpect(jsonPath("$.status").value(statusCode))
				.andExpect(jsonPath("$.message").value(message))
				.andExpect(jsonPath("$.timestamp").isString())
				.andExpect(jsonPath("$.data").value(nullValue()));
	}

	private static MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject("1ce7829a-2a66-41fc-9a2d-c7ea05e23c28")
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", "ADMIN")
				.build();
		String jwt = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt);
	}

	@RestController
	static class FailingController {

		@GetMapping("/test/constraint-violation")
		void constraintViolation() {
			throw new DataIntegrityViolationException("duplicate key value violates unique constraint \"payment_invoice_pkey\"");
		}

		@GetMapping("/test/lock-failure")
		void lockFailure() {
			throw new CannotAcquireLockException("could not obtain lock on row");
		}

		@GetMapping("/test/stale-data")
		void staleData() {
			throw new OptimisticLockingFailureException("row was updated by another transaction");
		}

		@GetMapping("/test/unexpected-error")
		void unexpectedError() {
			throw new IllegalStateException("password=rahasia");
		}
	}
}
