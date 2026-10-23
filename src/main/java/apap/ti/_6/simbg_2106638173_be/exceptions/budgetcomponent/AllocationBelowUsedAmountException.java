package apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class AllocationBelowUsedAmountException extends ApiException {

	public AllocationBelowUsedAmountException() {
		super("Alokasi komponen tidak boleh lebih kecil dari total claim item yang sudah menggunakan komponen tersebut", HttpStatus.BAD_REQUEST);
	}

}
