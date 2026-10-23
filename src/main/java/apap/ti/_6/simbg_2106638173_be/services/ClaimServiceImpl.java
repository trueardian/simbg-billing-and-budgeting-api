package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimServiceImpl implements ClaimService {

	private final ClaimRepository claimRepository;

	public ClaimServiceImpl(ClaimRepository claimRepository) {
		this.claimRepository = claimRepository;
	}

	@Override
	public List<Claim> findAll() {
		return claimRepository.findAllByOrderByIdAsc();
	}

}
