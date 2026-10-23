package apap.ti._6.simbg_2106638173_be.exceptions.claimitem;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ClaimNotEditableException extends ApiException {

	public ClaimNotEditableException() {
		super("Claim item hanya dapat diubah pada claim berstatus DRAFT atau DITOLAK", HttpStatus.BAD_REQUEST);
	}

}
