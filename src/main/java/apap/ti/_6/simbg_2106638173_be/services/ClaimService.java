package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claim.CreateClaimRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InactiveAnggaranException;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import java.util.List;

public interface ClaimService {

	List<Claim> findAll();

	Claim findById(String id) throws ClaimNotFoundException;

	Claim create(CreateClaimRequest request) throws AnggaranNotFoundException, InactiveAnggaranException;

}
