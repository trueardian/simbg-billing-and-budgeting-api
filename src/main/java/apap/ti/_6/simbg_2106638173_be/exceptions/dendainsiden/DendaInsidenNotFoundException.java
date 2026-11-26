package apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class DendaInsidenNotFoundException extends ApiException {

	public DendaInsidenNotFoundException(String id) {
		super("Denda insiden tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
