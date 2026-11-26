package apap.ti._6.simbg_2106638173_be.dto.responses.dendainsiden;

import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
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
public class DendaInsidenResponse {

	private String id;

	private String laporanInsidenId;

	private String sekolahId;

	private String jenisDenda;

	private Long nominal;

	private String alasanPenetapan;

	private String status;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime ditetapkanAt;

	private String ditetapkanOleh;

	private String alasanPembatalan;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime statusDiubahAt;

	private String statusDiubahOleh;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime updatedAt;

	private LaporanInsidenResponse laporanInsiden;

}
