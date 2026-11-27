package apap.ti._6.simbg_2106638173_be.dto.requests.claim;

import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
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

	@Size(max = 255, message = "Dapur maksimal 255 karakter")
	private String dapurId;

	@NotEmpty(message = "Claim harus memiliki minimal satu claim item sebelum diajukan")
	private List<@NotNull(message = "Claim item wajib diisi") @Valid CreateClaimItemRequest> claimItems;

}
