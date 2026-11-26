package apap.ti._6.simbg_2106638173_be;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.services.AnggaranService;
import apap.ti._6.simbg_2106638173_be.services.ClaimService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@PostgresTest
@AutoConfigureMockMvc
class PostgresConcurrencyTests extends ConcurrencyTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ClaimService claimService;

	@Autowired
	private AnggaranService anggaranService;

	@Override
	void assertBlocked(Future<?> future) throws Exception {
		PostgresLocks.assertBlocked(jdbcTemplate, future);
	}

	@Test
	void claimSchemaAllowsOnlyTheCurrentStatuses() {
		String definition = jdbcTemplate.queryForObject("""
				SELECT pg_get_constraintdef(oid) FROM pg_constraint
				WHERE conrelid = 'simbg5_test.claim'::regclass AND conname = 'claim_status_valid'
				""", String.class);
		Set<String> statuses = Pattern.compile("'([^']+)'").matcher(definition).results()
				.map(match -> match.group(1))
				.collect(Collectors.toSet());
		assertEquals(Set.of("DIAJUKAN", "DISETUJUI", "DITOLAK", "DIBATALKAN"), statuses);
	}

	@Test
	void aRowLockTimeoutIsAConflict() throws Exception {
		assertConflictWhileHeld(
				() -> claimService.findByIdForUpdate("CLM0004", null),
				put("/claim/CLM0004").content("""
						{"claimDate":"2026-10-21"}
						"""));
	}

	@Test
	void aLockTimeoutWhileInsertingIsAConflict() throws Exception {
		CreateAnggaranRequest request = new CreateAnggaranRequest();
		request.setSekolahId("SKL0101");
		request.setStartPeriod(LocalDate.of(2027, 7, 1));
		request.setEndPeriod(LocalDate.of(2027, 12, 31));
		request.setTotalAnggaran(1_000_000L);
		request.setStatus("AKTIF");

		assertConflictWhileHeld(
				() -> anggaranService.create(request),
				post("/anggaran").content("""
						{"sekolahId":"SKL0102","startPeriod":"2027-07-01","endPeriod":"2027-12-31",
						 "totalAnggaran":1000000,"status":"AKTIF"}
						"""));
	}

	private void assertConflictWhileHeld(Runnable holder, MockHttpServletRequestBuilder request) throws Exception {
		CountDownLatch held = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		Future<?> first = hold(holder, held, release);
		held.await();

		SecretKeySpec key = new SecretKeySpec("test-only-simbg5-signing-secret-32-bytes".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		String jwt = NimbusJwtEncoder.withSecretKey(key).build()
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), JwtClaimsSet.builder()
						.subject("USR0001")
						.expiresAt(Instant.now().plusSeconds(60))
						.claim("role", "ADMIN")
						.build()))
				.getTokenValue();
		mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Data sedang diubah oleh request lain. silakan coba lagi"));

		release.countDown();
		first.get();
	}

}
