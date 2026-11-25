package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.requests.paymentinvoice.CreatePaymentInvoiceRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.PaymentInvoiceResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.StatistikResponse;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.services.PaymentInvoiceService;
import apap.ti._6.simbg_2106638173_be.utils.DapurScope;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/invoice")
public class PaymentInvoiceController {

	private final PaymentInvoiceService paymentInvoiceService;

	public PaymentInvoiceController(PaymentInvoiceService paymentInvoiceService) {
		this.paymentInvoiceService = paymentInvoiceService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<PaymentInvoiceResponse>>> findAll(@AuthenticationPrincipal Jwt actor) {
		List<PaymentInvoiceResponse> paymentInvoiceResponses = paymentInvoiceService.findAll(DapurScope.from(actor)).stream()
				.map(PaymentInvoice::toResponse)
				.toList();

		BaseResponse<List<PaymentInvoiceResponse>> response = BaseResponse.<List<PaymentInvoiceResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Invoices retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(paymentInvoiceResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/statistik")
	public ResponseEntity<BaseResponse<StatistikResponse>> getStatistik() {
		BaseResponse<StatistikResponse> response = BaseResponse.<StatistikResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Invoice statistics retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(paymentInvoiceService.getStatistik())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{invoiceNumber}")
	public ResponseEntity<BaseResponse<PaymentInvoiceResponse>> findByInvoiceNumber(@PathVariable String invoiceNumber, @AuthenticationPrincipal Jwt actor) {
		PaymentInvoice paymentInvoice = paymentInvoiceService.findByInvoiceNumber(invoiceNumber, DapurScope.from(actor));

		BaseResponse<PaymentInvoiceResponse> response = BaseResponse.<PaymentInvoiceResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Invoice retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(paymentInvoice.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@PostMapping
	public ResponseEntity<BaseResponse<PaymentInvoiceResponse>> create(@Valid @RequestBody CreatePaymentInvoiceRequest request) {
		PaymentInvoice paymentInvoice = paymentInvoiceService.create(request);

		BaseResponse<PaymentInvoiceResponse> response = BaseResponse.<PaymentInvoiceResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Invoice created successfully")
				.timestamp(OffsetDateTime.now())
				.data(paymentInvoice.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

}
