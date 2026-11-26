package apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class BahanBakuServiceUnavailableException extends ApiException {

	public BahanBakuServiceUnavailableException() {
		super("Layanan bahan baku (SIMBG4) tidak tersedia. silakan coba lagi", HttpStatus.SERVICE_UNAVAILABLE);
	}

}
