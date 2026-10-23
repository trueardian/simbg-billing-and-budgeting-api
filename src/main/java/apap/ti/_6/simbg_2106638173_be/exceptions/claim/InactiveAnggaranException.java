package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InactiveAnggaranException extends ApiException {

	public InactiveAnggaranException(String anggaranId) {
		super("Claim hanya dapat dibuat pada anggaran berstatus AKTIF: " + anggaranId, HttpStatus.BAD_REQUEST);
	}

}
