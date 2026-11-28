package apap.ti._6.simbg_2106638173_be;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import apap.ti._6.simbg_2106638173_be.repositories.DendaInsidenRepository;
import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@Import(LegacyFixture.class)
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-denda;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=" + DendaInsidenTests.JWT_SECRET,
		"API_KEY=test-only-api-key"
})
@AutoConfigureMockMvc
@Transactional
class DendaInsidenTests {

	static final String JWT_SECRET = "test-only-simbg5-signing-secret-32-bytes";
	private static final String OPERATOR = "USR0007";
	private static final String LAPORAN_UNAVAILABLE = "Layanan laporan insiden (SIMBG2) tidak tersedia. silakan coba lagi";
	private static final String SEKOLAH_UNAVAILABLE = "Layanan sekolah (SIMBG2) tidak tersedia. silakan coba lagi";
	private static final String NEW_DENDA = """
			{"laporanInsidenId":"INS0002","jenisDenda":"Keracunan Makanan","nominal":7500000,
			 "alasanPenetapan":"12 siswa dirawat setelah makan siang"}
			""";

	private static HttpServer simbg2;
	private static final Map<String, Integer> statusByPath = new HashMap<>();
	private static final Map<String, String> bodyByPath = new HashMap<>();
	private static final List<String> requests = Collections.synchronizedList(new ArrayList<>());
	private static final List<String> apiKeys = Collections.synchronizedList(new ArrayList<>());
	private static long simbg2DelayMillis;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private DendaInsidenRepository dendaInsidenRepository;

	@DynamicPropertySource
	static void simbg2Url(DynamicPropertyRegistry registry) {
		registry.add("app.simbg2-service.base-url", () -> "http://localhost:" + simbg2.getAddress().getPort());
	}

	@BeforeAll
	static void startSimbg2() throws IOException {
		simbg2 = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		simbg2.createContext("/", exchange -> {
			String path = exchange.getRequestURI().getPath();
			requests.add(exchange.getRequestURI().toString());
			apiKeys.add(exchange.getRequestHeaders().getFirst("X-API-KEY"));
			try {
				Thread.sleep(simbg2DelayMillis);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
			int status = statusByPath.getOrDefault(path, 404);
			byte[] body = bodyByPath.getOrDefault(path, """
					{"status":404,"message":"Laporan insiden tidak ditemukan","data":null}
					""").getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
			exchange.sendResponseHeaders(status, body.length);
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
		statusByPath.clear();
		bodyByPath.clear();
		requests.clear();
		apiKeys.clear();
		simbg2DelayMillis = 0;

		List<String> laporanList = List.of(
				laporan("INS0001", "SKL0001", "DITINJAU"),
				laporan("INS0002", "SKL0002", "DITINJAU"),
				laporan("INS0003", "SKL0002", "SELESAI"),
				laporan("INS0005", "SKL0002", "DILAPORKAN"),
				laporan("INS0007", "SKL0003", "SELESAI"));
		respond("/api/internal/insiden", 200, envelope("[" + String.join(",", laporanList) + "]"));
		for (String laporan : laporanList) {
			String id = JsonPath.read(laporan, "$.id");
			respond("/api/internal/insiden/" + id, 200, envelope(laporan));
		}
		respond("/api/internal/sekolah", 200, envelope("""
				[{"id":"SKL0002","namaSekolah":"SD Negeri 02 Depok","jenjang":"SD","alamat":"Jalan Juanda 2, Depok",
				  "operatorSekolahId":"USR0007"}]
				"""));
	}

	@Test
	void listsLaporanFromSimbg2AndMarksWhichCanBeFined() throws Exception {
		mvc.perform(as("ADMIN", "USR0001", get("/insiden")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].id").value(contains("INS0001", "INS0002", "INS0003", "INS0005", "INS0007")))
				.andExpect(jsonPath("$.data[1].sekolahId").value("SKL0002"))
				.andExpect(jsonPath("$.data[1].namaSekolah").value("Sekolah SKL0002"))
				.andExpect(jsonPath("$.data[1].jenis").value("KERACUNAN"))
				.andExpect(jsonPath("$.data[1].tanggalKejadian").value("2026-11-10"))
				.andExpect(jsonPath("$.data[1].deskripsi").value("Deskripsi INS0002"))
				.andExpect(jsonPath("$.data[1].status").value("DITINJAU"))
				.andExpect(jsonPath("$.data[0].dendaId").value("DND0001"))
				.andExpect(jsonPath("$.data[*].dapatDidenda").value(contains(false, true, false, false, true)));

		assertEquals(List.of("/api/internal/insiden"), requests);
		assertEquals(List.of("test-only-api-key"), apiKeys);
	}

	@Test
	void anOperatorSeesOnlyLaporanOfTheSchoolsTheyOperate() throws Exception {
		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/insiden")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].id").value(contains("INS0002", "INS0003", "INS0005")));

		assertTrue(requests.contains("/api/internal/sekolah?operatorSekolahId=USR0007"));
	}

	@Test
	void anOperatorCannotOpenLaporanOfAnotherSchool() throws Exception {
		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/insiden/INS0001")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Laporan insiden tidak ditemukan: INS0001"));

		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/insiden/INS0002")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("INS0002"))
				.andExpect(jsonPath("$.data.dapatDidenda").value(true));
	}

