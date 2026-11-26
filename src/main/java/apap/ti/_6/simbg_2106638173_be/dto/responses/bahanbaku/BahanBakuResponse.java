package apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BahanBakuResponse {

	private String id;
	private String nama;
	private String status;

}
