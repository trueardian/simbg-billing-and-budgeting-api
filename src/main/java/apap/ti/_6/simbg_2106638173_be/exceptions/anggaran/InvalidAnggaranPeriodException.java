package apap.ti._6.simbg_2106638173_be.exceptions.anggaran;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidAnggaranPeriodException extends ApiException {

	public InvalidAnggaranPeriodException() {
		super("Akhir periode tidak boleh lebih awal dari mulai periode", HttpStatus.BAD_REQUEST);
	}

}
