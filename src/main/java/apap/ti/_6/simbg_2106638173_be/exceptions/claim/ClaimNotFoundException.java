package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ClaimNotFoundException extends ApiException {

	public ClaimNotFoundException(String id) {
		super("Claim tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
