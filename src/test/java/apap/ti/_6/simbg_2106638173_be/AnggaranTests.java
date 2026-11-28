package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-anggaran;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + AnggaranTests.JWT_SECRET,
		"API_KEY=test-only-api-key"
})
@AutoConfigureMockMvc
@Transactional
class AnggaranTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String UNAVAILABLE_MESSAGE = "Layanan sekolah (SIMBG2) tidak tersedia. silakan coba lagi";
	private static final String SEKOLAH_1 = """
			{"id":"SKL0001","npsn":"20100001","namaSekolah":"SD Negeri 01 Depok","jenjang":"SD",
			 "alamat":"Jalan Margonda 1, Depok","statusMitra":"Aktif","operatorSekolahId":null,
			 "updatedAt":"2026-11-20T09:00:00.000+07:00"}
			""";
	private static final String SEKOLAH_3 = """
			{"id":"SKL0003","npsn":"20100003","namaSekolah":"SMP Negeri 03 Bogor","jenjang":"SMP",
			 "alamat":"Jalan Pajajaran 3, Bogor","statusMitra":"Aktif","operatorSekolahId":null,
			 "updatedAt":"2026-11-20T09:00:00.000+07:00"}
			""";
	private static final String NEW_ANGGARAN = """
			{"sekolahId":"SKL0001","startPeriod":"2027-07-01","endPeriod":"2027-12-31",
			 "totalAnggaran":250000000,"status":"AKTIF","description":"Anggaran semester ganjil 2027"}
			""";

	private static HttpServer simbg2;
	private static int simbg2Status;
	private static String simbg2Body;
	private static long simbg2DelayMillis;
	private static final List<String> requestedPaths = new ArrayList<>();
	private static String requestedApiKey;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private AnggaranRepository anggaranRepository;

	@DynamicPropertySource
	static void simbg2Url(DynamicPropertyRegistry registry) {
		registry.add("app.simbg2-service.base-url", () -> "http://localhost:" + simbg2.getAddress().getPort());
	}

	@BeforeAll
	static void startSimbg2() throws IOException {
		simbg2 = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		simbg2.createContext("/", exchange -> {
			requestedPaths.add(exchange.getRequestURI().getPath());
			requestedApiKey = exchange.getRequestHeaders().getFirst("X-API-KEY");
			try {
				Thread.sleep(simbg2DelayMillis);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
			byte[] body = simbg2Body.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
			exchange.sendResponseHeaders(simbg2Status, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		simbg2.start();
	}

	@AfterAll
	static void stopSimbg2() {
		simbg2.stop(0);
	}

	@BeforeEach
	void resetSimbg2() {
		simbg2DelayMillis = 0;
		requestedPaths.clear();
		requestedApiKey = null;
	}

	@Test
	void createsAnAnggaranForASchoolThatExistsInSimbg2() throws Exception {
		respond(200, envelope(SEKOLAH_1));

		mvc.perform(asRole(post("/anggaran"), "KOORDINATOR_BGN").content(NEW_ANGGARAN))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value(201))
				.andExpect(jsonPath("$.data.id").value("ANG0008"))
				.andExpect(jsonPath("$.data.sekolahId").value("SKL0001"))
				.andExpect(jsonPath("$.data.namaSekolah").value("SD Negeri 01 Depok"))
				.andExpect(jsonPath("$.data.startPeriod").value("2027-07-01"))
				.andExpect(jsonPath("$.data.endPeriod").value("2027-12-31"))
				.andExpect(jsonPath("$.data.totalAnggaran").value(250_000_000L))
				.andExpect(jsonPath("$.data.status").value("AKTIF"))
				.andExpect(jsonPath("$.data.totalAllocated").value(0))
				.andExpect(jsonPath("$.data.remainingAmount").value(250_000_000L))
				.andExpect(jsonPath("$.data.createdAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T.+")))
				.andExpect(jsonPath("$.data.updatedAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T.+")));

		assertEquals(List.of("/api/internal/sekolah/SKL0001"), requestedPaths);
		assertEquals("test-only-api-key", requestedApiKey);
		assertEquals(8, anggaranRepository.count());
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1" })
	void rejectsANonPositiveTotalWithoutAskingSimbg2(String totalAnggaran) throws Exception {
		respond(200, envelope(SEKOLAH_1));

		mvc.perform(asRole(post("/anggaran"), "ADMIN").content("""
				{"sekolahId":"SKL0001","startPeriod":"2027-07-01","endPeriod":"2027-12-31",
				 "totalAnggaran":%s,"status":"AKTIF"}
				""".formatted(totalAnggaran)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Total anggaran harus lebih dari 0"));

		assertEquals(List.of(), requestedPaths);
		assertEquals(7, anggaranRepository.count());
	}

	@Test
	void rejectsAnEndBeforeTheStartWithoutAskingSimbg2() throws Exception {
		respond(200, envelope(SEKOLAH_1));

		mvc.perform(asRole(post("/anggaran"), "ADMIN").content("""
				{"sekolahId":"SKL0001","startPeriod":"2027-07-01","endPeriod":"2027-06-30",
				 "totalAnggaran":250000000,"status":"AKTIF"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Akhir periode tidak boleh lebih awal dari mulai periode"));

		assertEquals(List.of(), requestedPaths);
		assertEquals(7, anggaranRepository.count());
	}

	@Test
	void doesNotSaveAnAnggaranForAnUnknownSchool() throws Exception {
		respond(404, """
				{"status":404,"message":"Sekolah tidak ditemukan","timestamp":"2026-11-26T09:00:00.000+07:00","data":null}
				""");

		mvc.perform(asRole(post("/anggaran"), "ADMIN").content(NEW_ANGGARAN))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Sekolah tidak ditemukan: SKL0001"))
				.andExpect(jsonPath("$.data").value(nullValue()));

		assertEquals(7, anggaranRepository.count());
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 500, 503 })
	void doesNotSaveAnAnggaranWhenSimbg2Fails(int simbg2Error) throws Exception {
		respond(simbg2Error, envelope("null"));

		assertCreateUnavailable();
	}

	@Test
	void doesNotSaveAnAnggaranWhenSimbg2TimesOut() throws Exception {
		respond(200, envelope(SEKOLAH_1));
		simbg2DelayMillis = 4000;

		assertCreateUnavailable();
	}

	@ParameterizedTest
	@ValueSource(strings = { "KEPALA_SPPG", "AHLI_GIZI" })
	void onlyAdminAndCoordinatorCreate(String role) throws Exception {
		respond(200, envelope(SEKOLAH_1));

		mvc.perform(asRole(post("/anggaran"), role).content(NEW_ANGGARAN))
				.andExpect(status().isForbidden());

		assertEquals(List.of(), requestedPaths);
		assertEquals(7, anggaranRepository.count());
	}

	@Test
	void rejectsAnInvalidToken() throws Exception {
		mvc.perform(post("/anggaran").header(HttpHeaders.AUTHORIZATION, "Bearer bukan.token.valid")
				.contentType(MediaType.APPLICATION_JSON).content(NEW_ANGGARAN))
				.andExpect(status().isUnauthorized());

		mvc.perform(get("/anggaran").header(HttpHeaders.AUTHORIZATION, "Bearer bukan.token.valid"))
				.andExpect(status().isUnauthorized());

		assertEquals(7, anggaranRepository.count());
	}

	@Test
	void listsAnggaranWithSchoolNamesFromOneSimbg2Request() throws Exception {
		respond(200, envelope("[" + SEKOLAH_1 + "," + SEKOLAH_3 + "]"));

		mvc.perform(asRole(get("/anggaran"), "KEPALA_SPPG"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(7))
				.andExpect(jsonPath("$.data[0].id").value("ANG0001"))
				.andExpect(jsonPath("$.data[0].sekolahId").value("SKL0001"))
				.andExpect(jsonPath("$.data[0].namaSekolah").value("SD Negeri 01 Depok"))
				.andExpect(jsonPath("$.data[0].startPeriod").value("2026-07-01"))
				.andExpect(jsonPath("$.data[0].endPeriod").value("2026-12-31"))
				.andExpect(jsonPath("$.data[0].totalAnggaran").value(500_000_000L))
				.andExpect(jsonPath("$.data[0].status").value("AKTIF"))
				.andExpect(jsonPath("$.data[1].namaSekolah").value(nullValue()))
				.andExpect(jsonPath("$.data[2].namaSekolah").value("SMP Negeri 03 Bogor"))
				.andExpect(jsonPath("$.data[4].namaSekolah").value("SD Negeri 01 Depok"));

		assertEquals(List.of("/api/internal/sekolah"), requestedPaths);
		assertEquals("test-only-api-key", requestedApiKey);
	}

	@Test
	void showsAnggaranDetailWithAllocationAndSchoolName() throws Exception {
		respond(200, envelope(SEKOLAH_3));

		mvc.perform(asRole(get("/anggaran/ANG0003"), "KOORDINATOR_BGN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("ANG0003"))
				.andExpect(jsonPath("$.data.sekolahId").value("SKL0003"))
				.andExpect(jsonPath("$.data.namaSekolah").value("SMP Negeri 03 Bogor"))
				.andExpect(jsonPath("$.data.totalAnggaran").value(520_000_000L))
				.andExpect(jsonPath("$.data.totalAllocated").value(520_000_000L))
				.andExpect(jsonPath("$.data.remainingAmount").value(0));

		assertEquals(List.of("/api/internal/sekolah/SKL0003"), requestedPaths);
	}

	@Test
	void showsAnggaranDetailWithoutSchoolNameWhenTheSchoolIsGoneFromSimbg2() throws Exception {
		respond(404, envelope("null"));

		mvc.perform(asRole(get("/anggaran/ANG0003"), "ADMIN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("ANG0003"))
				.andExpect(jsonPath("$.data.namaSekolah").value(nullValue()));
	}

	@Test
	void returnsNotFoundForAnUnknownAnggaranWithoutAskingSimbg2() throws Exception {
		respond(200, envelope(SEKOLAH_1));

		mvc.perform(asRole(get("/anggaran/ANG0099"), "ADMIN"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Anggaran tidak ditemukan: ANG0099"));

		assertEquals(List.of(), requestedPaths);
	}

	@ParameterizedTest
	@ValueSource(ints = { 500, 503 })
	void readsLocalAnggaranWhenSimbg2Fails(int simbg2Error) throws Exception {
		respond(simbg2Error, envelope("null"));

		assertReadsWithoutSchoolNames();
	}

	@Test
	void readsLocalAnggaranWhenSimbg2TimesOut() throws Exception {
		respond(200, envelope("[" + SEKOLAH_1 + "]"));
		simbg2DelayMillis = 4000;

		assertReadsWithoutSchoolNames();
	}

	private void assertReadsWithoutSchoolNames() throws Exception {
		mvc.perform(asRole(get("/anggaran"), "ADMIN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(7))
				.andExpect(jsonPath("$.data[0].sekolahId").value("SKL0001"))
				.andExpect(jsonPath("$.data[0].namaSekolah").value(nullValue()));

		mvc.perform(asRole(get("/anggaran/ANG0003"), "ADMIN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.sekolahId").value("SKL0003"))
				.andExpect(jsonPath("$.data.totalAllocated").value(520_000_000L))
				.andExpect(jsonPath("$.data.remainingAmount").value(0))
				.andExpect(jsonPath("$.data.namaSekolah").value(nullValue()));
	}

	private void assertCreateUnavailable() throws Exception {
		mvc.perform(asRole(post("/anggaran"), "ADMIN").content(NEW_ANGGARAN))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE))
				.andExpect(jsonPath("$.data").value(nullValue()));

		assertEquals(7, anggaranRepository.count());
	}

	private static void respond(int status, String body) {
		simbg2Status = status;
		simbg2Body = body;
	}

	private static String envelope(String data) {
		return """
				{"status":200,"message":"Success","timestamp":"2026-11-26T09:00:00.000+07:00","data":%s}
				""".formatted(data);
	}

	private static MockHttpServletRequestBuilder asRole(MockHttpServletRequestBuilder request, String role) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject("USR0001")
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", role)
				.claim("dapurId", "DPR0001")
				.build();
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String token = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
	}
}
