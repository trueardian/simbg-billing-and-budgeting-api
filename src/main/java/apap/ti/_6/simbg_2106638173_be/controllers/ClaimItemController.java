package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.UpdateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.claimitem.ClaimItemResponse;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.services.ClaimItemService;
import apap.ti._6.simbg_2106638173_be.utils.DapurScope;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/claim/{claimId}/item")
public class ClaimItemController {

	private final ClaimItemService claimItemService;

	public ClaimItemController(ClaimItemService claimItemService) {
		this.claimItemService = claimItemService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<ClaimItemResponse>>> findAll(@PathVariable String claimId, @AuthenticationPrincipal Jwt actor) {
		List<ClaimItemResponse> claimItemResponses = claimItemService.findAllByClaimId(claimId, DapurScope.from(actor)).stream()
				.map(ClaimItem::toResponse)
				.toList();

		BaseResponse<List<ClaimItemResponse>> response = BaseResponse.<List<ClaimItemResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Claim items retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(claimItemResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<ClaimItemResponse>> findById(@PathVariable String claimId, @PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		ClaimItem claimItem = claimItemService.findById(claimId, id, DapurScope.from(actor));

		BaseResponse<ClaimItemResponse> response = BaseResponse.<ClaimItemResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Claim item retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(claimItem.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@PostMapping
	public ResponseEntity<BaseResponse<ClaimItemResponse>> create(@PathVariable String claimId, @Valid @RequestBody CreateClaimItemRequest request, @AuthenticationPrincipal Jwt actor) {
		ClaimItem claimItem = claimItemService.create(claimId, request, DapurScope.from(actor));

		BaseResponse<ClaimItemResponse> response = BaseResponse.<ClaimItemResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Claim item created successfully")
				.timestamp(OffsetDateTime.now())
				.data(claimItem.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PutMapping("/{id}")
	public ResponseEntity<BaseResponse<ClaimItemResponse>> update(@PathVariable String claimId, @PathVariable String id, @Valid @RequestBody UpdateClaimItemRequest request, @AuthenticationPrincipal Jwt actor) {
		ClaimItem claimItem = claimItemService.update(claimId, id, request, DapurScope.from(actor));

		BaseResponse<ClaimItemResponse> response = BaseResponse.<ClaimItemResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Claim item updated successfully")
				.timestamp(OffsetDateTime.now())
				.data(claimItem.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
