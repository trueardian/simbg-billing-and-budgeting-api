package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.requests.invoicepayment.CreateInvoicePaymentRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.PaymentInvoiceResponse;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.services.InvoicePaymentService;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/invoice/{invoiceNumber}/payment")
public class InvoicePaymentController {

	private final InvoicePaymentService invoicePaymentService;

	public InvoicePaymentController(InvoicePaymentService invoicePaymentService) {
		this.invoicePaymentService = invoicePaymentService;
	}

	@PostMapping
	public ResponseEntity<BaseResponse<PaymentInvoiceResponse>> create(@PathVariable String invoiceNumber,
			@Valid @RequestBody CreateInvoicePaymentRequest request, @AuthenticationPrincipal Jwt actor) {
		PaymentInvoice paymentInvoice = invoicePaymentService.create(invoiceNumber, request, actor.getSubject());

		BaseResponse<PaymentInvoiceResponse> response = BaseResponse.<PaymentInvoiceResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Invoice payment recorded successfully")
				.timestamp(OffsetDateTime.now())
				.data(paymentInvoice.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

}
