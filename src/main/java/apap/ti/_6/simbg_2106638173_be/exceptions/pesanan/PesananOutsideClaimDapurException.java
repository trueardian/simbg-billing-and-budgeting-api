package apap.ti._6.simbg_2106638173_be.exceptions.pesanan;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PesananOutsideClaimDapurException extends ApiException {

	public PesananOutsideClaimDapurException(String id) {
		super("Pesanan " + id + " bukan milik dapur claim", HttpStatus.BAD_REQUEST);
	}

}
