package apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class MaxRateBelowUsedUnitPriceException extends ApiException {

	public MaxRateBelowUsedUnitPriceException(long highestUsedUnitPrice) {
		super("Tarif maksimum tidak boleh lebih kecil dari harga satuan item claim yang memakai komponen ini: " + highestUsedUnitPrice, HttpStatus.BAD_REQUEST);
	}

}
