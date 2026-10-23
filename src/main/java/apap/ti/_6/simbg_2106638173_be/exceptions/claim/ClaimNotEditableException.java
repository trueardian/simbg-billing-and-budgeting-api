package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ClaimNotEditableException extends ApiException {

	public ClaimNotEditableException(String status) {
		super("Claim hanya dapat diubah saat berstatus DRAFT atau DITOLAK, status saat ini: " + status, HttpStatus.BAD_REQUEST);
	}

}
