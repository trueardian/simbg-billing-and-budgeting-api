package apap.ti._6.simbg_2106638173_be;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.Future;
import org.springframework.jdbc.core.JdbcTemplate;

final class PostgresLocks {

	private PostgresLocks() {
	}

	static void assertBlocked(JdbcTemplate jdbcTemplate, Future<?> future) throws InterruptedException {
		for (int attempt = 0; attempt < 100; attempt++) {
			assertFalse(future.isDone(), "Request selesai tanpa menunggu lock");
			Integer waiting = jdbcTemplate.queryForObject("""
					SELECT count(*) FROM pg_stat_activity
					WHERE datname = current_database() AND wait_event_type = 'Lock' AND query LIKE '%simbg5_test.%'
					""", Integer.class);
			if (waiting > 0) {
				return;
			}
			Thread.sleep(100);
		}
		fail("Request tidak pernah menunggu lock");
	}

}
