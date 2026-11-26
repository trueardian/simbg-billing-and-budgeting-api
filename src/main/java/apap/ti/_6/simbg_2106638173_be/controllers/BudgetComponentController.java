package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.UpdateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.budgetcomponent.BudgetComponentResponse;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.services.BudgetComponentService;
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
@RequestMapping("/anggaran/{anggaranId}/komponen")
public class BudgetComponentController {

	private final BudgetComponentService budgetComponentService;

	public BudgetComponentController(BudgetComponentService budgetComponentService) {
		this.budgetComponentService = budgetComponentService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<BudgetComponentResponse>>> findAll(@PathVariable String anggaranId) {
		List<BudgetComponentResponse> budgetComponentResponses = budgetComponentService.findAllByAnggaranId(anggaranId).stream()
				.map(BudgetComponent::toResponse)
				.toList();

		BaseResponse<List<BudgetComponentResponse>> response = BaseResponse.<List<BudgetComponentResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Budget components retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(budgetComponentResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<BudgetComponentResponse>> findById(@PathVariable String anggaranId, @PathVariable String id) {
		BudgetComponent budgetComponent = budgetComponentService.findById(anggaranId, id);

		BaseResponse<BudgetComponentResponse> response = BaseResponse.<BudgetComponentResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Budget component retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(budgetComponent.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@PostMapping
	public ResponseEntity<BaseResponse<BudgetComponentResponse>> create(@PathVariable String anggaranId, @Valid @RequestBody CreateBudgetComponentRequest request, @AuthenticationPrincipal Jwt actor) {
		BudgetComponent budgetComponent = budgetComponentService.create(anggaranId, request, actor.getTokenValue());

		BaseResponse<BudgetComponentResponse> response = BaseResponse.<BudgetComponentResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Budget component created successfully")
				.timestamp(OffsetDateTime.now())
				.data(budgetComponent.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PutMapping("/{id}")
	public ResponseEntity<BaseResponse<BudgetComponentResponse>> update(@PathVariable String anggaranId, @PathVariable String id, @Valid @RequestBody UpdateBudgetComponentRequest request, @AuthenticationPrincipal Jwt actor) {
		BudgetComponent budgetComponent = budgetComponentService.update(anggaranId, id, request, actor.getTokenValue());

		BaseResponse<BudgetComponentResponse> response = BaseResponse.<BudgetComponentResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Budget component updated successfully")
				.timestamp(OffsetDateTime.now())
				.data(budgetComponent.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
