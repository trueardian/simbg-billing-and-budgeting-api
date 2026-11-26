package apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateDendaInsidenRequest {

	@NotBlank(message = "Laporan insiden wajib diisi")
	@Size(max = 255, message = "ID laporan insiden maksimal 255 karakter")
	private String laporanInsidenId;

	@NotBlank(message = "Jenis denda wajib diisi")
	@Size(max = 255, message = "Jenis denda maksimal 255 karakter")
	private String jenisDenda;

	@NotNull(message = "Nominal denda wajib diisi")
	@Positive(message = "Nominal denda harus lebih dari 0")
	private Long nominal;

	@NotBlank(message = "Alasan penetapan wajib diisi")
	@Size(max = 255, message = "Alasan penetapan maksimal 255 karakter")
	private String alasanPenetapan;

}
