package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.anggaran.AnggaranResponse;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.services.AnggaranService;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/anggaran")
public class AnggaranController {

	private final AnggaranService anggaranService;

	public AnggaranController(AnggaranService anggaranService) {
		this.anggaranService = anggaranService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<AnggaranResponse>>> findAll() {
		List<AnggaranResponse> anggaranResponses = anggaranService.findAll().stream()
				.map(Anggaran::toResponse)
				.toList();

		BaseResponse<List<AnggaranResponse>> response = BaseResponse.<List<AnggaranResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Anggaran retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(anggaranResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
