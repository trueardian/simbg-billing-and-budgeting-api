package apap.ti._6.simbg_2106638173_be.exceptions.pesanan;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class PesananServiceUnavailableException extends ApiException {

	public PesananServiceUnavailableException() {
		super("Layanan pesanan pembelian (SIMBG4) tidak tersedia. silakan coba lagi", HttpStatus.SERVICE_UNAVAILABLE);
	}

}
