package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.InvoicePaymentResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(name = "invoice_payment")
public class InvoicePayment extends BaseEntity {

	@Id
	private String id;

	@Column(nullable = false, check = @CheckConstraint(name = "invoice_payment_amount_positive", constraint = "amount > 0"))
	private Long amount;

	@Column(nullable = false)
	private LocalDate paymentDate;

	@Column(nullable = false, unique = true, check = @CheckConstraint(name = "invoice_payment_reference_number_not_blank", constraint = "trim(reference_number) <> ''"))
	private String referenceNumber;

	@Column(nullable = false)
	private String recordedBy;

	@ManyToOne
	@JoinColumn(name = "invoice_number", nullable = false)
	private PaymentInvoice paymentInvoice;

	public InvoicePaymentResponse toResponse() {
		return InvoicePaymentResponse.builder()
				.id(id)
				.amount(amount)
				.paymentDate(paymentDate)
				.referenceNumber(referenceNumber)
				.recordedBy(recordedBy)
				.createdAt(getCreatedAt())
				.build();
	}

}
