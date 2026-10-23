package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.PaymentInvoiceResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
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
@Table(name = "payment_invoice", check = @CheckConstraint(name = "payment_invoice_due_date_valid", constraint = "due_date > invoice_date"))
public class PaymentInvoice extends BaseEntity {

	@Id
	private String invoiceNumber;

	@Column(nullable = false)
	private LocalDate invoiceDate;

	@Column(nullable = false)
	private LocalDate dueDate;

	@Column(nullable = false)
	private Integer totalAmount;

	@Column(nullable = false, check = @CheckConstraint(name = "payment_invoice_status_valid", constraint = "status IN ('BELUM_DIBAYAR', 'DIBAYAR_SEBAGIAN', 'LUNAS', 'DIBATALKAN')"))
	private String status;

	@OneToOne
	@JoinColumn(name = "claim_id", nullable = false, unique = true)
	private Claim claim;

	public PaymentInvoiceResponse toResponse() {
		return PaymentInvoiceResponse.builder()
				.invoiceNumber(invoiceNumber)
				.invoiceDate(invoiceDate)
				.dueDate(dueDate)
				.totalAmount(totalAmount)
				.status(status)
				.createdAt(getCreatedAt())
				.updatedAt(getUpdatedAt())
				.claimId(claim.getId())
				.claimDate(claim.getClaimDate())
				.claimItems(claim.getClaimItems().stream()
						.map(ClaimItem::toResponse)
						.toList())
				.build();
	}

}
