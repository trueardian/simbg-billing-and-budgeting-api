package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.claim.ClaimResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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

	public static final int MAX_REJECTIONS = 3;

	@Id
	private String id;

	@Column(nullable = false)
	private LocalDate claimDate;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_total_claim_not_negative", constraint = "total_claim >= 0"))
	private Long totalClaim;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_status_valid", constraint = "status IN ('DRAFT', 'DIAJUKAN', 'DISETUJUI', 'DITOLAK', 'DIBATALKAN')"))
	private String status;

	private LocalDateTime submittedAt;

	private String submittedBy;

	private LocalDateTime approvedAt;

	private String approvedBy;

	private String rejectedBy;

	private String rejectedReason;

	private String description;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_rejection_count_valid", constraint = "rejection_count BETWEEN 0 AND " + MAX_REJECTIONS))
	private Integer rejectionCount;

	// Integrasi SIMBG4: dapurId menjadi filter GET /api/internal/pesanan?dapurId={dapurId} saat memilih pesanan untuk klaim
	// pengadaan. Claim yang dibuat ADMIN tidak punya dapurId karena token ADMIN tidak membawanya. Tentukan sumbernya saat
	// integrasi, misalnya pilihan dapur dari GET /api/dapur di SIMBG3. FE tidak boleh memanggil /api/internal SIMBG4, jadi
	// SIMBG5 perlu menyediakan endpoint publik daftar dan detail pesanan yang meneruskan GET /api/internal/pesanan dan
	// GET /api/internal/pesanan/{id}.
	private String dapurId;

	@ManyToOne
	@JoinColumn(name = "anggaran_id", nullable = false)
	private Anggaran anggaran;

	@OneToMany(mappedBy = "claim")
	@OrderBy("id ASC")
	@Builder.Default
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private List<ClaimItem> claimItems = new ArrayList<>();

	public boolean isFinallyRejected() {
		return status.equals("DITOLAK") && rejectionCount >= MAX_REJECTIONS;
	}

	public boolean isVisibleTo(String dapurScope) {
		return dapurScope == null || dapurScope.equals(dapurId);
	}

	public ClaimResponse toResponse() {
		return ClaimResponse.builder()
				.id(id)
				.claimDate(claimDate)
				.totalClaim(totalClaim)
				.status(status)
				.submittedAt(submittedAt)
				.submittedBy(submittedBy)
				.approvedAt(approvedAt)
				.approvedBy(approvedBy)
				.rejectedBy(rejectedBy)
				.rejectedReason(rejectedReason)
				.description(description)
				.rejectionCount(rejectionCount)
				.dapurId(dapurId)
				.createdAt(getCreatedAt())
				.updatedAt(getUpdatedAt())
				.anggaranId(anggaran.getId())
				.claimItems(claimItems.stream()
						.map(ClaimItem::toResponse)
						.toList())
				.build();
	}

}
