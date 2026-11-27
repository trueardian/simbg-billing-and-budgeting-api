package apap.ti._6.simbg_2106638173_be.exceptions.pesanan;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PesananNotFoundException extends ApiException {

	public PesananNotFoundException(String id) {
		super("Pesanan tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
