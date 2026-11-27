package apap.ti._6.simbg_2106638173_be.dto.requests.claimitem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateClaimItemRequest {

	@NotBlank(message = "Komponen anggaran wajib diisi")
	private String budgetComponentId;

	@NotBlank(message = "Deskripsi wajib diisi")
	@Size(max = 255, message = "Deskripsi maksimal 255 karakter")
	private String description;

	@NotNull(message = "Jumlah wajib diisi")
	@Positive(message = "Jumlah harus lebih dari 0")
	private Integer quantity;

	@NotNull(message = "Harga satuan wajib diisi")
	@Positive(message = "Harga satuan harus lebih dari 0")
	private Long unitPrice;

	@Size(max = 255, message = "Pesanan maksimal 255 karakter")
	@Pattern(regexp = "\\S+", message = "Pesanan tidak boleh kosong atau berisi spasi")
	private String pesananId;

}
