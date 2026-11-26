package apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class LaporanInsidenServiceUnavailableException extends ApiException {

	public LaporanInsidenServiceUnavailableException() {
		super("Layanan laporan insiden (SIMBG2) tidak tersedia. silakan coba lagi", HttpStatus.SERVICE_UNAVAILABLE);
	}

}
