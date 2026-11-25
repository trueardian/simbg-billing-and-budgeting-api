package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.home.HomeResponse;

public interface HomeService {

	HomeResponse getSummary(String role, String actorId);

}
