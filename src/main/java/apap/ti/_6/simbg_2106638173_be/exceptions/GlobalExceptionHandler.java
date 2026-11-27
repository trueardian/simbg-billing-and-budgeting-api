package apap.ti._6.simbg_2106638173_be.exceptions;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<BaseResponse<Void>> handleApiException(ApiException exception) {
		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(exception.getStatus().value())
				.message(exception.getMessage())
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(exception.getStatus()).body(response);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<BaseResponse<Void>> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception) {
		String message = String.join(", ", exception.getBindingResult().getFieldErrors().stream()
				.map(FieldError::getDefaultMessage)
				.sorted()
				.toList());

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.BAD_REQUEST.value())
				.message(message)
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<BaseResponse<Void>> handleHttpMessageNotReadableException(HttpMessageNotReadableException exception) {
		String message = "Body request wajib diisi";
		if (exception.getCause() instanceof DatabindException invalidField && !invalidField.getPath().isEmpty()) {
			message = "Format field " + invalidField.getPath().getLast().getPropertyName() + " tidak valid";
		} else if (exception.getCause() instanceof JacksonException) {
			message = "Format JSON tidak valid";
		}

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.BAD_REQUEST.value())
				.message(message)
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<BaseResponse<Void>> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException exception) {
		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.METHOD_NOT_ALLOWED.value())
				.message("Metode " + exception.getMethod() + " tidak didukung")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
				.allow(exception.getSupportedHttpMethods().toArray(HttpMethod[]::new))
				.body(response);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<BaseResponse<Void>> handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException exception) {
		String supportedMediaType = MediaType.APPLICATION_JSON_VALUE;
		if (exception.getSupportedMediaTypes().contains(MediaType.MULTIPART_FORM_DATA)) {
			supportedMediaType = MediaType.MULTIPART_FORM_DATA_VALUE;
		}

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value())
				.message("Content-Type tidak didukung, gunakan " + supportedMediaType)
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(response);
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ResponseEntity<BaseResponse<Void>> handleHttpMediaTypeNotAcceptableException(HttpMediaTypeNotAcceptableException exception) {
		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.NOT_ACCEPTABLE.value())
				.message("Accept tidak didukung, gunakan application/json")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).contentType(MediaType.APPLICATION_JSON).body(response);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<BaseResponse<Void>> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException exception) {
		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.BAD_REQUEST.value())
				.message("Ukuran file bukti pengeluaran maksimal 5 MB")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<BaseResponse<Void>> handleDataIntegrityViolationException(DataIntegrityViolationException exception) {
		log.warn("Data integrity violation", exception);

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.CONFLICT.value())
				.message("Data bentrok dengan data lain. silakan coba lagi")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
	}

	@ExceptionHandler(ConcurrencyFailureException.class)
	public ResponseEntity<BaseResponse<Void>> handleConcurrencyFailureException(ConcurrencyFailureException exception) {
		log.warn("Concurrency failure", exception);

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.CONFLICT.value())
				.message("Data sedang diubah oleh request lain. silakan coba lagi")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<BaseResponse<Void>> handleNoResourceFoundException(NoResourceFoundException exception) {
		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.NOT_FOUND.value())
				.message("Endpoint tidak ditemukan: /" + exception.getResourcePath())
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<BaseResponse<Void>> handleException(Exception exception) {
		log.error("Unexpected error", exception);

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.INTERNAL_SERVER_ERROR.value())
				.message("Terjadi kesalahan pada server")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
	}

}
