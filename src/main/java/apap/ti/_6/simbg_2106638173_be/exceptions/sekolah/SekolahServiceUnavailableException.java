package apap.ti._6.simbg_2106638173_be.exceptions.sekolah;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class SekolahServiceUnavailableException extends ApiException {

	public SekolahServiceUnavailableException() {
		super("Layanan sekolah (SIMBG2) tidak tersedia. silakan coba lagi", HttpStatus.SERVICE_UNAVAILABLE);
	}

}
