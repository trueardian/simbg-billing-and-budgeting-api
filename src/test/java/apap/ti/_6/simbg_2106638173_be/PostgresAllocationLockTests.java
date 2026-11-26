package apap.ti._6.simbg_2106638173_be;

import java.util.concurrent.Future;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;

@PostgresTest
@DirtiesContext
class PostgresAllocationLockTests extends AllocationLockTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Override
	void assertBlocked(Future<?> future) throws Exception {
		PostgresLocks.assertBlocked(jdbcTemplate, future);
	}

}
