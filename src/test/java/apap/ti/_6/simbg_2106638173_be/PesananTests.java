package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-pesanan;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + PesananTests.JWT_SECRET,
		"API_KEY=test-only-api-key"
})
@AutoConfigureMockMvc
@Transactional
class PesananTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String UNAVAILABLE_MESSAGE = "Layanan pesanan pembelian (SIMBG4) tidak tersedia. silakan coba lagi";
	private static final String KEPALA_SPPG_ID = "11111111-1111-4111-8111-111111111111";
	private static final String ADMIN_ID = "22222222-2222-4222-8222-222222222222";

	private static HttpServer simbg4;
	private static int simbg4Status;
	private static String simbg4Body;
	private static long simbg4DelayMillis;
	private static String requestedPath;
	private static String requestedQuery;
	private static String requestedApiKey;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void simbg4Url(DynamicPropertyRegistry registry) {
		registry.add("app.simbg4-service.base-url", () -> "http://localhost:" + simbg4.getAddress().getPort());
	}

	@BeforeAll
	static void startSimbg4() throws IOException {
		simbg4 = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		simbg4.createContext("/", exchange -> {
			requestedPath = exchange.getRequestURI().getPath();
			requestedQuery = exchange.getRequestURI().getQuery();
			requestedApiKey = exchange.getRequestHeaders().getFirst("X-API-KEY");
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
		requestedQuery = null;
		requestedApiKey = null;
	}

	@Test
	void listsReceivedPesananFromSimbg4WithTheItemThatClaimsThem() throws Exception {
		respond(200, envelope(pesanan("PO0001", "DPR0001", "SELESAI", 13_500_000L) + "," + pesanan("PO0006", "DPR0001", "DITUTUP", 7_000_000L)));

		mvc.perform(as(get("/pesanan?dapurId=DPR0001"), "ADMIN", ADMIN_ID, null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].id").value("PO0001"))
				.andExpect(jsonPath("$.data[0].dapurId").value("DPR0001"))
				.andExpect(jsonPath("$.data[0].pemasok.nama").value("CV Tani Makmur"))
				.andExpect(jsonPath("$.data[0].pemasok.email").doesNotExist())
				.andExpect(jsonPath("$.data[0].tanggalPesanan").value("2026-11-20"))
				.andExpect(jsonPath("$.data[0].status").value("SELESAI"))
				.andExpect(jsonPath("$.data[0].detail[0].jumlahDiterima").value(5.5))
				.andExpect(jsonPath("$.data[0].detail[0].hargaSatuan").value(101))
				.andExpect(jsonPath("$.data[0].detail[0].nilaiDiterima").value(556))
				.andExpect(jsonPath("$.data[0].totalNilaiDiterima").value(13_500_000L))
				.andExpect(jsonPath("$.data[0].claimItemId").value("CLI0004"))
				.andExpect(jsonPath("$.data[1].claimItemId").value(nullValue()));

		assertEquals("/api/internal/pesanan", requestedPath);
		assertEquals("dapurId=DPR0001", requestedQuery);
		assertEquals("test-only-api-key", requestedApiKey);
	}

	@Test
	void listsEveryDapurForAdminWithoutFilter() throws Exception {
		respond(200, envelope(""));

		mvc.perform(as(get("/pesanan"), "KOORDINATOR_BGN", ADMIN_ID, null))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(0));

		assertNull(requestedQuery);
	}

	@Test
	void kepalaSppgOnlyListsPesananOfTheirDapur() throws Exception {
		respond(200, envelope(""));

		mvc.perform(as(get("/pesanan?dapurId=DPR0002"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isOk());

		assertEquals("dapurId=DPR0001", requestedQuery);
	}

	@Test
	void showsPesananDetail() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));

		mvc.perform(as(get("/pesanan/PO0006"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("PO0006"))
				.andExpect(jsonPath("$.data.totalNilaiDiterima").value(7_000_000L))
				.andExpect(jsonPath("$.data.claimItemId").value(nullValue()));

		assertEquals("/api/internal/pesanan/PO0006", requestedPath);
		assertEquals("test-only-api-key", requestedApiKey);
	}

	@Test
	void hidesPesananOfAnotherDapurFromKepalaSppg() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0002", "SELESAI", 7_000_000L)));

		mvc.perform(as(get("/pesanan/PO0006"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Pesanan tidak ditemukan: PO0006"));
	}

	@Test
	void returnsNotFoundForAnUnknownPesanan() throws Exception {
		respond(404, "{\"status\":404,\"message\":\"PesananPembelian with id PO0099 not found\",\"data\":[]}");

		mvc.perform(as(get("/pesanan/PO0099"), "ADMIN", ADMIN_ID, null))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Pesanan tidak ditemukan: PO0099"));
	}

	@ParameterizedTest
	@ValueSource(ints = {401, 500, 503})
	void returnsServiceUnavailableWhenSimbg4Fails(int simbg4Error) throws Exception {
		respond(simbg4Error, "{\"status\":" + simbg4Error + ",\"message\":\"Error\",\"data\":[]}");

		mvc.perform(as(get("/pesanan"), "ADMIN", ADMIN_ID, null))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE));
		mvc.perform(as(get("/pesanan/PO0006"), "ADMIN", ADMIN_ID, null))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE));
	}

	@Test
	void returnsServiceUnavailableWhenSimbg4TimesOut() throws Exception {
		respond(200, envelope(""));
		simbg4DelayMillis = 3_500;

		mvc.perform(as(get("/pesanan"), "ADMIN", ADMIN_ID, null))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE));
	}

	@Test
	void pesananIsReadOnlyByClaimRoles() throws Exception {
		mvc.perform(as(get("/pesanan"), "OPERATOR_SEKOLAH", ADMIN_ID, null))
				.andExpect(status().isForbidden());
		mvc.perform(as(get("/pesanan/PO0006"), "PETUGAS_SPPG", ADMIN_ID, "DPR0001"))
				.andExpect(status().isForbidden());
	}

	@Test
	void kepalaSppgClaimsAReceivedPesananOfTheirDapur() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "DITUTUP", 7_000_000L)));

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 6_750_000L))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.dapurId").value("DPR0001"))
				.andExpect(jsonPath("$.data.claimItems[0].pesananId").value("PO0006"))
				.andExpect(jsonPath("$.data.totalClaim").value(6_750_000L));

		assertEquals("/api/internal/pesanan/PO0006", requestedPath);
		mvc.perform(as(get("/pesanan/PO0006"), "ADMIN", ADMIN_ID, null))
				.andExpect(jsonPath("$.data.claimItemId").value("CLI0040"));
	}

	@Test
	void adminChoosesTheDapurOfAProcurementClaim() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));

		mvc.perform(createClaim("ADMIN", null, null, "PO0006", 6_750_000L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pesanan PO0006 bukan milik dapur claim"));
		mvc.perform(createClaim("ADMIN", null, "DPR0001", "PO0006", 6_750_000L))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.dapurId").value("DPR0001"));
	}

	@Test
	void kepalaSppgCannotPickAnotherDapurForTheirClaim() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0002", "SELESAI", 7_000_000L)));

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", "DPR0002", "PO0006", 6_750_000L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pesanan PO0006 bukan milik dapur claim"));
	}

	@Test
	void rejectsPesananThatIsNotReceivedYet() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SEBAGIAN_DITERIMA", 7_000_000L)));

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 6_750_000L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pesanan hanya dapat diklaim saat berstatus SELESAI atau DITUTUP: PO0006 berstatus SEBAGIAN_DITERIMA"));
	}

	@Test
	void limitsTheItemAmountToTheReceivedValue() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 7_000_001L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Nominal claim item tidak boleh melebihi nilai barang diterima pesanan PO0006"));
		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 7_000_000L))
				.andExpect(status().isCreated());
	}

	@Test
	void rateAndAllocationRulesStillApplyBeforeThePesananIsChecked() throws Exception {
		respond(500, "{}");

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 15_000_001L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Harga satuan tidak boleh melebihi tarif maksimum komponen anggaran"));

		assertNull(requestedPath);
	}

	@Test
	void rejectsAPesananThatIsAlreadyClaimed() throws Exception {
		respond(200, envelope(pesanan("PO0001", "DPR0001", "SELESAI", 13_500_000L)));

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0001", 6_750_000L))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Pesanan sudah diklaim: PO0001"));
		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0001", 6_750_000L)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Pesanan sudah diklaim: PO0001"));
		mvc.perform(as(put("/claim/CLM0004/item/CLI0011"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0001", 6_750_000L)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Pesanan sudah diklaim: PO0001"));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void oneClaimCannotUseTheSamePesananTwiceAndNothingIsSaved() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));
		int claimsBefore = count("claim");
		int itemsBefore = count("claim_item");

		mvc.perform(as(post("/claim"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-25","claimItems":[%s,%s]}
				""".formatted(item("PO0006", 3_000_000L), item("PO0006", 3_000_000L))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Pesanan sudah diklaim: PO0006"));

		assertEquals(claimsBefore, count("claim"));
		assertEquals(itemsBefore, count("claim_item"));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void aFailedPesananCheckSavesNeitherTheClaimNorItsOtherItems() throws Exception {
		respond(200, envelope(""));
		simbg4DelayMillis = 3_500;
		int claimsBefore = count("claim");
		int itemsBefore = count("claim_item");

		mvc.perform(as(post("/claim"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content("""
				{"anggaranId":"ANG0001","claimDate":"2026-11-25","claimItems":[
				  {"budgetComponentId":"BGC0002","description":"Pisang","quantity":1,"unitPrice":3500},
				  %s
				]}
				""".formatted(item("PO0006", 6_750_000L))))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value(UNAVAILABLE_MESSAGE));

		respond(404, "{\"status\":404,\"message\":\"Not found\",\"data\":[]}");
		simbg4DelayMillis = 0;
		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0099", 6_750_000L)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Pesanan tidak ditemukan: PO0099"));

		assertEquals(claimsBefore, count("claim"));
		assertEquals(itemsBefore, count("claim_item"));
		assertEquals(57_000_000L, jdbcTemplate.queryForObject("SELECT total_claim FROM claim WHERE id = 'CLM0004'", Long.class));
	}

	@Test
	void anItemKeepsItsOwnPesananWhenItIsChanged() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));
		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0006", 6_750_000L)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("CLI0040"));

		mvc.perform(as(put("/claim/CLM0004/item/CLI0040"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0006", 6_900_000L)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.pesananId").value("PO0006"))
				.andExpect(jsonPath("$.data.amount").value(6_900_000L));
		mvc.perform(as(put("/claim/CLM0004/item/CLI0040"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0006", 7_100_000L)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Nominal claim item tidak boleh melebihi nilai barang diterima pesanan PO0006"));
		mvc.perform(as(get("/claim/CLM0004/item/CLI0040"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001"))
				.andExpect(jsonPath("$.data.amount").value(6_900_000L));
	}

	@Test
	void anItemThatDropsItsPesananReleasesIt() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));
		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0006", 3_000_000L)))
				.andExpect(status().isCreated());

		mvc.perform(as(put("/claim/CLM0004/item/CLI0040"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item(null, 3_000_000L)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.pesananId").value(nullValue()));
		mvc.perform(as(put("/claim/CLM0004/item/CLI0011"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0006", 3_000_000L)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.pesananId").value("PO0006"));
	}

	@Test
	void aCancelledOrFinallyRejectedClaimReleasesItsPesanan() throws Exception {
		respond(200, envelope(pesanan("PO0006", "DPR0001", "SELESAI", 7_000_000L)));
		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("PO0006", 3_000_000L)))
				.andExpect(status().isCreated());
		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 3_000_000L))
				.andExpect(status().isConflict());

		mvc.perform(as(patch("/claim/CLM0004/status"), "ADMIN", ADMIN_ID, null).content("{\"status\":\"DIBATALKAN\"}"))
				.andExpect(status().isOk());

		String claimId = JsonPath.read(mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 3_000_000L))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.data.id");
		mvc.perform(as(get("/claim/CLM0004/item/CLI0040"), "ADMIN", ADMIN_ID, null))
				.andExpect(jsonPath("$.data.pesananId").value("PO0006"));

		for (int rejection = 1; rejection <= 3; rejection++) {
			if (rejection > 1) {
				mvc.perform(as(patch("/claim/" + claimId + "/status"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content("{\"status\":\"DIAJUKAN\"}"))
						.andExpect(status().isOk());
			}
			mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 3_000_000L))
					.andExpect(status().isConflict());
			mvc.perform(as(patch("/claim/" + claimId + "/status"), "KOORDINATOR_BGN", ADMIN_ID, null).content("""
					{"status":"DITOLAK","rejectedReason":"Nota tidak terbaca"}
					"""))
					.andExpect(status().isOk());
		}

		mvc.perform(createClaim("KEPALA_SPPG", "DPR0001", null, "PO0006", 3_000_000L))
				.andExpect(status().isCreated());
	}

	@Test
	void claimsWithoutPesananDoNotDependOnSimbg4() throws Exception {
		respond(500, "{}");

		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item(null, 3_000_000L)))
				.andExpect(status().isCreated());
		mvc.perform(as(put("/claim/CLM0004/item/CLI0011"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item(null, 3_000_000L)))
				.andExpect(status().isOk());

		assertNull(requestedPath);
	}

	@Test
	void rejectsABlankPesananId() throws Exception {
		mvc.perform(as(post("/claim/CLM0004/item"), "KEPALA_SPPG", KEPALA_SPPG_ID, "DPR0001").content(item("", 6_750_000L)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pesanan tidak boleh kosong atau berisi spasi"));
	}

	private static MockHttpServletRequestBuilder createClaim(String role, String tokenDapurId, String requestDapurId, String pesananId, long unitPrice) {
		String dapurField = requestDapurId == null ? "" : "\"dapurId\":\"" + requestDapurId + "\",";
		return as(post("/claim"), role, role.equals("ADMIN") ? ADMIN_ID : KEPALA_SPPG_ID, tokenDapurId).content("""
				{"anggaranId":"ANG0001",%s"claimDate":"2026-11-25","claimItems":[%s]}
				""".formatted(dapurField, item(pesananId, unitPrice)));
	}

	private static String item(String pesananId, long unitPrice) {
		String pesananField = pesananId == null ? "" : ",\"pesananId\":\"" + pesananId + "\"";
		return """
				{"budgetComponentId":"BGC0005","description":"Pembelian beras 500 kg","quantity":1,"unitPrice":%d%s}
				""".formatted(unitPrice, pesananField);
	}

	private int count(String table) {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
	}

	private static void respond(int status, String body) {
		simbg4Status = status;
		simbg4Body = body;
	}

	private static String envelope(String data) {
		return "{\"status\":200,\"message\":\"Success\",\"timestamp\":\"2026-11-25T10:00:00.123456789+07:00\",\"data\":[" + data + "]}";
	}

	private static String pesanan(String id, String dapurId, String status, long totalNilaiDiterima) {
		return """
				{"id":"%s","dapurId":"%s",
				 "pemasok":{"id":"SUP0001","nama":"CV Tani Makmur","alamat":"Bogor","telepon":"0812","email":"tani@example.com","status":"AKTIF"},
				 "tanggalPesanan":"2026-11-20","status":"%s",
				 "detail":[{"id":"DPO0001","bahanBakuId":"BHN0001","namaBahan":"Beras","jumlahDiterima":5.5,"hargaSatuan":101,"nilaiDiterima":556}],
				 "totalNilaiDiterima":%d}
				""".formatted(id, dapurId, status, totalNilaiDiterima);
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
