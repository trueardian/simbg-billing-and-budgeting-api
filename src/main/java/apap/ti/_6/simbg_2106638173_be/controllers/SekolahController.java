package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import apap.ti._6.simbg_2106638173_be.services.SekolahService;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sekolah")
public class SekolahController {

	private final SekolahService sekolahService;

	public SekolahController(SekolahService sekolahService) {
		this.sekolahService = sekolahService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<SekolahResponse>>> findAll() {
		List<SekolahResponse> sekolahResponses = sekolahService.findAll().stream()
				.map(Sekolah::toResponse)
				.toList();

		BaseResponse<List<SekolahResponse>> response = BaseResponse.<List<SekolahResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Schools retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(sekolahResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
