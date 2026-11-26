package apap.ti._6.simbg_2106638173_be.exceptions.claimitem;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ClaimNotEditableException extends ApiException {

	public ClaimNotEditableException(String status) {
		super("Claim item hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: " + status, HttpStatus.BAD_REQUEST);
	}

}
