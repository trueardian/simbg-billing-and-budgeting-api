package apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidDendaInsidenStatusTransitionException extends ApiException {

	public InvalidDendaInsidenStatusTransitionException(String currentStatus, String newStatus) {
		super("Perubahan status denda dari " + currentStatus + " ke " + newStatus + " tidak diperbolehkan", HttpStatus.BAD_REQUEST);
	}

}
