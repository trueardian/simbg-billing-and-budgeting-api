package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahServiceUnavailableException;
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
public class SekolahApiServiceImpl implements SekolahApiService {

	private static final Logger log = LoggerFactory.getLogger(SekolahApiServiceImpl.class);

	private final RestClient restClient;

	public SekolahApiServiceImpl(@Value("${app.simbg2-service.base-url}") String baseUrl,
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
	public List<SekolahResponse> findAll() {
		try {
			BaseResponse<List<SekolahResponse>> response = restClient.get()
					.uri("/api/internal/sekolah")
					.retrieve()
					.body(new ParameterizedTypeReference<BaseResponse<List<SekolahResponse>>>() {});

			return requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG2 request failed", exception);
			throw new SekolahServiceUnavailableException();
		}
	}

	@Override
	public List<SekolahResponse> findAllByOperator(String operatorSekolahId) {
		try {
			BaseResponse<List<SekolahResponse>> response = restClient.get()
					.uri("/api/internal/sekolah?operatorSekolahId={operatorSekolahId}", operatorSekolahId)
					.retrieve()
					.body(new ParameterizedTypeReference<BaseResponse<List<SekolahResponse>>>() {});

			return requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG2 request failed", exception);
			throw new SekolahServiceUnavailableException();
		}
	}

	@Override
	public SekolahResponse findById(String id) {
		try {
			BaseResponse<SekolahResponse> response = restClient.get()
					.uri("/api/internal/sekolah/{id}", id)
					.retrieve()
					.onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, httpResponse) -> {
						throw new SekolahNotFoundException(id);
					})
					.body(new ParameterizedTypeReference<BaseResponse<SekolahResponse>>() {});

			return requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG2 request failed", exception);
			throw new SekolahServiceUnavailableException();
		}
	}

	private <T> T requireData(BaseResponse<T> response) {
		if (response == null || response.getData() == null) {
			log.error("SIMBG2 returned an empty response");
			throw new SekolahServiceUnavailableException();
		}
		return response.getData();
	}

}
