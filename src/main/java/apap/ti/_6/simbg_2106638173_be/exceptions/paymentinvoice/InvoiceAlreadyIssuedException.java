package apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvoiceAlreadyIssuedException extends ApiException {

	public InvoiceAlreadyIssuedException(String claimId) {
		super("Invoice untuk claim ini sudah pernah diterbitkan: " + claimId, HttpStatus.CONFLICT);
	}

}
