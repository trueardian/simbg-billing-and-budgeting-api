package apap.ti._6.simbg_2106638173_be.models;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(name = "claim")
public class Claim extends BaseEntity {

	@Id
	private String id;

	@Column(nullable = false)
	private LocalDate claimDate;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_total_claim_not_negative", constraint = "total_claim >= 0"))
	private Integer totalClaim;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_status_valid", constraint = "status IN ('DRAFT', 'DIAJUKAN', 'DIVERIFIKASI', 'DISETUJUI', 'DITOLAK', 'DIBATALKAN')"))
	private String status;

	private LocalDateTime submittedAt;

	private LocalDateTime approvedAt;

	private String approvedBy;

	private String rejectedReason;

	private String description;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_rejection_count_not_negative", constraint = "rejection_count >= 0"))
	private Integer rejectionCount;

	@ManyToOne
	@JoinColumn(name = "anggaran_id", nullable = false)
	private Anggaran anggaran;

	@OneToMany(mappedBy = "claim")
	@Builder.Default
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private List<ClaimItem> claimItems = new ArrayList<>();

}
