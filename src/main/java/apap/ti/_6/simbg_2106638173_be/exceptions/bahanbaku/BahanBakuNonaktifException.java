package apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import org.springframework.http.HttpStatus;

public class BahanBakuNonaktifException extends ApiException {

	public BahanBakuNonaktifException(String id) {
		super("Bahan baku nonaktif tidak dapat dipilih: " + id, HttpStatus.BAD_REQUEST);
	}

}
