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
import apap.ti._6.simbg_2106638173_be.models.Claim;
import java.util.List;

public interface ClaimService {

	List<Claim> findAll(String dapurScope);

	Claim findById(String id, String dapurScope) throws ClaimNotFoundException;

	Claim findByIdForUpdate(String id, String dapurScope) throws ClaimNotFoundException;

	Claim create(CreateClaimRequest request, String actorId, String dapurId) throws AnggaranNotFoundException, InactiveAnggaranException, EmptyClaimSubmissionException;

	Claim update(String id, UpdateClaimRequest request, String dapurScope) throws ClaimNotFoundException, ClaimNotEditableException;

	Claim updateStatus(String id, UpdateClaimStatusRequest request, String actorId, String dapurScope) throws ClaimNotFoundException, InvalidClaimStatusTransitionException, ResubmissionLimitReachedException, EmptyClaimSubmissionException, RejectedReasonRequiredException;

}
