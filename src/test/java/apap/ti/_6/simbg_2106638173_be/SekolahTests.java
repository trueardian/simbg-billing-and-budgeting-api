package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-sekolah;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + SekolahTests.JWT_SECRET,
		"API_KEY=test-only-api-key"
})
@AutoConfigureMockMvc
class SekolahTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String UNAVAILABLE_MESSAGE = "Layanan sekolah (SIMBG2) tidak tersedia. silakan coba lagi";
	private static final String SEKOLAH = """
			{"id":"SKL0001","npsn":"20100001","namaSekolah":"SD Negeri 01 Depok","jenjang":"SD",
			 "alamat":"Jalan Margonda 1, Depok","statusMitra":"Aktif","operatorSekolahId":null,
			 "updatedAt":"2026-11-20T09:00:00.000+07:00"}
			""";

	private static HttpServer simbg2;
	private static int simbg2Status;
	private static String simbg2Body;
	private static long simbg2DelayMillis;
	private static String requestedPath;
	private static String requestedApiKey;

	@Autowired
	private MockMvc mvc;

	@DynamicPropertySource
	static void simbg2Url(DynamicPropertyRegistry registry) {
		registry.add("app.simbg2-service.base-url", () -> "http://localhost:" + simbg2.getAddress().getPort());
	}

	@BeforeAll
	static void startSimbg2() throws IOException {
		simbg2 = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		simbg2.createContext("/", exchange -> {
			requestedPath = exchange.getRequestURI().getPath();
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
		requestedPath = null;
		requestedApiKey = null;
	}

	@Test
	void listsTheSchoolsFromSimbg2() throws Exception {
		respond(200, envelope("[" + SEKOLAH + "]"));

		mvc.perform(asAdmin(get("/sekolah")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].id").value("SKL0001"))
				.andExpect(jsonPath("$.data[0].namaSekolah").value("SD Negeri 01 Depok"))
				.andExpect(jsonPath("$.data[0].jenjang").value("SD"))
				.andExpect(jsonPath("$.data[0].alamat").value("Jalan Margonda 1, Depok"))
				.andExpect(jsonPath("$.data[0].npsn").doesNotExist());

		assertEquals("/api/internal/sekolah", requestedPath);
		assertEquals("test-only-api-key", requestedApiKey);
	}

	@Test
	void listsNoSchoolsWhenSimbg2HasNone() throws Exception {
		respond(200, envelope("[]"));

		mvc.perform(asAdmin(get("/sekolah")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").value(empty()));
	}

	@Test
	void showsOneSchoolFromSimbg2() throws Exception {
		respond(200, envelope(SEKOLAH));

		mvc.perform(asAdmin(get("/sekolah/SKL0001")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("SKL0001"))
				.andExpect(jsonPath("$.data.namaSekolah").value("SD Negeri 01 Depok"))
				.andExpect(jsonPath("$.data.jenjang").value("SD"))
				.andExpect(jsonPath("$.data.alamat").value("Jalan Margonda 1, Depok"));

		assertEquals("/api/internal/sekolah/SKL0001", requestedPath);
		assertEquals("test-only-api-key", requestedApiKey);
	}

	@Test
	void returnsNotFoundForAnUnknownSchool() throws Exception {
		respond(404, """
				{"status":404,"message":"Sekolah tidak ditemukan","timestamp":"2026-11-26T09:00:00.000+07:00","data":null}
				""");

		mvc.perform(asAdmin(get("/sekolah/SKL0099")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Sekolah tidak ditemukan: SKL0099"))
				.andExpect(jsonPath("$.data").value(nullValue()));
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 500, 503 })
	void returnsUnavailableWhenSimbg2RejectsOrFails(int simbg2Error) throws Exception {
		respond(simbg2Error, envelope("null"));

		assertUnavailable("/sekolah");
		assertUnavailable("/sekolah/SKL0001");
	}

	@Test
	void returnsUnavailableWhenTheSchoolListEndpointIsMissing() throws Exception {
		respond(404, envelope("null"));

		assertUnavailable("/sekolah");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "bukan json", "{\"status\":200,\"message\":\"Success\",\"data\":null}" })
	void returnsUnavailableForAnUnusableResponse(String body) throws Exception {
		respond(200, body);

		assertUnavailable("/sekolah");
		assertUnavailable("/sekolah/SKL0001");
	}

	@ParameterizedTest
	@ValueSource(strings = { "/sekolah", "/sekolah/SKL0001" })
	void returnsUnavailableWhenSimbg2TimesOut(String path) throws Exception {
		respond(200, envelope("[]"));
		simbg2DelayMillis = 4000;

		assertUnavailable(path);
	}

	private void assertUnavailable(String path) throws Exception {
		mvc.perform(asAdmin(get(path)))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE))
				.andExpect(jsonPath("$.data").value(nullValue()));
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

	private static MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject("USR0001")
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", "ADMIN")
				.build();
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String token = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
	}
}
