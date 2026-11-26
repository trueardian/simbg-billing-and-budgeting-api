package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenServiceUnavailableException;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class LaporanInsidenApiServiceImpl implements LaporanInsidenApiService {

	private static final Logger log = LoggerFactory.getLogger(LaporanInsidenApiServiceImpl.class);

	private final RestClient restClient;

	public LaporanInsidenApiServiceImpl(@Value("${app.simbg2-service.base-url}") String baseUrl,
			@Value("${app.api-key}") String apiKey) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(2));
		requestFactory.setReadTimeout(Duration.ofSeconds(3));

		this.restClient = RestClient.builder()
				.requestFactory(requestFactory)
				.baseUrl(baseUrl)
				.defaultHeader("X-API-KEY", apiKey)
				.build();
	}

	@Override
	public List<LaporanInsidenResponse> findAll() {
		try {
			BaseResponse<List<LaporanInsidenResponse>> response = restClient.get()
					.uri("/api/internal/insiden")
					.retrieve()
					.body(new ParameterizedTypeReference<BaseResponse<List<LaporanInsidenResponse>>>() {});

			return requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG2 request failed", exception);
			throw new LaporanInsidenServiceUnavailableException();
		}
	}

	@Override
	public LaporanInsidenResponse findById(String id) {
		try {
			BaseResponse<LaporanInsidenResponse> response = restClient.get()
					.uri("/api/internal/insiden/{id}", id)
					.retrieve()
					.onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, httpResponse) -> {
						throw new LaporanInsidenNotFoundException(id);
					})
					.body(new ParameterizedTypeReference<BaseResponse<LaporanInsidenResponse>>() {});

			return requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG2 request failed", exception);
			throw new LaporanInsidenServiceUnavailableException();
		}
	}

	private <T> T requireData(BaseResponse<T> response) {
		if (response == null || response.getData() == null) {
			log.error("SIMBG2 returned an empty response");
			throw new LaporanInsidenServiceUnavailableException();
		}
		return response.getData();
	}

}
