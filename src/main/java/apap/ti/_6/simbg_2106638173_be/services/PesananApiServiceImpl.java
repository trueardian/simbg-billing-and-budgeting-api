package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananListResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananServiceUnavailableException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class PesananApiServiceImpl implements PesananApiService {

	private static final Logger log = LoggerFactory.getLogger(PesananApiServiceImpl.class);

	private final RestClient restClient;

	public PesananApiServiceImpl(@Value("${app.simbg4-service.base-url}") String baseUrl,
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
	public List<PesananResponse> findAll(String dapurId) {
		try {
			PesananListResponse response = restClient.get()
					.uri(uriBuilder -> uriBuilder.path("/api/internal/pesanan")
							.queryParamIfPresent("dapurId", Optional.ofNullable(dapurId))
							.build())
					.retrieve()
					.body(PesananListResponse.class);

			return requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG4 request failed", exception);
			throw new PesananServiceUnavailableException();
		}
	}

	@Override
	public PesananResponse findById(String id) {
		List<PesananResponse> pesananList;
		try {
			PesananListResponse response = restClient.get()
					.uri("/api/internal/pesanan/{id}", id)
					.retrieve()
					.onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, httpResponse) -> {
						throw new PesananNotFoundException(id);
					})
					.body(PesananListResponse.class);

			pesananList = requireData(response);
		} catch (RestClientException exception) {
			log.error("SIMBG4 request failed", exception);
			throw new PesananServiceUnavailableException();
		}

		if (pesananList.isEmpty()) {
			log.error("SIMBG4 returned an empty pesanan detail");
			throw new PesananServiceUnavailableException();
		}
		return pesananList.getFirst();
	}

	private List<PesananResponse> requireData(PesananListResponse response) {
		if (response == null || response.getData() == null) {
			log.error("SIMBG4 returned an empty response");
			throw new PesananServiceUnavailableException();
		}
		return response.getData();
	}

}
