package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ResubmissionLimitReachedException extends ApiException {

	public ResubmissionLimitReachedException() {
		super("Claim sudah ditolak lebih dari 3 kali dan tidak dapat diajukan kembali", HttpStatus.BAD_REQUEST);
	}

}
