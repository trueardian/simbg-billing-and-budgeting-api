package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananResponse;
import apap.ti._6.simbg_2106638173_be.services.ClaimItemService;
import apap.ti._6.simbg_2106638173_be.utils.DapurScope;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pesanan")
public class PesananController {

	private final ClaimItemService claimItemService;

	public PesananController(ClaimItemService claimItemService) {
		this.claimItemService = claimItemService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<PesananResponse>>> findAll(@RequestParam(required = false) String dapurId, @AuthenticationPrincipal Jwt actor) {
		List<PesananResponse> pesananResponses = claimItemService.findAllPesanan(dapurId, DapurScope.from(actor));

		BaseResponse<List<PesananResponse>> response = BaseResponse.<List<PesananResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Purchase orders retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(pesananResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<PesananResponse>> findById(@PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		PesananResponse pesananResponse = claimItemService.findPesananById(id, DapurScope.from(actor));

		BaseResponse<PesananResponse> response = BaseResponse.<PesananResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Purchase order retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(pesananResponse)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
