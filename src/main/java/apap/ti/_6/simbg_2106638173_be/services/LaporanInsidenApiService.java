package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import java.util.List;

public interface LaporanInsidenApiService {

	List<LaporanInsidenResponse> findAll();

	LaporanInsidenResponse findById(String id);

}
