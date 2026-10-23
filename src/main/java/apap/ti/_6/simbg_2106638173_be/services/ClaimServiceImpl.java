package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claim.CreateClaimRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InactiveAnggaranException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimServiceImpl implements ClaimService {

	private final ClaimRepository claimRepository;

	private final AnggaranService anggaranService;

	public ClaimServiceImpl(ClaimRepository claimRepository, AnggaranService anggaranService) {
		this.claimRepository = claimRepository;
		this.anggaranService = anggaranService;
	}

	@Override
	public List<Claim> findAll() {
		return claimRepository.findAllByOrderByIdAsc();
	}

	@Override
	public Claim findById(String id) throws ClaimNotFoundException {
		return claimRepository.findById(id).orElseThrow(() -> new ClaimNotFoundException(id));
	}

	@Override
	public Claim create(CreateClaimRequest request) throws AnggaranNotFoundException, InactiveAnggaranException {
		Anggaran anggaran = anggaranService.findById(request.getAnggaranId());

		if (!anggaran.getStatus().equals("AKTIF")) {
			throw new InactiveAnggaranException(anggaran.getId());
		}

		String id = IdGenerator.nextId("CLM", claimRepository.findTopByOrderByIdDesc().map(Claim::getId));

		Claim claim = Claim.builder()
				.id(id)
				.claimDate(request.getClaimDate())
				.totalClaim(0)
				.status("DRAFT")
				.description(request.getDescription())
				.rejectionCount(0)
				.anggaran(anggaran)
				.build();

		return claimRepository.save(claim);
	}

}
