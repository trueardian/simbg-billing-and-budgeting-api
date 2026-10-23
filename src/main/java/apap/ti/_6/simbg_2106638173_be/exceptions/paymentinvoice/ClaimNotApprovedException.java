package apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ClaimNotApprovedException extends ApiException {

	public ClaimNotApprovedException(String claimId) {
		super("Invoice hanya dapat diterbitkan untuk claim berstatus DISETUJUI: " + claimId, HttpStatus.BAD_REQUEST);
	}

}
