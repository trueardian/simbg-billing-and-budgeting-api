package apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class DuplicateReferenceNumberException extends ApiException {

	public DuplicateReferenceNumberException(String referenceNumber) {
		super("Nomor referensi sudah pernah dicatat: " + referenceNumber, HttpStatus.CONFLICT);
	}

}
