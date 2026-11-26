package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.services.SekolahApiService;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sekolah")
public class SekolahController {

	private final SekolahApiService sekolahApiService;

	public SekolahController(SekolahApiService sekolahApiService) {
		this.sekolahApiService = sekolahApiService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<SekolahResponse>>> findAll() {
		List<SekolahResponse> sekolahResponses = sekolahApiService.findAll();

		BaseResponse<List<SekolahResponse>> response = BaseResponse.<List<SekolahResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Schools retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(sekolahResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<SekolahResponse>> findById(@PathVariable String id) {
		SekolahResponse sekolahResponse = sekolahApiService.findById(id);

		BaseResponse<SekolahResponse> response = BaseResponse.<SekolahResponse>builder()
				.status(HttpStatus.OK.value())
				.message("School retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(sekolahResponse)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
