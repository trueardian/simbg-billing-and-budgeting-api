package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.anggaran.AnggaranResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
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
@Table(name = "anggaran", check = @CheckConstraint(name = "anggaran_period_valid", constraint = "end_period >= start_period"))
public class Anggaran extends BaseEntity {

	@Id
	private String id;

	@Column(nullable = false)
	private LocalDate startPeriod;

	@Column(nullable = false)
	private LocalDate endPeriod;

	@Column(nullable = false, check = @CheckConstraint(name = "anggaran_total_anggaran_positive", constraint = "total_anggaran > 0"))
	private Long totalAnggaran;

	@Column(nullable = false, check = @CheckConstraint(name = "anggaran_status_valid", constraint = "status IN ('AKTIF', 'NONAKTIF')"))
	private String status;

	private String description;

	// Integrasi SIMBG2: AnggaranServiceImpl.create harus memeriksa sekolahId lewat GET /api/internal/sekolah/{sekolahId}.
	// Kembalikan 404 jika sekolah tidak ditemukan dan 503 jika SIMBG2 tidak tersedia, tanpa menyimpan anggaran.
	@Column(nullable = false)
	private String sekolahId;

	@OneToMany(mappedBy = "anggaran")
	@Builder.Default
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private List<BudgetComponent> budgetComponents = new ArrayList<>();

	public AnggaranResponse toResponse() {
		long totalAllocated = budgetComponents.stream()
				.mapToLong(BudgetComponent::getAllocatedAmount)
				.sum();

		return AnggaranResponse.builder()
				.id(id)
				.startPeriod(startPeriod)
				.endPeriod(endPeriod)
				.totalAnggaran(totalAnggaran)
				.status(status)
				.description(description)
				.createdAt(getCreatedAt())
				.updatedAt(getUpdatedAt())
				.sekolahId(sekolahId)
				.totalAllocated(totalAllocated)
				.remainingAmount(totalAnggaran - totalAllocated)
				.build();
	}

}
