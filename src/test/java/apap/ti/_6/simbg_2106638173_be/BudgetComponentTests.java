package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
		"spring.datasource.url=jdbc:h2:mem:simbg-budget-component;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + BudgetComponentTests.JWT_SECRET
})
@AutoConfigureMockMvc
@Transactional
class BudgetComponentTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String UNAVAILABLE_MESSAGE = "Layanan bahan baku (SIMBG4) tidak tersedia. silakan coba lagi";
	private static final String TELUR_AYAM = """
			{"id":"BHN0005","nama":"Telur Ayam","kategori":"Protein Hewani","satuan":"BUTIR","stokMinimum":100.0,"status":"AKTIF"}
			""";
	private static final String IKAN_KEMBUNG_AKTIF = """
			{"id":"BHN0006","nama":"Ikan Kembung Segar","kategori":"Protein Hewani","satuan":"GRAM","stokMinimum":0.0,"status":"AKTIF"}
			""";
	private static final String IKAN_KEMBUNG_NONAKTIF = """
			{"id":"BHN0006","nama":"Ikan Kembung Segar","kategori":"Protein Hewani","satuan":"GRAM","stokMinimum":0.0,"status":"NONAKTIF"}
			""";
	private static final String MINYAK_SAMIN_NONAKTIF = """
			{"id":"BHN0013","nama":"Minyak Samin Kadaluarsa","kategori":"Lemak","satuan":"MILILITER","stokMinimum":0.0,"status":"NONAKTIF"}
			""";

	private static HttpServer simbg4;
	private static int simbg4Status;
	private static String simbg4Body;
	private static long simbg4DelayMillis;
	private static String requestedPath;
	private static String requestedAuthorization;

	@Autowired
	private MockMvc mvc;

	@DynamicPropertySource
	static void simbg4Url(DynamicPropertyRegistry registry) {
		registry.add("app.simbg4-service.base-url", () -> "http://localhost:" + simbg4.getAddress().getPort());
	}

	@BeforeAll
	static void startSimbg4() throws IOException {
		simbg4 = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		simbg4.createContext("/", exchange -> {
			requestedPath = exchange.getRequestURI().getPath();
			requestedAuthorization = exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION);
			try {
				Thread.sleep(simbg4DelayMillis);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
			byte[] body = simbg4Body.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
			exchange.sendResponseHeaders(simbg4Status, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		simbg4.start();
	}

	@AfterAll
	static void stopSimbg4() {
		simbg4.stop(0);
	}

	@BeforeEach
	void resetSimbg4() {
		simbg4DelayMillis = 0;
		requestedPath = null;
		requestedAuthorization = null;
	}

	@Test
	void createsAComponentNamedAfterTheBahanBaku() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM, MINYAK_SAMIN_NONAKTIF));
		String token = adminToken();

		mvc.perform(json(post("/anggaran/ANG0004/komponen"), token, """
				{"bahanBakuId":"BHN0005","componentName":"Nama bebas","allocatedAmount":5000000,"maxRate":2500000,
				 "rateBasis":"TOTAL","description":"Telur untuk lauk"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("BGC0020"))
				.andExpect(jsonPath("$.data.anggaranId").value("ANG0004"))
				.andExpect(jsonPath("$.data.bahanBakuId").value("BHN0005"))
				.andExpect(jsonPath("$.data.componentName").value("Telur Ayam"))
				.andExpect(jsonPath("$.data.allocatedAmount").value(5_000_000))
				.andExpect(jsonPath("$.data.usedAmount").value(0));

		assertEquals("/api/bahan", requestedPath);
		assertEquals("Bearer " + token, requestedAuthorization);
	}

	@Test
	void updateRenamesTheComponentAfterTheChosenBahanBaku() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM, IKAN_KEMBUNG_AKTIF));

		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), """
				{"bahanBakuId":"BHN0005","allocatedAmount":15000000,"maxRate":15000000,"rateBasis":"TOTAL"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.bahanBakuId").value("BHN0005"))
				.andExpect(jsonPath("$.data.componentName").value("Telur Ayam"));

		assertEquals("/api/bahan", requestedPath);
	}

	@Test
	void rejectsAnUnknownBahanBakuWithoutSaving() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM));

		mvc.perform(json(post("/anggaran/ANG0004/komponen"), adminToken(), component("BHN0099")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Bahan baku tidak ditemukan: BHN0099"))
				.andExpect(jsonPath("$.data").value(nullValue()));
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), ikanKembungUpdate("BHN0099")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Bahan baku tidak ditemukan: BHN0099"));

		assertNoComponentOnAnggaran4();
		assertIkanKembungUnchanged();
	}

	@Test
	void rejectsANonaktifBahanBakuWithoutSaving() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM, MINYAK_SAMIN_NONAKTIF));

		mvc.perform(json(post("/anggaran/ANG0004/komponen"), adminToken(), component("BHN0013")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Bahan baku nonaktif tidak dapat dipilih: BHN0013"));
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), ikanKembungUpdate("BHN0013")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Bahan baku nonaktif tidak dapat dipilih: BHN0013"));

		assertNoComponentOnAnggaran4();
		assertIkanKembungUnchanged();
	}

	@Test
	void aComponentCanKeepItsBahanBakuAfterItBecomesNonaktif() throws Exception {
		respond(200, bahanBakuList(IKAN_KEMBUNG_NONAKTIF));

		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), """
				{"bahanBakuId":"BHN0006","allocatedAmount":14000000,"maxRate":15000000,"rateBasis":"TOTAL"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.bahanBakuId").value("BHN0006"))
				.andExpect(jsonPath("$.data.componentName").value("Ikan Kembung Segar"))
				.andExpect(jsonPath("$.data.allocatedAmount").value(14_000_000));
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 403, 404, 500, 503 })
	void returnsUnavailableWhenSimbg4RejectsOrFails(int simbg4Error) throws Exception {
		respond(simbg4Error, """
				{"status":%d,"message":"Gagal","timestamp":"2026-11-26T09:00:00.123456789+07:00","data":[]}
				""".formatted(simbg4Error));

		assertUnavailableWithoutSaving();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "bukan json", "{\"status\":200,\"message\":\"Success\",\"data\":null}" })
	void returnsUnavailableForAnUnusableResponse(String body) throws Exception {
		respond(200, body);

		assertUnavailableWithoutSaving();
	}

	@Test
	void returnsUnavailableWhenSimbg4TimesOut() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM));
		simbg4DelayMillis = 4000;

		assertUnavailableWithoutSaving();
	}

	@Test
	void listAndDetailReadLocalDataWithoutSimbg4() throws Exception {
		respond(503, "");

		mvc.perform(json(get("/anggaran/ANG0001/komponen"), adminToken(), null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(5))
				.andExpect(jsonPath("$.data[3].id").value("BGC0004"))
				.andExpect(jsonPath("$.data[3].componentName").value("Ikan Kembung Segar"))
				.andExpect(jsonPath("$.data[3].bahanBakuId").value("BHN0006"));
		mvc.perform(json(get("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.componentName").value("Ikan Kembung Segar"));

		assertNull(requestedPath);
	}

	@Test
	void unknownAnggaranOrComponentIsRejectedBeforeCallingSimbg4() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM));

		mvc.perform(json(post("/anggaran/ANG0099/komponen"), adminToken(), component("BHN0005")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Anggaran tidak ditemukan: ANG0099"));
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0099"), adminToken(), component("BHN0005")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Budget component tidak ditemukan: BGC0099"));

		assertNull(requestedPath);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"allocatedAmount\":1000,\"maxRate\":100,\"rateBasis\":\"TOTAL\"}",
			"{\"bahanBakuId\":\" \",\"allocatedAmount\":1000,\"maxRate\":100,\"rateBasis\":\"TOTAL\"}",
			"{\"bahanBakuId\":\"BHN0005\",\"allocatedAmount\":1000,\"maxRate\":100,\"rateBasis\":\"PER_BULAN\"}",
			"{\"bahanBakuId\":\"BHN0005\",\"allocatedAmount\":0,\"maxRate\":100,\"rateBasis\":\"TOTAL\"}"
	})
	void invalidBodiesAreRejectedBeforeCallingSimbg4(String body) throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM));

		mvc.perform(json(post("/anggaran/ANG0004/komponen"), adminToken(), body))
				.andExpect(status().isBadRequest());
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), body))
				.andExpect(status().isBadRequest());

		assertNull(requestedPath);
	}

	@Test
	void allocationRulesStillApply() throws Exception {
		respond(200, bahanBakuList(TELUR_AYAM, """
				{"id":"BHN0012","nama":"Pisang Ambon","kategori":"Buah","satuan":"BUTIR","stokMinimum":0.0,"status":"AKTIF"}
				"""));

		mvc.perform(json(post("/anggaran/ANG0003/komponen"), adminToken(), component("BHN0005")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Total alokasi komponen tidak boleh melebihi total anggaran"));
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0002"), adminToken(), """
				{"bahanBakuId":"BHN0012","allocatedAmount":55999999,"maxRate":4000,"rateBasis":"PER_PORSI"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message")
						.value("Alokasi komponen tidak boleh lebih kecil dari total claim item yang sudah menggunakan komponen tersebut"));
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0002"), adminToken(), """
				{"bahanBakuId":"BHN0012","allocatedAmount":56000000,"maxRate":4000,"rateBasis":"PER_PORSI"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.remainingAmount").value(0));
	}

	private void assertUnavailableWithoutSaving() throws Exception {
		mvc.perform(json(post("/anggaran/ANG0004/komponen"), adminToken(), component("BHN0005")))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE))
				.andExpect(jsonPath("$.data").value(nullValue()));
		mvc.perform(json(put("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), ikanKembungUpdate("BHN0005")))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE));

		assertNoComponentOnAnggaran4();
		assertIkanKembungUnchanged();
	}

	private void assertNoComponentOnAnggaran4() throws Exception {
		mvc.perform(json(get("/anggaran/ANG0004/komponen"), adminToken(), null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(0));
	}

	private void assertIkanKembungUnchanged() throws Exception {
		mvc.perform(json(get("/anggaran/ANG0001/komponen/BGC0004"), adminToken(), null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.bahanBakuId").value("BHN0006"))
				.andExpect(jsonPath("$.data.componentName").value("Ikan Kembung Segar"))
				.andExpect(jsonPath("$.data.allocatedAmount").value(15_000_000));
	}

	private static String component(String bahanBakuId) {
		return """
				{"bahanBakuId":"%s","allocatedAmount":1000000,"maxRate":1000000,"rateBasis":"TOTAL"}
				""".formatted(bahanBakuId);
	}

	private static String ikanKembungUpdate(String bahanBakuId) {
		return """
				{"bahanBakuId":"%s","allocatedAmount":14000000,"maxRate":15000000,"rateBasis":"TOTAL"}
				""".formatted(bahanBakuId);
	}

	private static void respond(int status, String body) {
		simbg4Status = status;
		simbg4Body = body;
	}

	private static String bahanBakuList(String... bahanBaku) {
		return """
				{"status":200,"message":"Success","timestamp":"2026-11-26T09:00:00.123456789+07:00","data":[%s]}
				""".formatted(String.join(",", bahanBaku));
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String token, String body) {
		request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
		if (body != null) {
			request.contentType(MediaType.APPLICATION_JSON).content(body);
		}
		return request;
	}

	private static String adminToken() {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject("USR0001")
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", "ADMIN")
				.build();
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		return NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}
}
