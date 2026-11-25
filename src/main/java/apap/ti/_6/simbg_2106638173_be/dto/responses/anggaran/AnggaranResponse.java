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

	private Long totalAnggaran;

	private String status;

	private String description;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime updatedAt;

	// Integrasi SIMBG2: tambahkan namaSekolah dari GET /api/internal/sekolah/{sekolahId} (atau daftar GET /api/internal/sekolah
	// untuk daftar anggaran). Jika SIMBG2 tidak tersedia, kosongkan namaSekolah dan tetap kembalikan data anggaran lokal.
	private String sekolahId;

	private Long totalAllocated;

	private Long remainingAmount;

}
