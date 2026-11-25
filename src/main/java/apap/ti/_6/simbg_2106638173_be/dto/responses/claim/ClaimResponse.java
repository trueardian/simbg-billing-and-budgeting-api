package apap.ti._6.simbg_2106638173_be.dto.responses.claim;

import apap.ti._6.simbg_2106638173_be.dto.responses.claimitem.ClaimItemResponse;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimResponse {

	private String id;

	private LocalDate claimDate;

	private Long totalClaim;

	private String status;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime submittedAt;

	private String submittedBy;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime approvedAt;

	private String approvedBy;

	private String rejectedBy;

	private String rejectedReason;

	private String description;

	private Integer rejectionCount;

	private String dapurId;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime createdAt;

	@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
	private LocalDateTime updatedAt;

	private String anggaranId;

	private List<ClaimItemResponse> claimItems;

}
