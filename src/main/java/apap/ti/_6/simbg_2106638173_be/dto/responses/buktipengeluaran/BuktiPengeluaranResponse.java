package apap.ti._6.simbg_2106638173_be.dto.responses.buktipengeluaran;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BuktiPengeluaranResponse {

	private String id;

	private String claimItemId;

	private String namaFile;

	private String fileUrl;

	private String tipeFile;

	private String uploadedBy;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

}
