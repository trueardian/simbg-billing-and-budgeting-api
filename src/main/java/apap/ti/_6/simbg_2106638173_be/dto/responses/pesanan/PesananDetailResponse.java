package apap.ti._6.simbg_2106638173_be.dto.responses.pesanan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PesananDetailResponse {

	private String id;

	private String bahanBakuId;

	private String namaBahan;

	private Double jumlahDiterima;

	private Long hargaSatuan;

	private Long nilaiDiterima;

}
