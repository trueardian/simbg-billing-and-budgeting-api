package apap.ti._6.simbg_2106638173_be.exceptions.claimitem;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class UnitPriceExceedsMaxRateException extends ApiException {

	public UnitPriceExceedsMaxRateException() {
		super("Harga satuan tidak boleh melebihi tarif maksimum komponen anggaran", HttpStatus.BAD_REQUEST);
	}

}
