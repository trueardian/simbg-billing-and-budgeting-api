package apap.ti._6.simbg_2106638173_be.models;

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
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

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
	private Integer allocatedAmount;

	@Column(nullable = false)
	private Integer maxRate;

	@Column(nullable = false, check = @CheckConstraint(name = "budget_component_rate_basis_valid", constraint = "rate_basis IN ('PER_PORSI', 'PER_HARI', 'TOTAL')"))
	private String rateBasis;

	private String description;

	@ManyToOne
	@JoinColumn(name = "anggaran_id", nullable = false)
	private Anggaran anggaran;

}
