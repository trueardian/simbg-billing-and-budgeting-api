package apap.ti._6.simbg_2106638173_be.exceptions.claimitem;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ComponentOutsideClaimBudgetException extends ApiException {

	public ComponentOutsideClaimBudgetException(String componentId, String anggaranId) {
		super("Komponen anggaran " + componentId + " bukan bagian dari anggaran claim " + anggaranId, HttpStatus.BAD_REQUEST);
	}

}
