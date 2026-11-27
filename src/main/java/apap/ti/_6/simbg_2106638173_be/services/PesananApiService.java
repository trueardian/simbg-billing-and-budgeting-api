package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananResponse;
import java.util.List;

public interface PesananApiService {

	List<PesananResponse> findAll(String dapurId);

	PesananResponse findById(String id);

}
