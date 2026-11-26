package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.dendainsiden.DendaInsidenResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.LocalDateTime;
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
@Table(name = "denda_insiden")
public class DendaInsiden extends BaseEntity {

	@Id
	private String id;

	@Column(nullable = false, unique = true)
	private String laporanInsidenId;

	@Column(nullable = false)
	private String sekolahId;

	@Column(nullable = false, check = @CheckConstraint(name = "denda_insiden_jenis_denda_not_blank", constraint = "trim(jenis_denda) <> ''"))
	private String jenisDenda;

	@Column(nullable = false, check = @CheckConstraint(name = "denda_insiden_nominal_positive", constraint = "nominal > 0"))
	private Long nominal;

	@Column(nullable = false, check = @CheckConstraint(name = "denda_insiden_alasan_penetapan_not_blank", constraint = "trim(alasan_penetapan) <> ''"))
	private String alasanPenetapan;

	@Column(nullable = false, check = @CheckConstraint(name = "denda_insiden_status_valid", constraint = "status IN ('DITETAPKAN', 'LUNAS', 'DIBATALKAN')"))
	private String status;

	@Column(nullable = false)
	private LocalDateTime ditetapkanAt;

	@Column(nullable = false)
	private String ditetapkanOleh;

	private String alasanPembatalan;

	private LocalDateTime statusDiubahAt;

	private String statusDiubahOleh;

	@Transient
	private LaporanInsidenResponse laporanInsiden;

	public DendaInsidenResponse toResponse() {
		return DendaInsidenResponse.builder()
				.id(id)
				.laporanInsidenId(laporanInsidenId)
				.sekolahId(sekolahId)
				.jenisDenda(jenisDenda)
				.nominal(nominal)
				.alasanPenetapan(alasanPenetapan)
				.status(status)
				.ditetapkanAt(ditetapkanAt)
				.ditetapkanOleh(ditetapkanOleh)
				.alasanPembatalan(alasanPembatalan)
				.statusDiubahAt(statusDiubahAt)
				.statusDiubahOleh(statusDiubahOleh)
				.createdAt(getCreatedAt())
				.updatedAt(getUpdatedAt())
				.laporanInsiden(laporanInsiden)
				.build();
	}

}
