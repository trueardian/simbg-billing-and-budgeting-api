package apap.ti._6.simbg_2106638173_be.dto.responses.budgetcomponent;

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
public class BudgetComponentResponse {

	private String id;

	private String componentName;

	private Long allocatedAmount;

	private Long maxRate;

	private String rateBasis;

	private String description;

	private String bahanBakuId;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime updatedAt;

	private String anggaranId;

	private Long usedAmount;

	private Long remainingAmount;

}
