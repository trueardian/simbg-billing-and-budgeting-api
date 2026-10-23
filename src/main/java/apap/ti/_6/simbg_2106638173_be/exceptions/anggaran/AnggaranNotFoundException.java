package apap.ti._6.simbg_2106638173_be.exceptions.anggaran;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class AnggaranNotFoundException extends ApiException {

	public AnggaranNotFoundException(String id) {
		super("Anggaran tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
