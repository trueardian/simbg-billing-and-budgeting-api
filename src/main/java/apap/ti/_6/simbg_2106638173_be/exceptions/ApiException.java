package apap.ti._6.simbg_2106638173_be.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public abstract class ApiException extends RuntimeException {

	private final HttpStatus status;

	protected ApiException(String message, HttpStatus status) {
		super(message);
		this.status = status;
	}

}
