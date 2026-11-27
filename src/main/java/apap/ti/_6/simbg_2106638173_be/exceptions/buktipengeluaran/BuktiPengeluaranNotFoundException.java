package apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class BuktiPengeluaranNotFoundException extends ApiException {

	public BuktiPengeluaranNotFoundException(String id) {
		super("Bukti pengeluaran tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
