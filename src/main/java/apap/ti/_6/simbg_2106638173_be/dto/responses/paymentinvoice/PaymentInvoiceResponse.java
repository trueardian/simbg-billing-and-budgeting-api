package apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice;

import apap.ti._6.simbg_2106638173_be.dto.responses.claimitem.ClaimItemResponse;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentInvoiceResponse {

	private String invoiceNumber;

	private LocalDate invoiceDate;

	private LocalDate dueDate;

	private Long totalAmount;

	private String status;

	private Long paidAmount;

	private Long remainingAmount;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime updatedAt;

	private String claimId;

	private LocalDate claimDate;

	private String claimStatus;

	private String claimSubmittedBy;

	private String claimApprovedBy;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime claimApprovedAt;

	private String anggaranId;

	private List<ClaimItemResponse> claimItems;

	private List<InvoicePaymentResponse> payments;

}
