package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class RejectedReasonRequiredException extends ApiException {

	public RejectedReasonRequiredException() {
		super("Alasan penolakan wajib diisi saat claim ditolak", HttpStatus.BAD_REQUEST);
	}

}
