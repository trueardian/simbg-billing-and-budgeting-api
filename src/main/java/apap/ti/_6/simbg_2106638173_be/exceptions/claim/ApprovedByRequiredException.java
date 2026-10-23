package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class ApprovedByRequiredException extends ApiException {

	public ApprovedByRequiredException() {
		super("Nama penyetuju wajib diisi saat claim disetujui", HttpStatus.BAD_REQUEST);
	}

}
