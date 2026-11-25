package apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateBudgetComponentRequest {

	@NotBlank(message = "Nama komponen wajib diisi")
	@Size(max = 255, message = "Nama komponen maksimal 255 karakter")
	private String componentName;

	@NotNull(message = "Alokasi dana wajib diisi")
	@Positive(message = "Alokasi dana harus lebih dari 0")
	private Long allocatedAmount;

	@NotNull(message = "Tarif maksimum wajib diisi")
	@Positive(message = "Tarif maksimum harus lebih dari 0")
	private Long maxRate;

	@NotNull(message = "Basis tarif wajib diisi")
	@Pattern(regexp = "PER_PORSI|PER_HARI|TOTAL", message = "Basis tarif harus PER_PORSI, PER_HARI, atau TOTAL")
	private String rateBasis;

	@Size(max = 255, message = "Deskripsi maksimal 255 karakter")
	private String description;

	@Size(max = 255, message = "Bahan baku maksimal 255 karakter")
	private String bahanBakuId;

}
