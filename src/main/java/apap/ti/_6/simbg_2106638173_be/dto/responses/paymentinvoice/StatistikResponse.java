package apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatistikResponse {

	private List<StatistikItemResponse> claimStatistics;

	private List<StatistikItemResponse> invoiceStatistics;

}
