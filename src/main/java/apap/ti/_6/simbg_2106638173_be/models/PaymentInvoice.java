package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.PaymentInvoiceResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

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

	@Column(nullable = false, check = @CheckConstraint(name = "payment_invoice_total_amount_positive", constraint = "total_amount > 0"))
	private Long totalAmount;

	@OneToOne
	@JoinColumn(name = "claim_id", nullable = false, unique = true)
	private Claim claim;

	@OneToMany(mappedBy = "paymentInvoice")
	@OrderBy("id ASC")
	@Builder.Default
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private List<InvoicePayment> payments = new ArrayList<>();

	public long calculatePaidAmount() {
		return payments.stream()
				.mapToLong(InvoicePayment::getAmount)
				.sum();
	}

	public String calculateStatus() {
		long paidAmount = calculatePaidAmount();
		if (paidAmount == 0) {
			return "BELUM_DIBAYAR";
		}
		if (paidAmount < totalAmount) {
			return "DIBAYAR_SEBAGIAN";
		}
		return "LUNAS";
	}

	public PaymentInvoiceResponse toResponse() {
		long paidAmount = calculatePaidAmount();

		return PaymentInvoiceResponse.builder()
				.invoiceNumber(invoiceNumber)
				.invoiceDate(invoiceDate)
				.dueDate(dueDate)
				.totalAmount(totalAmount)
				.status(calculateStatus())
				.paidAmount(paidAmount)
				.remainingAmount(totalAmount - paidAmount)
				.createdAt(getCreatedAt())
				.updatedAt(getUpdatedAt())
				.claimId(claim.getId())
				.claimDate(claim.getClaimDate())
				.claimStatus(claim.getStatus())
				.claimSubmittedBy(claim.getSubmittedBy())
				.claimApprovedBy(claim.getApprovedBy())
				.claimApprovedAt(claim.getApprovedAt())
				.anggaranId(claim.getAnggaran().getId())
				.claimItems(claim.getClaimItems().stream()
						.map(ClaimItem::toResponse)
						.toList())
				.payments(payments.stream()
						.map(InvoicePayment::toResponse)
						.toList())
				.build();
	}

}
