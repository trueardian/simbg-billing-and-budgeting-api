package apap.ti._6.simbg_2106638173_be.exceptions;

import org.springframework.http.HttpStatus;

public class RoleAccessDeniedException extends ApiException {

	public static final String MESSAGE = "Akses ditolak untuk peran Anda";

	public RoleAccessDeniedException() {
		super(MESSAGE, HttpStatus.FORBIDDEN);
	}
}
