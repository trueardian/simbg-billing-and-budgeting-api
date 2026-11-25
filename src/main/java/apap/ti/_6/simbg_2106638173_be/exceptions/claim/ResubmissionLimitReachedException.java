package apap.ti._6.simbg_2106638173_be.exceptions.claim;

import apap.ti._6.simbg_2106638173_be.exceptions.ApiException;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import org.springframework.http.HttpStatus;

public class ResubmissionLimitReachedException extends ApiException {

	public ResubmissionLimitReachedException() {
		super("Claim sudah ditolak " + Claim.MAX_REJECTIONS + " kali dan tidak dapat diajukan kembali. silakan buat claim baru", HttpStatus.BAD_REQUEST);
	}

}
