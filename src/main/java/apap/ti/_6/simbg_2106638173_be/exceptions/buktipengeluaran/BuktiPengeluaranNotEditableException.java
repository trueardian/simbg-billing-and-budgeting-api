package apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class BuktiPengeluaranNotEditableException extends ApiException {

	public BuktiPengeluaranNotEditableException(String status) {
		super("Bukti pengeluaran hanya dapat diubah pada claim berstatus DIAJUKAN, status saat ini: " + status, HttpStatus.BAD_REQUEST);
	}

}
