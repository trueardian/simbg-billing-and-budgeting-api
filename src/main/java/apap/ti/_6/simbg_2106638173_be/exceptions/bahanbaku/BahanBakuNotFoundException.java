package apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class BahanBakuNotFoundException extends ApiException {

	public BahanBakuNotFoundException(String id) {
		super("Bahan baku tidak ditemukan: " + id, HttpStatus.NOT_FOUND);
	}

}
