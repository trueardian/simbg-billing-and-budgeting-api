package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import apap.ti._6.simbg_2106638173_be.services.DendaInsidenService;
import apap.ti._6.simbg_2106638173_be.utils.OperatorScope;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/insiden")
public class LaporanInsidenController {

	private final DendaInsidenService dendaInsidenService;

	public LaporanInsidenController(DendaInsidenService dendaInsidenService) {
		this.dendaInsidenService = dendaInsidenService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<LaporanInsidenResponse>>> findAll(@AuthenticationPrincipal Jwt actor) {
		List<LaporanInsidenResponse> laporanResponses = dendaInsidenService.findAllLaporan(OperatorScope.from(actor));

		BaseResponse<List<LaporanInsidenResponse>> response = BaseResponse.<List<LaporanInsidenResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Incident reports retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(laporanResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<LaporanInsidenResponse>> findById(@PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		LaporanInsidenResponse laporanResponse = dendaInsidenService.findLaporanById(id, OperatorScope.from(actor));

		BaseResponse<LaporanInsidenResponse> response = BaseResponse.<LaporanInsidenResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Incident report retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(laporanResponse)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
