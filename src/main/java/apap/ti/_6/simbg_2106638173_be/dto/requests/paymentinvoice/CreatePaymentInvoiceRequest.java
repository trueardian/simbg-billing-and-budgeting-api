package apap.ti._6.simbg_2106638173_be.dto.requests.paymentinvoice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreatePaymentInvoiceRequest {

	@NotBlank(message = "Claim wajib diisi")
	private String claimId;

	@NotNull(message = "Tanggal invoice wajib diisi")
	private LocalDate invoiceDate;

	@NotNull(message = "Tanggal jatuh tempo wajib diisi")
	private LocalDate dueDate;

}
