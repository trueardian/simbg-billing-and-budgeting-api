package apap.ti._6.simbg_2106638173_be.models;

import apap.ti._6.simbg_2106638173_be.dto.responses.buktipengeluaran.BuktiPengeluaranResponse;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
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
@Table(name = "bukti_pengeluaran")
public class BuktiPengeluaran {

	@Id
	private String id;

	@ManyToOne
	@JoinColumn(name = "claim_item_id", nullable = false)
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private ClaimItem claimItem;

	@Column(nullable = false)
	private String namaFile;

	@Column(nullable = false)
	private String fileUrl;

	@Column(nullable = false)
	private String tipeFile;

	@Column(nullable = false)
	private String uploadedBy;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	public BuktiPengeluaranResponse toResponse() {
		return BuktiPengeluaranResponse.builder()
				.id(id)
				.claimItemId(claimItem.getId())
				.namaFile(namaFile)
				.fileUrl(fileUrl)
				.tipeFile(tipeFile)
				.uploadedBy(uploadedBy)
				.createdAt(createdAt)
				.build();
	}

}
