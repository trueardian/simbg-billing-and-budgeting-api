package apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatistikItemResponse {

	private String status;

	private long jumlah;

	private long totalNominal;

}
