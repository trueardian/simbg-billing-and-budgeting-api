package apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class AllocationExceedsTotalAnggaranException extends ApiException {

	public AllocationExceedsTotalAnggaranException() {
		super("Total alokasi komponen tidak boleh melebihi total anggaran", HttpStatus.BAD_REQUEST);
	}

}