	@Test
	void returnsNotFoundForAnUnknownLaporan() throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", get("/insiden/INS0099")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Laporan insiden tidak ditemukan: INS0099"));
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 500, 503 })
	void returnsUnavailableWhenSimbg2FailsToGiveLaporan(int simbg2Error) throws Exception {
		respond("/api/internal/insiden", simbg2Error, envelope("null"));
		respond("/api/internal/insiden/INS0002", simbg2Error, envelope("null"));

		assertUnavailable(mvc.perform(as("ADMIN", "USR0001", get("/insiden"))), LAPORAN_UNAVAILABLE);
		assertUnavailable(mvc.perform(as("ADMIN", "USR0001", get("/insiden/INS0002"))), LAPORAN_UNAVAILABLE);
	}

	@Test
	void returnsUnavailableWhenSimbg2TimesOutGivingLaporan() throws Exception {
		simbg2DelayMillis = 4000;

		assertUnavailable(mvc.perform(as("ADMIN", "USR0001", get("/insiden/INS0002"))), LAPORAN_UNAVAILABLE);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/insiden", "/insiden/INS0001", "/denda", "/denda/DND0001" })
	void kepalaSppgCannotReadLaporanOrDenda(String path) throws Exception {
		mvc.perform(as("KEPALA_SPPG", "USR0004", get(path)))
				.andExpect(status().isForbidden());
	}

	@Test
	void aCoordinatorSetsADendaFromAnEligibleLaporan() throws Exception {
		String response = mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content("""
				{"laporanInsidenId":"INS0002","jenisDenda":"Keracunan Makanan","nominal":7500000,
				 "alasanPenetapan":"12 siswa dirawat setelah makan siang","sekolahId":"SKL0099","status":"LUNAS",
				 "ditetapkanOleh":"USR0001","ditetapkanAt":"2020-01-01T00:00:00"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value("DND0005"))
				.andExpect(jsonPath("$.data.laporanInsidenId").value("INS0002"))
				.andExpect(jsonPath("$.data.sekolahId").value("SKL0002"))
				.andExpect(jsonPath("$.data.jenisDenda").value("Keracunan Makanan"))
				.andExpect(jsonPath("$.data.nominal").value(7_500_000))
				.andExpect(jsonPath("$.data.alasanPenetapan").value("12 siswa dirawat setelah makan siang"))
				.andExpect(jsonPath("$.data.status").value("DITETAPKAN"))
				.andExpect(jsonPath("$.data.ditetapkanOleh").value("USR0003"))
				.andExpect(jsonPath("$.data.laporanInsiden.id").value("INS0002"))
				.andExpect(jsonPath("$.data.laporanInsiden.dendaId").value("DND0005"))
				.andExpect(jsonPath("$.data.laporanInsiden.dapatDidenda").value(false))
				.andReturn().getResponse().getContentAsString();

		LocalDateTime ditetapkanAt = LocalDateTime.parse(JsonPath.read(response, "$.data.ditetapkanAt"));
		assertTrue(Duration.between(ditetapkanAt, LocalDateTime.now()).abs().toMinutes() < 1);
		assertEquals(List.of("/api/internal/insiden/INS0002"), requests);
		DendaInsiden saved = dendaInsidenRepository.findById("DND0005").orElseThrow();
		assertEquals("SKL0002", saved.getSekolahId());
		assertEquals("USR0003", saved.getDitetapkanOleh());
	}

	@Test
	void anAdminAlsoSetsADenda() throws Exception {
		mvc.perform(as("ADMIN", "USR0001", post("/denda")).content(NEW_DENDA))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.ditetapkanOleh").value("USR0001"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "OPERATOR_SEKOLAH", "KEPALA_SPPG" })
	void otherRolesCannotSetADenda(String role) throws Exception {
		mvc.perform(as(role, OPERATOR, post("/denda")).content(NEW_DENDA))
				.andExpect(status().isForbidden());

		assertEquals(4, dendaInsidenRepository.count());
		assertEquals(List.of(), requests);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"laporanInsidenId\":\"INS0002\",\"jenisDenda\":\"Alergi\",\"nominal\":0,\"alasanPenetapan\":\"Alasan\"}",
			"{\"laporanInsidenId\":\"INS0002\",\"jenisDenda\":\"Alergi\",\"nominal\":-1,\"alasanPenetapan\":\"Alasan\"}",
			"{\"laporanInsidenId\":\"INS0002\",\"jenisDenda\":\"Alergi\",\"alasanPenetapan\":\"Alasan\"}",
			"{\"laporanInsidenId\":\"INS0002\",\"jenisDenda\":\"Alergi\",\"nominal\":1000,\"alasanPenetapan\":\" \"}",
			"{\"laporanInsidenId\":\"INS0002\",\"nominal\":1000,\"alasanPenetapan\":\"Alasan\"}",
			"{\"jenisDenda\":\"Alergi\",\"nominal\":1000,\"alasanPenetapan\":\"Alasan\"}"
	})
	void rejectsAnInvalidDendaWithoutAskingSimbg2(String body) throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content(body))
				.andExpect(status().isBadRequest());

		assertEquals(4, dendaInsidenRepository.count());
		assertEquals(List.of(), requests);
	}

	@Test
	void aLaporanCannotBeFinedTwice() throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content("""
				{"laporanInsidenId":"INS0001","jenisDenda":"Alergi","nominal":1000,"alasanPenetapan":"Alasan"}
				"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Laporan insiden sudah memiliki denda: INS0001"));

		assertEquals(4, dendaInsidenRepository.count());
	}

	@Test
	void aCancelledDendaStillBlocksANewDendaForItsLaporan() throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content("""
				{"laporanInsidenId":"INS0004","jenisDenda":"Alergi","nominal":1000,"alasanPenetapan":"Alasan"}
				"""))
				.andExpect(status().isConflict());
	}

	@Test
	void aLaporanThatIsOnlyReportedCannotBeFined() throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content("""
				{"laporanInsidenId":"INS0005","jenisDenda":"Alergi","nominal":1000,"alasanPenetapan":"Alasan"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(
						"Denda hanya dapat ditetapkan untuk laporan insiden berstatus DITINJAU atau SELESAI: INS0005 berstatus DILAPORKAN"));

		assertEquals(4, dendaInsidenRepository.count());
	}

	@Test
	void doesNotSaveADendaForAnUnknownLaporan() throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content("""
				{"laporanInsidenId":"INS0099","jenisDenda":"Alergi","nominal":1000,"alasanPenetapan":"Alasan"}
				"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Laporan insiden tidak ditemukan: INS0099"));

		assertEquals(4, dendaInsidenRepository.count());
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 500, 503 })
	void doesNotSaveADendaWhenSimbg2Fails(int simbg2Error) throws Exception {
		respond("/api/internal/insiden/INS0002", simbg2Error, envelope("null"));

		assertUnavailable(mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content(NEW_DENDA)), LAPORAN_UNAVAILABLE);
		assertEquals(4, dendaInsidenRepository.count());
	}

	@Test
	void doesNotSaveADendaWhenSimbg2TimesOut() throws Exception {
		simbg2DelayMillis = 4000;

		assertUnavailable(mvc.perform(as("KOORDINATOR_BGN", "USR0003", post("/denda")).content(NEW_DENDA)), LAPORAN_UNAVAILABLE);
		assertEquals(4, dendaInsidenRepository.count());
	}

	@Test
	void listsDendaWithTheirSourceLaporan() throws Exception {
		mvc.perform(as("KOORDINATOR_BGN", "USR0003", get("/denda")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].id").value(contains("DND0001", "DND0002", "DND0003", "DND0004")))
				.andExpect(jsonPath("$.data[0].laporanInsidenId").value("INS0001"))
				.andExpect(jsonPath("$.data[0].sekolahId").value("SKL0001"))
				.andExpect(jsonPath("$.data[0].jenisDenda").value("Kualitas Makanan"))
				.andExpect(jsonPath("$.data[0].nominal").value(2_500_000))
				.andExpect(jsonPath("$.data[0].status").value("DITETAPKAN"))
				.andExpect(jsonPath("$.data[0].ditetapkanAt").value("2026-10-16T10:00:00.000000"))
				.andExpect(jsonPath("$.data[0].laporanInsiden.deskripsi").value("Deskripsi INS0001"))
				.andExpect(jsonPath("$.data[0].laporanInsiden.dendaId").value("DND0001"))
				.andExpect(jsonPath("$.data[2].laporanInsiden").value(nullValue()));

		assertEquals(List.of("/api/internal/insiden"), requests);
	}

	@Test
	void listsAndShowsLocalDendaWhenSimbg2Fails() throws Exception {
		respond("/api/internal/insiden", 500, envelope("null"));
		respond("/api/internal/insiden/INS0001", 500, envelope("null"));

		mvc.perform(as("ADMIN", "USR0001", get("/denda")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(4))
				.andExpect(jsonPath("$.data[0].laporanInsiden").value(nullValue()));

		mvc.perform(as("ADMIN", "USR0001", get("/denda/DND0001")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("DND0001"))
				.andExpect(jsonPath("$.data.laporanInsiden").value(nullValue()));
	}

	@Test
	void showsADendaWithItsSourceLaporan() throws Exception {
		mvc.perform(as("ADMIN", "USR0001", get("/denda/DND0001")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value("DND0001"))
				.andExpect(jsonPath("$.data.alasanPenetapan").value("Lauk basi ditemukan pada distribusi makan siang 14 Oktober 2026"))
				.andExpect(jsonPath("$.data.ditetapkanOleh").value("USR0003"))
				.andExpect(jsonPath("$.data.laporanInsiden.id").value("INS0001"))
				.andExpect(jsonPath("$.data.laporanInsiden.tingkatKeparahan").value("SEDANG"));
	}

	@Test
	void returnsNotFoundForAnUnknownDenda() throws Exception {
		mvc.perform(as("ADMIN", "USR0001", get("/denda/DND0099")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Denda insiden tidak ditemukan: DND0099"));
	}

	@Test
	void anOperatorSeesOnlyDendaOfTheSchoolsTheyOperate() throws Exception {
		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/denda")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].id").value(contains("DND0002")));

		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/denda/DND0002")))
				.andExpect(status().isOk());

		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/denda/DND0001")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Denda insiden tidak ditemukan: DND0001"));
	}

	@Test
	void anOperatorGetsUnavailableWhenTheirSchoolsCannotBeRead() throws Exception {
		respond("/api/internal/sekolah", 500, envelope("null"));

		assertUnavailable(mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/denda"))), SEKOLAH_UNAVAILABLE);
		assertUnavailable(mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/denda/DND0002"))), SEKOLAH_UNAVAILABLE);
		assertUnavailable(mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, get("/insiden"))), SEKOLAH_UNAVAILABLE);
	}

	@Test
	void aCoordinatorMarksADendaAsPaidOnce() throws Exception {
		String response = mvc.perform(as("KOORDINATOR_BGN", "USR0003", patch("/denda/DND0001/status")).content("""
				{"status":"LUNAS"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("LUNAS"))
				.andExpect(jsonPath("$.data.statusDiubahOleh").value("USR0003"))
				.andExpect(jsonPath("$.data.alasanPembatalan").value(nullValue()))
				.andReturn().getResponse().getContentAsString();

		LocalDateTime statusDiubahAt = LocalDateTime.parse(JsonPath.read(response, "$.data.statusDiubahAt"));
		assertTrue(Duration.between(statusDiubahAt, LocalDateTime.now()).abs().toMinutes() < 1);

		mvc.perform(as("ADMIN", "USR0001", patch("/denda/DND0001/status")).content("""
				{"status":"DIBATALKAN","alasanPembatalan":"Salah input"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Perubahan status denda dari LUNAS ke DIBATALKAN tidak diperbolehkan"));
	}

	@Test
	void cancellingADendaNeedsAReason() throws Exception {
		mvc.perform(as("ADMIN", "USR0001", patch("/denda/DND0004/status")).content("""
				{"status":"DIBATALKAN","alasanPembatalan":" "}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Alasan pembatalan wajib diisi saat denda dibatalkan"));

		mvc.perform(as("ADMIN", "USR0001", patch("/denda/DND0004/status")).content("""
				{"status":"DIBATALKAN","alasanPembatalan":"Laporan terbukti keliru"}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DIBATALKAN"))
				.andExpect(jsonPath("$.data.alasanPembatalan").value("Laporan terbukti keliru"))
				.andExpect(jsonPath("$.data.statusDiubahOleh").value("USR0001"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "DITETAPKAN", "DIAJUKAN" })
	void rejectsAnUnknownTargetStatus(String target) throws Exception {
		mvc.perform(as("ADMIN", "USR0001", patch("/denda/DND0001/status")).content("{\"status\":\"" + target + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Status harus LUNAS atau DIBATALKAN"));
	}

	@Test
	void onlyAdminAndCoordinatorChangeTheStatus() throws Exception {
		mvc.perform(as("OPERATOR_SEKOLAH", OPERATOR, patch("/denda/DND0001/status")).content("""
				{"status":"LUNAS"}
				"""))
				.andExpect(status().isForbidden());

		assertEquals("DITETAPKAN", dendaInsidenRepository.findById("DND0001").orElseThrow().getStatus());
	}

	@Test
	void returnsNotFoundWhenChangingAnUnknownDenda() throws Exception {
		mvc.perform(as("ADMIN", "USR0001", patch("/denda/DND0099/status")).content("""
				{"status":"LUNAS"}
				"""))
				.andExpect(status().isNotFound());
	}

	private static void assertUnavailable(ResultActions result, String message) throws Exception {
		result.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.message").value(message))
				.andExpect(jsonPath("$.data").value(nullValue()));
	}

	private static void respond(String path, int status, String body) {
		statusByPath.put(path, status);
		bodyByPath.put(path, body);
	}

	private static String envelope(String data) {
		return """
				{"status":200,"message":"Success","timestamp":"2026-11-26T09:00:00.000+07:00","data":%s}
				""".formatted(data);
	}

	private static String laporan(String id, String sekolahId, String status) {
		return """
				{"id":"%s","sekolahId":"%s","namaSekolah":"Sekolah %s","tanggalKejadian":"2026-11-10","jenis":"KERACUNAN",
				 "tingkatKeparahan":"SEDANG","jumlahTerdampak":12,"deskripsi":"Deskripsi %s","status":"%s",
				 "pengirimanId":null,"tanggalPengiriman":null,"dapurId":"DPR0001","namaDapur":"Dapur Depok",
				 "menuSiklusId":null,"namaMenu":null,"riwayat":[],
				 "createdAt":"2026-11-10T09:00:00.000+07:00","updatedAt":"2026-11-11T09:00:00.000+07:00"}
				""".formatted(id, sekolahId, sekolahId, id, status);
	}

	private static MockHttpServletRequestBuilder as(String role, String subject, MockHttpServletRequestBuilder request) {
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.subject(subject)
				.expiresAt(Instant.now().plusSeconds(60))
				.claim("role", role);
		if (role.equals("KEPALA_SPPG")) {
			claims.claim("dapurId", "DPR0001");
		}
		SecretKeySpec key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String token = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
				.getTokenValue();
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
	}
}
