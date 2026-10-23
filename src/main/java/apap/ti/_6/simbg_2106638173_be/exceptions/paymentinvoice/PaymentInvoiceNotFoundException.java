package apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PaymentInvoiceNotFoundException extends ApiException {

	public PaymentInvoiceNotFoundException(String invoiceNumber) {
		super("Invoice tidak ditemukan: " + invoiceNumber, HttpStatus.NOT_FOUND);
	}

}
