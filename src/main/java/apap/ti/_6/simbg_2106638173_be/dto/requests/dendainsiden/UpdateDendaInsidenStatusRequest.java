package apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateDendaInsidenStatusRequest {

	@NotNull(message = "Status wajib diisi")
	@Pattern(regexp = "LUNAS|DIBATALKAN", message = "Status harus LUNAS atau DIBATALKAN")
	private String status;

	@Size(max = 255, message = "Alasan pembatalan maksimal 255 karakter")
	private String alasanPembatalan;

}
