package apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class DuplicateDendaInsidenException extends ApiException {

	public DuplicateDendaInsidenException(String laporanInsidenId) {
		super("Laporan insiden sudah memiliki denda: " + laporanInsidenId, HttpStatus.CONFLICT);
	}

}
