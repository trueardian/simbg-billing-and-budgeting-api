package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.buktipengeluaran.BuktiPengeluaranResponse;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaranIsi;
import apap.ti._6.simbg_2106638173_be.services.BuktiPengeluaranService;
import apap.ti._6.simbg_2106638173_be.utils.DapurScope;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/claim/{claimId}/item/{claimItemId}/bukti")
public class BuktiPengeluaranController {

	private final BuktiPengeluaranService buktiPengeluaranService;

	public BuktiPengeluaranController(BuktiPengeluaranService buktiPengeluaranService) {
		this.buktiPengeluaranService = buktiPengeluaranService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<List<BuktiPengeluaranResponse>>> findAll(@PathVariable String claimId, @PathVariable String claimItemId, @AuthenticationPrincipal Jwt actor) {
		List<BuktiPengeluaranResponse> buktiPengeluaranResponses = buktiPengeluaranService.findAll(claimId, claimItemId, DapurScope.from(actor)).stream()
				.map(BuktiPengeluaran::toResponse)
				.toList();

		BaseResponse<List<BuktiPengeluaranResponse>> response = BaseResponse.<List<BuktiPengeluaranResponse>>builder()
				.status(HttpStatus.OK.value())
				.message("Expense proofs retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(buktiPengeluaranResponses)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<BaseResponse<BuktiPengeluaranResponse>> findById(@PathVariable String claimId, @PathVariable String claimItemId, @PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		BuktiPengeluaran buktiPengeluaran = buktiPengeluaranService.findById(claimId, claimItemId, id, DapurScope.from(actor));

		BaseResponse<BuktiPengeluaranResponse> response = BaseResponse.<BuktiPengeluaranResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Expense proof retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(buktiPengeluaran.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping("/{id}/file")
	public ResponseEntity<byte[]> findFileById(@PathVariable String claimId, @PathVariable String claimItemId, @PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		BuktiPengeluaranIsi buktiPengeluaranIsi = buktiPengeluaranService.findIsiById(claimId, claimItemId, id, DapurScope.from(actor));
		BuktiPengeluaran buktiPengeluaran = buktiPengeluaranIsi.getBuktiPengeluaran();
		ContentDisposition contentDisposition = ContentDisposition.inline()
				.filename(buktiPengeluaran.getNamaFile(), StandardCharsets.UTF_8)
				.build();

		return ResponseEntity.status(HttpStatus.OK)
				.contentType(MediaType.parseMediaType(buktiPengeluaran.getTipeFile()))
				.header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
				.body(buktiPengeluaranIsi.getIsi());
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<BaseResponse<BuktiPengeluaranResponse>> create(@PathVariable String claimId, @PathVariable String claimItemId, @RequestPart(name = "file", required = false) MultipartFile file, @AuthenticationPrincipal Jwt actor) {
		BuktiPengeluaran buktiPengeluaran = buktiPengeluaranService.create(claimId, claimItemId, file, actor.getSubject(), DapurScope.from(actor));

		BaseResponse<BuktiPengeluaranResponse> response = BaseResponse.<BuktiPengeluaranResponse>builder()
				.status(HttpStatus.CREATED.value())
				.message("Expense proof uploaded successfully")
				.timestamp(OffsetDateTime.now())
				.data(buktiPengeluaran.toResponse())
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<BaseResponse<Void>> delete(@PathVariable String claimId, @PathVariable String claimItemId, @PathVariable String id, @AuthenticationPrincipal Jwt actor) {
		buktiPengeluaranService.delete(claimId, claimItemId, id, DapurScope.from(actor));

		BaseResponse<Void> response = BaseResponse.<Void>builder()
				.status(HttpStatus.OK.value())
				.message("Expense proof deleted successfully")
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
