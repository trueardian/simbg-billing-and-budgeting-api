package apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PaymentExceedsRemainingAmountException extends ApiException {

	public PaymentExceedsRemainingAmountException(long remainingAmount) {
		super("Nominal pembayaran melebihi sisa tagihan: " + remainingAmount, HttpStatus.BAD_REQUEST);
	}

}
