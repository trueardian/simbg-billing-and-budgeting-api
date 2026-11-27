package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.UpdateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.pesanan.PesananResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.AmountExceedsAllocatedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimItemNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.UnitPriceExceedsMaxRateException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.AmountExceedsNilaiDiterimaException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananAlreadyClaimedException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananNotClaimableException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananOutsideClaimDapurException;
import apap.ti._6.simbg_2106638173_be.exceptions.pesanan.PesananServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import java.util.List;

public interface ClaimItemService {

	List<ClaimItem> findAllByClaimId(String claimId, String dapurScope) throws ClaimNotFoundException;

	ClaimItem findById(String claimId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException;

	void addItemsToNewClaim(Claim claim, List<CreateClaimItemRequest> requests) throws BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException, PesananAlreadyClaimedException, PesananNotFoundException, PesananServiceUnavailableException, PesananNotClaimableException, PesananOutsideClaimDapurException, AmountExceedsNilaiDiterimaException;

	ClaimItem create(String claimId, CreateClaimItemRequest request, String dapurScope) throws ClaimNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException, PesananAlreadyClaimedException, PesananNotFoundException, PesananServiceUnavailableException, PesananNotClaimableException, PesananOutsideClaimDapurException, AmountExceedsNilaiDiterimaException;

	ClaimItem update(String claimId, String id, UpdateClaimItemRequest request, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException, PesananAlreadyClaimedException, PesananNotFoundException, PesananServiceUnavailableException, PesananNotClaimableException, PesananOutsideClaimDapurException, AmountExceedsNilaiDiterimaException;

	List<PesananResponse> findAllPesanan(String dapurId, String dapurScope) throws PesananServiceUnavailableException;

	PesananResponse findPesananById(String id, String dapurScope) throws PesananNotFoundException, PesananServiceUnavailableException;

}
