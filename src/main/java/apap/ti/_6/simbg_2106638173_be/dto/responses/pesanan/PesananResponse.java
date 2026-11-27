package apap.ti._6.simbg_2106638173_be.dto.responses.pesanan;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PesananResponse {

	private String id;

	private String dapurId;

	private PemasokResponse pemasok;

	private LocalDate tanggalPesanan;

	private String status;

	private List<PesananDetailResponse> detail;

	private Long totalNilaiDiterima;

	private String claimItemId;

}
