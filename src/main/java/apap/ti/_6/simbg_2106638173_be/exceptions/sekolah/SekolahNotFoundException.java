package apap.ti._6.simbg_2106638173_be.exceptions.sekolah;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class SekolahNotFoundException extends ApiException {

	public SekolahNotFoundException(String id) {
		super("Sekolah tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
