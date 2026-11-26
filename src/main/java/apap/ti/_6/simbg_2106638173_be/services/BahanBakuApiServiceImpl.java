package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuListResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuServiceUnavailableException;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class BahanBakuApiServiceImpl implements BahanBakuApiService {

	private static final Logger log = LoggerFactory.getLogger(BahanBakuApiServiceImpl.class);

	private final RestClient restClient;

	public BahanBakuApiServiceImpl(@Value("${app.simbg4-service.base-url}") String baseUrl) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(2));
		requestFactory.setReadTimeout(Duration.ofSeconds(3));

		this.restClient = RestClient.builder()
				.requestFactory(requestFactory)
				.baseUrl(baseUrl)
				.build();
	}

	@Override
	public BahanBakuResponse findById(String id, String token) {
		List<BahanBakuResponse> bahanBakuList;
		try {
			BahanBakuListResponse response = restClient.get()
					.uri("/api/bahan")
					.headers(headers -> headers.setBearerAuth(token))
					.retrieve()
					.body(BahanBakuListResponse.class);

			if (response == null || response.getData() == null) {
				log.error("SIMBG4 returned an empty response");
				throw new BahanBakuServiceUnavailableException();
			}
			bahanBakuList = response.getData();
		} catch (RestClientException exception) {
			log.error("SIMBG4 request failed", exception);
			throw new BahanBakuServiceUnavailableException();
		}

		return bahanBakuList.stream()
				.filter(bahanBaku -> bahanBaku.getId().equals(id))
				.findFirst()
				.orElseThrow(() -> new BahanBakuNotFoundException(id));
	}

}
