package apap.ti._6.simbg_2106638173_be.dto.requests.invoicepayment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateInvoicePaymentRequest {

	@NotNull(message = "Nominal pembayaran wajib diisi")
	@Positive(message = "Nominal pembayaran harus lebih dari 0")
	private Long amount;

	@NotNull(message = "Tanggal pembayaran wajib diisi")
	private LocalDate paymentDate;

	@NotBlank(message = "Nomor referensi wajib diisi")
	@Size(max = 255, message = "Nomor referensi maksimal 255 karakter")
	private String referenceNumber;

}
