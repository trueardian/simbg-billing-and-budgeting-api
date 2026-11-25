package apap.ti._6.simbg_2106638173_be.models;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClaimTest {

	@Test
	void rejectedClaimCanBeResubmittedUntilTheThirdRejection() {
		assertFalse(Claim.builder().status("DITOLAK").rejectionCount(1).build().isFinallyRejected());
		assertFalse(Claim.builder().status("DITOLAK").rejectionCount(2).build().isFinallyRejected());
		assertTrue(Claim.builder().status("DITOLAK").rejectionCount(3).build().isFinallyRejected());
	}

	@Test
	void onlyARejectedClaimIsFinallyRejected() {
		assertFalse(Claim.builder().status("DISETUJUI").rejectionCount(3).build().isFinallyRejected());
	}

}
