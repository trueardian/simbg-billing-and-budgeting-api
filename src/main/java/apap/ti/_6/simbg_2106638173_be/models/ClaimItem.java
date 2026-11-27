package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.claimitem.ClaimItemResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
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
@Table(name = "claim_item", check = {
		@CheckConstraint(name = "claim_item_amount_valid", constraint = "amount = quantity * unit_price"),
		@CheckConstraint(name = "claim_item_active_pesanan_valid", constraint = "active_pesanan_id IS NULL OR active_pesanan_id = pesanan_id")
})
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

	private String pesananId;

	@Column(unique = true)
	private String activePesananId;

	@ManyToOne
	@JoinColumn(name = "claim_id", nullable = false)
	private Claim claim;

	@ManyToOne
	@JoinColumn(name = "budget_component_id", nullable = false)
	private BudgetComponent budgetComponent;

	@OneToMany(mappedBy = "claimItem")
	@OrderBy("id ASC")
	@Builder.Default
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private List<BuktiPengeluaran> buktiPengeluaran = new ArrayList<>();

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
				.buktiPengeluaran(buktiPengeluaran.stream()
						.map(BuktiPengeluaran::toResponse)
						.toList())
				.build();
	}

}
