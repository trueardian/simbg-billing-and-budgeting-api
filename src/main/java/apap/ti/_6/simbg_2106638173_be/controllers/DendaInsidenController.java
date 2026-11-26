package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.CreateDendaInsidenRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.UpdateDendaInsidenStatusRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.dendainsiden.DendaInsidenResponse;
import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import apap.ti._6.simbg_2106638173_be.services.DendaInsidenService;
import apap.ti._6.simbg_2106638173_be.utils.OperatorScope;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/denda")
public class DendaInsidenController {

	private final DendaInsidenService dendaInsidenService;

	public DendaInsidenController(DendaInsidenService dendaInsidenService) {
		this.dendaInsidenService = dendaInsidenService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<DendaInsidenResponse>>> findAll(@AuthenticationPrincipal Jwt actor) {
		List<DendaInsidenResponse> dendaResponses = dendaInsidenService.findAll(OperatorScope.from(actor)).stream()
				.map(DendaInsiden::toResponse)
				.toList();

		BaseResponse<List<DendaInsidenResponse>> response = BaseResponse.<List<DendaInsidenResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Incident penalties retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(dendaResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<DendaInsidenResponse>> findById(@PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		DendaInsiden dendaInsiden = dendaInsidenService.findById(id, OperatorScope.from(actor));

		BaseResponse<DendaInsidenResponse> response = BaseResponse.<DendaInsidenResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Incident penalty retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(dendaInsiden.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@PostMapping
	public ResponseEntity<BaseResponse<DendaInsidenResponse>> create(@Valid @RequestBody CreateDendaInsidenRequest request, @AuthenticationPrincipal Jwt actor) {
		DendaInsiden dendaInsiden = dendaInsidenService.create(request, actor.getSubject());

		BaseResponse<DendaInsidenResponse> response = BaseResponse.<DendaInsidenResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Incident penalty created successfully")
				.timestamp(OffsetDateTime.now())
				.data(dendaInsiden.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<BaseResponse<DendaInsidenResponse>> updateStatus(@PathVariable String id,
			@Valid @RequestBody UpdateDendaInsidenStatusRequest request, @AuthenticationPrincipal Jwt actor) {
		DendaInsiden dendaInsiden = dendaInsidenService.updateStatus(id, request, actor.getSubject());

		BaseResponse<DendaInsidenResponse> response = BaseResponse.<DendaInsidenResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Incident penalty status updated successfully")
				.timestamp(OffsetDateTime.now())
				.data(dendaInsiden.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
