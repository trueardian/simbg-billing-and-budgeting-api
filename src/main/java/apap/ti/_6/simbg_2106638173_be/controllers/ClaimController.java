package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.requests.claim.CreateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimStatusRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.claim.ClaimResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.RoleAccessDeniedException;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.services.ClaimService;
import apap.ti._6.simbg_2106638173_be.utils.DapurScope;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/claim")
public class ClaimController {

	private final ClaimService claimService;

	public ClaimController(ClaimService claimService) {
		this.claimService = claimService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<ClaimResponse>>> findAll(@AuthenticationPrincipal Jwt actor) {
		List<ClaimResponse> claimResponses = claimService.findAll(DapurScope.from(actor)).stream()
				.map(Claim::toResponse)
				.toList();

		BaseResponse<List<ClaimResponse>> response = BaseResponse.<List<ClaimResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Claims retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(claimResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<ClaimResponse>> findById(@PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		Claim claim = claimService.findById(id, DapurScope.from(actor));

		BaseResponse<ClaimResponse> response = BaseResponse.<ClaimResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Claim retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(claim.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@PostMapping
	public ResponseEntity<BaseResponse<ClaimResponse>> create(@Valid @RequestBody CreateClaimRequest request, @AuthenticationPrincipal Jwt actor) {
		String dapurScope = DapurScope.from(actor);
		String dapurId = dapurScope != null ? dapurScope : request.getDapurId();
		Claim claim = claimService.create(request, actor.getSubject(), dapurId);

		BaseResponse<ClaimResponse> response = BaseResponse.<ClaimResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Claim created successfully")
				.timestamp(OffsetDateTime.now())
				.data(claim.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PutMapping("/{id}")
	public ResponseEntity<BaseResponse<ClaimResponse>> update(@PathVariable String id, @Valid @RequestBody UpdateClaimRequest request, @AuthenticationPrincipal Jwt actor) {
		Claim claim = claimService.update(id, request, DapurScope.from(actor));

		BaseResponse<ClaimResponse> response = BaseResponse.<ClaimResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Claim updated successfully")
				.timestamp(OffsetDateTime.now())
				.data(claim.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<BaseResponse<ClaimResponse>> updateStatus(@PathVariable String id,
			@Valid @RequestBody UpdateClaimStatusRequest request, @AuthenticationPrincipal Jwt actor) {
		String role = actor.getClaimAsString("role");
		boolean allowed = switch (request.getStatus()) {
			case "DIAJUKAN" -> role.equals("ADMIN") || role.equals("KEPALA_SPPG");
			case "DISETUJUI", "DITOLAK", "DIBATALKAN" -> role.equals("ADMIN") || role.equals("KOORDINATOR_BGN");
			default -> false;
		};
		if (!allowed) {
			throw new RoleAccessDeniedException();
		}

		Claim claim = claimService.updateStatus(id, request, actor.getSubject(), DapurScope.from(actor));

		BaseResponse<ClaimResponse> response = BaseResponse.<ClaimResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Claim status updated successfully")
				.timestamp(OffsetDateTime.now())
				.data(claim.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
