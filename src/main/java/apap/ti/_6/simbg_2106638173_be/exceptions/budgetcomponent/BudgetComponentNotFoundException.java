package apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class BudgetComponentNotFoundException extends ApiException {

	public BudgetComponentNotFoundException(String id) {
		super("Budget component tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
