package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claim.CreateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claim.UpdateClaimStatusRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ApprovedByRequiredException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.EmptyClaimSubmissionException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InactiveAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.InvalidClaimStatusTransitionException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.RejectedReasonRequiredException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ResubmissionLimitReachedException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import java.time.LocalDateTime;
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

	@Override
	public Claim update(String id, UpdateClaimRequest request) throws ClaimNotFoundException, ClaimNotEditableException {
		Claim claim = findById(id);

		if ((!claim.getStatus().equals("DRAFT") && !claim.getStatus().equals("DITOLAK")) || claim.isFinallyRejected()) {
			throw new ClaimNotEditableException(claim.getStatus());
		}

		claim.setClaimDate(request.getClaimDate());
		claim.setDescription(request.getDescription());

		return claimRepository.save(claim);
	}

	@Override
	public Claim updateStatus(String id, UpdateClaimStatusRequest request) throws ClaimNotFoundException, InvalidClaimStatusTransitionException, ResubmissionLimitReachedException, EmptyClaimSubmissionException, ApprovedByRequiredException, RejectedReasonRequiredException {
		Claim claim = findById(id);
		String currentStatus = claim.getStatus();
		String newStatus = request.getStatus();

		boolean isAllowedTransition = switch (newStatus) {
			case "DIAJUKAN" -> currentStatus.equals("DRAFT") || currentStatus.equals("DITOLAK");
			case "DIVERIFIKASI" -> currentStatus.equals("DIAJUKAN");
			case "DISETUJUI", "DITOLAK" -> currentStatus.equals("DIVERIFIKASI");
			case "DIBATALKAN" -> currentStatus.equals("DRAFT") || currentStatus.equals("DIAJUKAN");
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
			claim.setRejectedReason(null);
		}

		if (newStatus.equals("DISETUJUI")) {
			if (request.getApprovedBy() == null || request.getApprovedBy().isBlank()) {
				throw new ApprovedByRequiredException();
			}

			claim.setApprovedAt(LocalDateTime.now());
			claim.setApprovedBy(request.getApprovedBy());
		}

		if (newStatus.equals("DITOLAK")) {
			if (request.getRejectedReason() == null || request.getRejectedReason().isBlank()) {
				throw new RejectedReasonRequiredException();
			}

			claim.setRejectedReason(request.getRejectedReason());
			claim.setRejectionCount(claim.getRejectionCount() + 1);
		}

		claim.setStatus(newStatus);

		return claimRepository.save(claim);
	}

}
