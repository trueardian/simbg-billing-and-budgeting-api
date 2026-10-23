package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class EmptyClaimSubmissionException extends ApiException {

	public EmptyClaimSubmissionException() {
		super("Claim harus memiliki minimal satu claim item sebelum diajukan", HttpStatus.BAD_REQUEST);
	}

}
