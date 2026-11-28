package apap.ti._6.simbg_2106638173_be;

import apap.ti._6.simbg_2106638173_be.services.BahanBakuApiService;
import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuResponse;
import static org.mockito.ArgumentMatchers.anyString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.services.SekolahApiService;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-security;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + Simbg2106638173BeApplicationTests.JWT_SECRET
})
@AutoConfigureMockMvc
@Import({LegacyFixture.class, Simbg2106638173BeApplicationTests.SecurityTestController.class})
@Transactional
class Simbg2106638173BeApplicationTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String ACCOUNT_ID = "1ce7829a-2a66-41fc-9a2d-c7ea05e23c28";
	private static final String UNAUTHORIZED_MESSAGE = "Unauthorized. silakan login terlebih dahulu";
	private static final String INVALID_TOKEN_MESSAGE = "Token tidak valid. silakan login kembali";
	private static final String EXPIRED_TOKEN_MESSAGE = "Token kedaluwarsa. silakan login kembali";
	private static final String FORBIDDEN_MESSAGE = "Akses ditolak untuk peran Anda";
	private static final String ADMIN = "ADMIN";
	private static final String KOORDINATOR_BGN = "KOORDINATOR_BGN";
	private static final String KEPALA_SPPG = "KEPALA_SPPG";
	private static final List<String> ROLES = List.of(ADMIN, KOORDINATOR_BGN, KEPALA_SPPG,
			"AHLI_GIZI", "PETUGAS_SPPG", "OPERATOR_SEKOLAH");
	private static final List<String> ADMIN_AND_COORDINATOR = List.of(ADMIN, KOORDINATOR_BGN);
	private static final List<String> ADMIN_AND_HEAD = List.of(ADMIN, KEPALA_SPPG);
	private static final List<String> SIMBG5_ROLES = List.of(ADMIN, KOORDINATOR_BGN, KEPALA_SPPG);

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

	@MockitoBean
	private SekolahApiService sekolahApiService;

	@BeforeEach
	void stubSimbg2() {
		when(sekolahApiService.findById("SKL0001")).thenReturn(SekolahResponse.builder()
				.id("SKL0001")
				.namaSekolah("SD Negeri 01 Depok")
				.build());
	}

	@ParameterizedTest(name = "{0} tanpa token")
	@MethodSource("endpoints")
	void publicEndpointRequiresBearerToken(Endpoint endpoint) throws Exception {
		assertSecurityError(mvc.perform(endpoint.request()), 401, UNAUTHORIZED_MESSAGE);
	}

	@ParameterizedTest(name = "{0} sebagai {1}")
	@MethodSource("endpointRoles")
	void publicEndpointEnforcesRoles(Endpoint endpoint, String role) throws Exception {
		String dapurId = endpoint.path().equals("/claim/CLM0008/status") ? "DPR0002" : "DPR0001";
		String jwt = token(JWT_SECRET, role, Instant.now().plusSeconds(60), dapurId);
		ResultActions response = mvc.perform(endpoint.request().header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt));

		if (endpoint.allowedRoles().contains(role)) {
			response.andExpect(status().is2xxSuccessful());
		} else {
			assertSecurityError(response, 403, FORBIDDEN_MESSAGE);
		}
	}

	@ParameterizedTest(name = "HEAD {0} sebagai AHLI_GIZI")
	@ValueSource(strings = { "/home", "/sekolah", "/sekolah/SKL0001", "/anggaran", "/anggaran/ANG0001/komponen", "/claim", "/claim/CLM0004/item",
			"/invoice", "/invoice/statistik" })
	void headRequestsFollowTheSameRoleRules(String path) throws Exception {
		mvc.perform(head(path).header(HttpHeaders.AUTHORIZATION, bearer("AHLI_GIZI")))
				.andExpect(status().isForbidden());
	}

	@Test
	void rejectsAKepalaSppgTokenWithoutDapur() throws Exception {
		for (Object dapurId : new Object[] { null, "", 7 }) {
			JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
					.subject(ACCOUNT_ID)
					.expiresAt(Instant.now().plusSeconds(60))
					.claim("role", KEPALA_SPPG);
			if (dapurId != null) {
				claims.claim("dapurId", dapurId);
			}

			assertSecurityError(mvc.perform(post("/claim")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + sign(JWT_SECRET, claims.build()))
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[
							  {"budgetComponentId":"BGC0001","description":"Item test","quantity":1,"unitPrice":1000}
							]}
							""")), 401, INVALID_TOKEN_MESSAGE);
		}
	}

	@Test
	void treatsANonBearerSchemeAsMissingToken() throws Exception {
		assertSecurityError(mvc.perform(get("/home").header(HttpHeaders.AUTHORIZATION, "Basic YWRtaW46YWRtaW4=")),
				401, UNAUTHORIZED_MESSAGE);
	}

	@Test
	void rejectsInvalidTokens() throws Exception {
		Instant expiresAt = Instant.now().plusSeconds(60);
		String invalidSignature = token("different-test-signing-secret-with-32-bytes", ADMIN, expiresAt);
		String missingExpiry = token(JWT_SECRET, ADMIN, null);
		String missingSubject = sign(JWT_SECRET, JwtClaimsSet.builder()
				.expiresAt(expiresAt)
				.claim("role", ADMIN)
				.build());
		String missingRole = sign(JWT_SECRET, JwtClaimsSet.builder()
				.subject(ACCOUNT_ID)
				.expiresAt(expiresAt)
				.build());
		String roleIsNotText = sign(JWT_SECRET, JwtClaimsSet.builder()
				.subject(ACCOUNT_ID)
				.expiresAt(expiresAt)
				.claim("role", List.of(ADMIN))
				.build());

		for (String jwt : List.of(invalidSignature, missingExpiry, missingSubject, missingRole, roleIsNotText, "not-a-jwt", "")) {
			assertSecurityError(mvc.perform(get("/home").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)),
					401, INVALID_TOKEN_MESSAGE);
		}
	}

	@Test
	void rejectsExpiredTokens() throws Exception {
		String expired = token(JWT_SECRET, ADMIN, Instant.now().minusSeconds(2));

		assertSecurityError(mvc.perform(get("/home").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired)),
				401, EXPIRED_TOKEN_MESSAGE);
	}

	@Test
	void ignoresCredentialsOutsideTheBearerHeader() throws Exception {
		String jwt = token(JWT_SECRET, ADMIN, Instant.now().plusSeconds(60));

		assertSecurityError(mvc.perform(get("/home")
				.cookie(new Cookie("access_token", jwt))
				.param("access_token", jwt)), 401, UNAUTHORIZED_MESSAGE);
	}

	@Test
	void doesNotTreatAListOfRoleNamesAsOneAllowedRole() throws Exception {
		assertSecurityError(mvc.perform(get("/home")
				.header(HttpHeaders.AUTHORIZATION, bearer("ADMIN KOORDINATOR_BGN"))), 403, FORBIDDEN_MESSAGE);
	}

	@Test
	void controllerCanReadTheOriginalJwtClaims() throws Exception {
		mvc.perform(get("/test/jwt").header(HttpHeaders.AUTHORIZATION, bearer(KEPALA_SPPG)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.sub").value(ACCOUNT_ID))
				.andExpect(jsonPath("$.role").value(KEPALA_SPPG))
				.andExpect(jsonPath("$.user_id").value(ACCOUNT_ID))
				.andExpect(jsonPath("$.nama").value("Nama Pengguna"))
				.andExpect(jsonPath("$.dapurId").value("DPR0001"));
	}

	@Test
	void corsPreflightAllowsTheBearerHeader() throws Exception {
		mvc.perform(options("/claim/CLM0004/status")
				.header(HttpHeaders.ORIGIN, "http://localhost:5173")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
	}

	private static void assertSecurityError(ResultActions response, int statusCode, String message) throws Exception {
		if (statusCode == 401) {
			String challenge = "Bearer";
			if (!message.equals(UNAUTHORIZED_MESSAGE)) {
				challenge = "Bearer error=\"invalid_token\", error_description=\"" + message + "\"";
			}
			response.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, challenge));
		} else {
			response.andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE));
		}
		response.andExpect(status().is(statusCode))
				.andExpect(jsonPath("$.status").value(statusCode))
				.andExpect(jsonPath("$.message").value(message))
				.andExpect(jsonPath("$.timestamp").isString())
				.andExpect(jsonPath("$.data").value(nullValue()));
	}

	private static String bearer(String role) {
		return "Bearer " + token(JWT_SECRET, role, Instant.now().plusSeconds(60));
	}

	private static String token(String secret, String role, Instant expiresAt) {
		return token(secret, role, expiresAt, "DPR0001");
	}

	private static String token(String secret, String role, Instant expiresAt, String dapurId) {
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.issuer("http://profile:8080")
				.subject(ACCOUNT_ID)
				.issuedAt(Instant.now().minusSeconds(60))
				.claim("role", role)
				.claim("user_id", ACCOUNT_ID)
				.claim("username", "test-user")
				.claim("nama", "Nama Pengguna")
				.claim("dapurId", dapurId)
				.claim("sekolahId", "SKL0001");
		if (expiresAt != null) {
			claims.expiresAt(expiresAt);
		}

		return sign(secret, claims.build());
	}

	private static String sign(String secret, JwtClaimsSet claims) {
		SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		NimbusJwtEncoder encoder = NimbusJwtEncoder.withSecretKey(key).build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	private static Stream<Arguments> endpointRoles() {
		return endpoints().flatMap(endpoint -> ROLES.stream().map(role -> Arguments.of(endpoint, role)));
	}

	private static Stream<Endpoint> endpoints() {
		String claimItem = """
				{"budgetComponentId":"BGC0001","description":"Item test","quantity":1,"unitPrice":1000}
				""";
		return Stream.of(
				new Endpoint(HttpMethod.GET, "/sekolah", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/sekolah/SKL0001", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/anggaran", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/anggaran/ANG0001", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.POST, "/anggaran", """
						{"sekolahId":"SKL0001","startPeriod":"2028-01-01","endPeriod":"2028-06-30",
						 "totalAnggaran":5000000,"status":"AKTIF"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.GET, "/anggaran/ANG0001/komponen", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/anggaran/ANG0001/komponen/BGC0001", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.POST, "/anggaran/ANG0001/komponen", """
						{"bahanBakuId":"BHN0004","allocatedAmount":1000,"maxRate":100,"rateBasis":"PER_PORSI"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.PUT, "/anggaran/ANG0001/komponen/BGC0001", """
						{"bahanBakuId":"BHN0004","allocatedAmount":320000000,"maxRate":10000,"rateBasis":"PER_PORSI"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.GET, "/claim", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/claim/CLM0004", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.POST, "/claim", """
						{"anggaranId":"ANG0001","claimDate":"2026-11-01","claimItems":[%s]}
						""".formatted(claimItem), ADMIN_AND_HEAD),
				new Endpoint(HttpMethod.PUT, "/claim/CLM0004", """
						{"claimDate":"2026-11-01"}
						""", ADMIN_AND_HEAD),
				new Endpoint(HttpMethod.GET, "/claim/CLM0004/item", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/claim/CLM0004/item/CLI0011", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.POST, "/claim/CLM0004/item", claimItem, ADMIN_AND_HEAD),
				new Endpoint(HttpMethod.PUT, "/claim/CLM0004/item/CLI0011", claimItem, ADMIN_AND_HEAD),
				new Endpoint(HttpMethod.PATCH, "/claim/CLM0008/status", """
						{"status":"DIAJUKAN"}
						""", ADMIN_AND_HEAD),
				new Endpoint(HttpMethod.PATCH, "/claim/CLM0003/status", """
						{"status":"DISETUJUI"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.PATCH, "/claim/CLM0003/status", """
						{"status":"DITOLAK","rejectedReason":"Alasan test"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.PATCH, "/claim/CLM0004/status", """
						{"status":"DIBATALKAN"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.GET, "/invoice", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/invoice/INV-MBG-2026-0001", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.POST, "/invoice", """
						{"claimId":"CLM0007","invoiceDate":"2026-10-01","dueDate":"2026-11-01"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.POST, "/invoice/INV-MBG-2026-0005/payment", """
						{"amount":1000,"paymentDate":"2026-11-25","referenceNumber":"TRF-TEST-001"}
						""", ADMIN_AND_COORDINATOR),
				new Endpoint(HttpMethod.GET, "/home", null, SIMBG5_ROLES),
				new Endpoint(HttpMethod.GET, "/invoice/statistik", null, ADMIN_AND_COORDINATOR));
	}

	private record Endpoint(HttpMethod method, String path, String body, List<String> allowedRoles) {

		MockHttpServletRequestBuilder request() {
			MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, path);
			if (body != null) {
				request.contentType(MediaType.APPLICATION_JSON).content(body);
			}
			return request;
		}

		@Override
		public String toString() {
			if (HttpMethod.PATCH.equals(method)) {
				return method + " " + path + " " + body.strip();
			}
			return method + " " + path;
		}
	}

	@RestController
	static class SecurityTestController {

		@GetMapping("/test/jwt")
		Map<String, Object> jwt(@AuthenticationPrincipal Jwt jwt) {
			return jwt.getClaims();
		}
	}
}
