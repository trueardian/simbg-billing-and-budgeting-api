package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import java.util.List;

public interface SekolahApiService {

	List<SekolahResponse> findAll();

	List<SekolahResponse> findAllByOperator(String operatorSekolahId);

	SekolahResponse findById(String id);

}
