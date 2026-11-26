package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuResponse;

public interface BahanBakuApiService {

	BahanBakuResponse findById(String id, String token);

}
