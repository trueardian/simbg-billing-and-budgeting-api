package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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
@Table(name = "sekolah")
public class Sekolah extends BaseEntity {

	@Id
	private String id;

	@Column(nullable = false, check = @CheckConstraint(name = "sekolah_nama_not_blank", constraint = "trim(nama) <> ''"))
	private String nama;

	@Column(nullable = false, check = @CheckConstraint(name = "sekolah_education_level_valid", constraint = "education_level IN ('SD', 'SMP', 'SMA', 'SMK')"))
	private String educationLevel;

	@Column(nullable = false)
	private String address;

	public SekolahResponse toResponse() {
		return SekolahResponse.builder()
				.id(id)
				.nama(nama)
				.educationLevel(educationLevel)
				.address(address)
				.build();
	}

}
