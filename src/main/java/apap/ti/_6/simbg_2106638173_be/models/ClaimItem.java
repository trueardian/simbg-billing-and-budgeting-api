package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.claimitem.ClaimItemResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "claim_item", check = @CheckConstraint(name = "claim_item_amount_valid", constraint = "amount = quantity * unit_price"))
public class ClaimItem {

	@Id
	private String id;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_item_description_not_blank", constraint = "trim(description) <> ''"))
	private String description;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_item_quantity_positive", constraint = "quantity > 0"))
	private Integer quantity;

	@Column(nullable = false, check = @CheckConstraint(name = "claim_item_unit_price_positive", constraint = "unit_price > 0"))
	private Long unitPrice;

	@Column(nullable = false)
	private Long amount;

	// Integrasi SIMBG4: ClaimItemServiceImpl.create dan update harus memeriksa pesananId lewat GET /api/internal/pesanan/{id}.
	// Pesanan harus berstatus SELESAI atau DITUTUP, dapurId-nya sama dengan Claim.dapurId, amount tidak melebihi total nilai
	// diterima, dan satu pesanan tidak boleh diklaim dua kali. Kembalikan 404 jika pesanan tidak ditemukan dan 503 jika SIMBG4
	// tidak tersedia.
	private String pesananId;

	@ManyToOne
	@JoinColumn(name = "claim_id", nullable = false)
	private Claim claim;

	@ManyToOne
	@JoinColumn(name = "budget_component_id", nullable = false)
	private BudgetComponent budgetComponent;

	public ClaimItemResponse toResponse() {
		return ClaimItemResponse.builder()
				.id(id)
				.description(description)
				.quantity(quantity)
				.unitPrice(unitPrice)
				.amount(amount)
				.pesananId(pesananId)
				.claimId(claim.getId())
				.budgetComponentId(budgetComponent.getId())
				.componentName(budgetComponent.getComponentName())
				.rateBasis(budgetComponent.getRateBasis())
				.maxRate(budgetComponent.getMaxRate())
				.build();
	}

}
