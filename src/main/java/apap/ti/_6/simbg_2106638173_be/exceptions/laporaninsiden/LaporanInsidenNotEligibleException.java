package apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class LaporanInsidenNotEligibleException extends ApiException {

	public LaporanInsidenNotEligibleException(String id, String status) {
		super("Denda hanya dapat ditetapkan untuk laporan insiden berstatus DITINJAU atau SELESAI: " + id + " berstatus " + status, HttpStatus.BAD_REQUEST);
	}

}
