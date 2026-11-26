package apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LaporanInsidenResponse {

	private String id;

	private String sekolahId;

	private String namaSekolah;

	private LocalDate tanggalKejadian;

	private String jenis;

	private String tingkatKeparahan;

	private Integer jumlahTerdampak;

	private String deskripsi;

	private String status;

	private String dendaId;

	private Boolean dapatDidenda;

}
