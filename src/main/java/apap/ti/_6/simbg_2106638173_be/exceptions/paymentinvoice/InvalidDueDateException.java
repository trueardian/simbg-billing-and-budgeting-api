package apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidDueDateException extends ApiException {

	public InvalidDueDateException() {
		super("Tanggal jatuh tempo harus lebih besar dari tanggal invoice", HttpStatus.BAD_REQUEST);
	}

}
