package apap.ti._6.simbg_2106638173_be.exceptions.claimitem;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class AmountExceedsAllocatedAmountException extends ApiException {

	public AmountExceedsAllocatedAmountException() {
		super("Total claim item tidak boleh melebihi alokasi dana komponen anggaran", HttpStatus.BAD_REQUEST);
	}

}
