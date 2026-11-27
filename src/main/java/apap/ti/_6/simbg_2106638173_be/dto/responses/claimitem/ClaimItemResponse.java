package apap.ti._6.simbg_2106638173_be.dto.responses.claimitem;

import apap.ti._6.simbg_2106638173_be.dto.responses.buktipengeluaran.BuktiPengeluaranResponse;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimItemResponse {

	private String id;

	private String description;

	private Integer quantity;

	private Long unitPrice;

	private Long amount;

	private String pesananId;

	private String claimId;

	private String budgetComponentId;

	private String componentName;

	private String rateBasis;

	private Long maxRate;

	private List<BuktiPengeluaranResponse> buktiPengeluaran;

}
