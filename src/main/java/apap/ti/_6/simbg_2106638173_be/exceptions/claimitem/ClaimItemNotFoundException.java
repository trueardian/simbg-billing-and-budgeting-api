package apap.ti._6.simbg_2106638173_be.exceptions.claimitem;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ClaimItemNotFoundException extends ApiException {

	public ClaimItemNotFoundException(String id) {
		super("Claim item tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
