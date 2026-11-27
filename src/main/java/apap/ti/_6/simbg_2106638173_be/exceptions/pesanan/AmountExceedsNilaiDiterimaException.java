package apap.ti._6.simbg_2106638173_be.exceptions.pesanan;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class AmountExceedsNilaiDiterimaException extends ApiException {

	public AmountExceedsNilaiDiterimaException(String id) {
		super("Nominal claim item tidak boleh melebihi nilai barang diterima pesanan " + id, HttpStatus.BAD_REQUEST);
	}

}
