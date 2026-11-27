package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claim.CreateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimStatusRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.EmptyClaimSubmissionException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InactiveAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InvalidClaimStatusTransitionException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.RejectedReasonRequiredException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ResubmissionLimitReachedException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimServiceImpl implements ClaimService {

	private final ClaimRepository claimRepository;

	private final AnggaranService anggaranService;

	private final ClaimItemService claimItemService;

	private final EntityManager entityManager;

	public ClaimServiceImpl(ClaimRepository claimRepository, AnggaranService anggaranService, ClaimItemService claimItemService, EntityManager entityManager) {
		this.claimRepository = claimRepository;
		this.anggaranService = anggaranService;
		this.claimItemService = claimItemService;
		this.entityManager = entityManager;
	}

	@Override
	public List<Claim> findAll(String dapurScope) {
		if (dapurScope == null) {
			return claimRepository.findAllByOrderByIdAsc();
		}

		return claimRepository.findAllByDapurIdOrderByIdAsc(dapurScope);
	}

	@Override
	public Claim findById(String id, String dapurScope) throws ClaimNotFoundException {
		return claimRepository.findVisibleById(id, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(id));
	}

	@Override
	public Claim findByIdForUpdate(String id, String dapurScope) throws ClaimNotFoundException {
		return claimRepository.findVisibleByIdForUpdate(id, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(id));
	}

	@Override
	public Claim create(CreateClaimRequest request, String actorId, String dapurId) throws AnggaranNotFoundException, InactiveAnggaranException, EmptyClaimSubmissionException {
		if (request.getClaimItems() == null || request.getClaimItems().isEmpty()) {
			throw new EmptyClaimSubmissionException();
		}

		Anggaran anggaran = anggaranService.findByIdForUpdate(request.getAnggaranId());

		if (!anggaran.getStatus().equals("AKTIF")) {
			throw new InactiveAnggaranException(anggaran.getId());
		}

		String id = IdGenerator.nextId("CLM", claimRepository.findLastId());

		Claim claim = Claim.builder()
				.id(id)
				.claimDate(request.getClaimDate())
				.totalClaim(0L)
				.status("DIAJUKAN")
				.submittedAt(LocalDateTime.now())
				.submittedBy(actorId)
				.description(request.getDescription())
				.rejectionCount(0)
				.dapurId(dapurId)
				.anggaran(anggaran)
				.build();

		entityManager.persist(claim);
		claimItemService.addItemsToNewClaim(claim, request.getClaimItems());

		return claim;
	}

	@Override
	public Claim update(String id, UpdateClaimRequest request, String dapurScope) throws ClaimNotFoundException, ClaimNotEditableException {
		Claim claim = findByIdForUpdate(id, dapurScope);

		if (!claim.getStatus().equals("DIAJUKAN")) {
			throw new ClaimNotEditableException(claim.getStatus());
		}

		claim.setClaimDate(request.getClaimDate());
		claim.setDescription(request.getDescription());

		return claimRepository.save(claim);
	}

	@Override
	public Claim updateStatus(String id, UpdateClaimStatusRequest request, String actorId, String dapurScope) throws ClaimNotFoundException, InvalidClaimStatusTransitionException, ResubmissionLimitReachedException, EmptyClaimSubmissionException, RejectedReasonRequiredException {
		Claim claim = findByIdForUpdate(id, dapurScope);
		String currentStatus = claim.getStatus();
		String newStatus = request.getStatus();

		boolean isAllowedTransition = switch (newStatus) {
			case "DIAJUKAN" -> currentStatus.equals("DITOLAK");
			case "DISETUJUI", "DITOLAK", "DIBATALKAN" -> currentStatus.equals("DIAJUKAN");
			default -> false;
		};

		if (!isAllowedTransition) {
			throw new InvalidClaimStatusTransitionException(currentStatus, newStatus);
		}

		if (newStatus.equals("DIAJUKAN")) {
			if (claim.isFinallyRejected()) {
				throw new ResubmissionLimitReachedException();
			}

			if (claim.getClaimItems().isEmpty()) {
				throw new EmptyClaimSubmissionException();
			}

			claim.setSubmittedAt(LocalDateTime.now());
			claim.setSubmittedBy(actorId);
			claim.setRejectedBy(null);
			claim.setRejectedReason(null);
		}

		if (newStatus.equals("DISETUJUI")) {
			claim.setApprovedAt(LocalDateTime.now());
			claim.setApprovedBy(actorId);
		}

		if (newStatus.equals("DITOLAK")) {
			if (request.getRejectedReason() == null || request.getRejectedReason().isBlank()) {
				throw new RejectedReasonRequiredException();
			}

			claim.setRejectedBy(actorId);
			claim.setRejectedReason(request.getRejectedReason());
			claim.setRejectionCount(claim.getRejectionCount() + 1);
		}

		claim.setStatus(newStatus);

		if (!claim.isCounted()) {
			for (ClaimItem claimItem : claim.getClaimItems()) {
				claimItem.setActivePesananId(null);
			}
		}

		return claimRepository.save(claim);
	}

}
