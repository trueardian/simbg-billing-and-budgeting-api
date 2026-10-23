package apap.ti._6.simbg_2106638173_be.dto.responses.home;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HomeResponse {

	private long jumlahSekolah;

	private long totalAnggaran;

	private long jumlahInvoice;

	private long totalNominalInvoice;

}
