package apap.ti._6.simbg_2106638173_be.exceptions.pesanan;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PesananAlreadyClaimedException extends ApiException {

	public PesananAlreadyClaimedException(String id) {
		super("Pesanan sudah diklaim: " + id, HttpStatus.CONFLICT);
	}

}
