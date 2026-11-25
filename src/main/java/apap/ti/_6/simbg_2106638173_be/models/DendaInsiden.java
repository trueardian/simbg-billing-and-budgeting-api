package apap.ti._6.simbg_2106638173_be.models;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

	// Integrasi SIMBG2: saat endpoint penetapan denda dibuat, periksa laporanInsidenId lewat GET /api/internal/insiden/{id}.
	// Tolak laporan yang tidak ditemukan (404) dan kembalikan 503 jika SIMBG2 tidak tersedia, tanpa menyimpan denda.
	// sekolahId diisi dari sekolahId laporan tersebut, bukan dari request.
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

}
