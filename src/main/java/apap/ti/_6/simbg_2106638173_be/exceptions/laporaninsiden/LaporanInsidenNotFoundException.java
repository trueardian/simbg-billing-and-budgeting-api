package apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class LaporanInsidenNotFoundException extends ApiException {

	public LaporanInsidenNotFoundException(String id) {
		super("Laporan insiden tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
