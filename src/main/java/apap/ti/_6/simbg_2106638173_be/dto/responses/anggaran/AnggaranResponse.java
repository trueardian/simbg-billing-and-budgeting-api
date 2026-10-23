package apap.ti._6.simbg_2106638173_be.dto.responses.anggaran;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnggaranResponse {

	private String id;

	private LocalDate startPeriod;

	private LocalDate endPeriod;

	private Integer totalAnggaran;

	private String status;

	private String description;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime updatedAt;

	private String sekolahId;

	private String namaSekolah;

	private Integer totalAllocated;

	private Integer remainingAmount;

}
