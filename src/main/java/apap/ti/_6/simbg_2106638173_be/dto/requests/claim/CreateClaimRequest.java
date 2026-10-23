package apap.ti._6.simbg_2106638173_be.dto.requests.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateClaimRequest {

	@NotBlank(message = "Anggaran wajib diisi")
	private String anggaranId;

	@NotNull(message = "Tanggal klaim wajib diisi")
	private LocalDate claimDate;

	@Size(max = 255, message = "Deskripsi maksimal 255 karakter")
	private String description;

}
