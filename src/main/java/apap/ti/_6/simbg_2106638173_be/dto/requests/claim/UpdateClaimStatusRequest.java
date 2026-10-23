package apap.ti._6.simbg_2106638173_be.dto.requests.claim;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateClaimStatusRequest {

	@NotNull(message = "Status wajib diisi")
	@Pattern(regexp = "DIAJUKAN|DIVERIFIKASI|DISETUJUI|DITOLAK|DIBATALKAN", message = "Status harus DIAJUKAN, DIVERIFIKASI, DISETUJUI, DITOLAK, atau DIBATALKAN")
	private String status;

	@Size(max = 255, message = "Nama penyetuju maksimal 255 karakter")
	private String approvedBy;

	@Size(max = 255, message = "Alasan penolakan maksimal 255 karakter")
	private String rejectedReason;

}
