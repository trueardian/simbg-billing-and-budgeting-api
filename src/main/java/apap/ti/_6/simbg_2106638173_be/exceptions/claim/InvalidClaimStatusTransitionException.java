package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidClaimStatusTransitionException extends ApiException {

	public InvalidClaimStatusTransitionException(String currentStatus, String newStatus) {
		super("Perubahan status claim dari " + currentStatus + " ke " + newStatus + " tidak diperbolehkan", HttpStatus.BAD_REQUEST);
	}

}
