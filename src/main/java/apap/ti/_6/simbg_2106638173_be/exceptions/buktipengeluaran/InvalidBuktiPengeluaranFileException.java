package apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidBuktiPengeluaranFileException extends ApiException {

	public InvalidBuktiPengeluaranFileException(String message) {
		super(message, HttpStatus.BAD_REQUEST);
	}

}
