package apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class CancellationReasonRequiredException extends ApiException {

	public CancellationReasonRequiredException() {
		super("Alasan pembatalan wajib diisi saat denda dibatalkan", HttpStatus.BAD_REQUEST);
	}

}
