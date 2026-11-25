package apap.ti._6.simbg_2106638173_be.controllers;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.home.HomeResponse;
import apap.ti._6.simbg_2106638173_be.services.HomeService;
import java.time.OffsetDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/home")
public class HomeController {

	private final HomeService homeService;

	public HomeController(HomeService homeService) {
		this.homeService = homeService;
	}

	@GetMapping
	public ResponseEntity<BaseResponse<HomeResponse>> getSummary(@AuthenticationPrincipal Jwt actor) {
		BaseResponse<HomeResponse> response = BaseResponse.<HomeResponse>builder()
				.status(HttpStatus.OK.value())
				.message("Dashboard retrieved successfully")
				.timestamp(OffsetDateTime.now())
				.data(homeService.getSummary(actor.getClaimAsString("role"), actor.getSubject()))
				.build();

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

}
