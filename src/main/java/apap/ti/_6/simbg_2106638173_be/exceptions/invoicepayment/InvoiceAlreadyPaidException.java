package apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvoiceAlreadyPaidException extends ApiException {

	public InvoiceAlreadyPaidException(String invoiceNumber) {
		super("Invoice sudah LUNAS: " + invoiceNumber, HttpStatus.BAD_REQUEST);
	}

}
