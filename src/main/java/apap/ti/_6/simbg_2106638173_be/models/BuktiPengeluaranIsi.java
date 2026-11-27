package apap.ti._6.simbg_2106638173_be.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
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
@Table(name = "bukti_pengeluaran_isi")
public class BuktiPengeluaranIsi {

	public static final int MAX_SIZE_BYTES = 5 * 1024 * 1024;

	@Id
	private String buktiPengeluaranId;

	@OneToOne
	@MapsId
	@JoinColumn(name = "bukti_pengeluaran_id")
	private BuktiPengeluaran buktiPengeluaran;

	@Column(nullable = false, columnDefinition = "bytea")
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private byte[] isi;

}
