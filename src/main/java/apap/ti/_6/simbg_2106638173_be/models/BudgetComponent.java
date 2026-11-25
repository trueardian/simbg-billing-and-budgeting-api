package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.budgetcomponent.BudgetComponentResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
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
@Table(name = "budget_component")
public class BudgetComponent extends BaseEntity {

	@Id
	private String id;

	@Column(nullable = false, check = @CheckConstraint(name = "budget_component_component_name_not_blank", constraint = "trim(component_name) <> ''"))
	private String componentName;

	@Column(nullable = false, check = @CheckConstraint(name = "budget_component_allocated_amount_positive", constraint = "allocated_amount > 0"))
	private Long allocatedAmount;

	@Column(nullable = false, check = @CheckConstraint(name = "budget_component_max_rate_positive", constraint = "max_rate > 0"))
	private Long maxRate;

	@Column(nullable = false, check = @CheckConstraint(name = "budget_component_rate_basis_valid", constraint = "rate_basis IN ('PER_PORSI', 'PER_HARI', 'TOTAL')"))
	private String rateBasis;

	private String description;

	// Integrasi SIMBG1 atau SIMBG4 (sumber bahan baku belum disepakati): BudgetComponentServiceImpl.create dan update harus
	// memeriksa bahanBakuId lewat endpoint internal bahan baku milik service yang disepakati, misalnya GET /api/internal/bahan-baku
	// di SIMBG1. Tolak bahan baku yang tidak ada atau nonaktif, dan isi componentName dari nama bahan baku.
	private String bahanBakuId;

	@ManyToOne
	@JoinColumn(name = "anggaran_id", nullable = false)
	private Anggaran anggaran;

	@OneToMany(mappedBy = "budgetComponent")
	@Builder.Default
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private List<ClaimItem> claimItems = new ArrayList<>();

	public long calculateUsedAmount() {
		return usedClaimItems()
				.mapToLong(ClaimItem::getAmount)
				.sum();
	}

	public long calculateHighestUsedUnitPrice() {
		return usedClaimItems()
				.mapToLong(ClaimItem::getUnitPrice)
				.max()
				.orElse(0);
	}

	private Stream<ClaimItem> usedClaimItems() {
		return claimItems.stream()
				.filter(claimItem -> !claimItem.getClaim().getStatus().equals("DIBATALKAN"))
				.filter(claimItem -> !claimItem.getClaim().isFinallyRejected());
	}

	public BudgetComponentResponse toResponse() {
		long usedAmount = calculateUsedAmount();

		return BudgetComponentResponse.builder()
				.id(id)
				.componentName(componentName)
				.allocatedAmount(allocatedAmount)
				.maxRate(maxRate)
				.rateBasis(rateBasis)
				.description(description)
				.bahanBakuId(bahanBakuId)
				.createdAt(getCreatedAt())
				.updatedAt(getUpdatedAt())
				.anggaranId(anggaran.getId())
				.usedAmount(usedAmount)
				.remainingAmount(allocatedAmount - usedAmount)
				.build();
	}

}
