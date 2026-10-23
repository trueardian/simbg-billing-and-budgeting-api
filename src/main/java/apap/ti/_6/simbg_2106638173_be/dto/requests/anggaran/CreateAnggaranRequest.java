package apap.ti._6.simbg_2106638173_be.dto.requests.anggaran;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateAnggaranRequest {

	@NotBlank(message = "Sekolah wajib diisi")
	private String sekolahId;

	@NotNull(message = "Mulai periode wajib diisi")
	private LocalDate startPeriod;

	@NotNull(message = "Akhir periode wajib diisi")
	private LocalDate endPeriod;

	@NotNull(message = "Total anggaran wajib diisi")
	@Positive(message = "Total anggaran harus lebih dari 0")
	private Integer totalAnggaran;

	@NotNull(message = "Status wajib diisi")
	@Pattern(regexp = "AKTIF|NONAKTIF", message = "Status harus AKTIF atau NONAKTIF")
	private String status;

	@Size(max = 255, message = "Deskripsi maksimal 255 karakter")
	private String description;

}
