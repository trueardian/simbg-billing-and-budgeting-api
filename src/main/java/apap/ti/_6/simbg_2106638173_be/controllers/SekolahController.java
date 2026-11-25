package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.services.AnggaranService;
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

	private final AnggaranService anggaranService;

	public SekolahController(AnggaranService anggaranService) {
		this.anggaranService = anggaranService;
	}

	// Integrasi SIMBG2: ambil daftar sekolah dari GET /api/internal/sekolah, bukan dari sekolahId yang dipakai Anggaran.
	// Tambahkan nama sekolah, jenjang, dan alamat ke SekolahResponse, tambahkan detail sekolah lewat
	// GET /api/internal/sekolah/{sekolahId} (404 jika tidak ditemukan), dan kembalikan 503 jika SIMBG2 tidak tersedia.
	@GetMapping
	public ResponseEntity<BaseResponse<List<SekolahResponse>>> findAll() {
		List<SekolahResponse> sekolahResponses = anggaranService.findAllSekolahIds().stream()
				.map(sekolahId -> SekolahResponse.builder().id(sekolahId).build())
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
