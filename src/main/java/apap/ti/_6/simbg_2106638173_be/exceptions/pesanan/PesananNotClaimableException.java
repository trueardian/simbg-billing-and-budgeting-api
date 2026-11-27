package apap.ti._6.simbg_2106638173_be.exceptions.pesanan;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PesananNotClaimableException extends ApiException {

	public PesananNotClaimableException(String id, String status) {
		super("Pesanan hanya dapat diklaim saat berstatus SELESAI atau DITUTUP: " + id + " berstatus " + status, HttpStatus.BAD_REQUEST);
	}

}
