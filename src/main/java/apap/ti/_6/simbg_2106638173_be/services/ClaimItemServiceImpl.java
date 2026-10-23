package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.UpdateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.AmountExceedsAllocatedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimItemNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.UnitPriceExceedsMaxRateException;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimItemServiceImpl implements ClaimItemService {

	private final ClaimItemRepository claimItemRepository;

	private final ClaimService claimService;

	private final BudgetComponentService budgetComponentService;

	public ClaimItemServiceImpl(ClaimItemRepository claimItemRepository, ClaimService claimService, BudgetComponentService budgetComponentService) {
		this.claimItemRepository = claimItemRepository;
		this.claimService = claimService;
		this.budgetComponentService = budgetComponentService;
	}

	@Override
	public List<ClaimItem> findAllByClaimId(String claimId) throws ClaimNotFoundException {
		Claim claim = claimService.findById(claimId);

		return claimItemRepository.findAllByClaimOrderByIdAsc(claim);
	}

	@Override
	public ClaimItem findById(String claimId, String id) throws ClaimNotFoundException, ClaimItemNotFoundException {
		Claim claim = claimService.findById(claimId);

		return claimItemRepository.findByIdAndClaim(id, claim).orElseThrow(() -> new ClaimItemNotFoundException(id));
	}

	@Override
	public ClaimItem create(String claimId, CreateClaimItemRequest request) throws ClaimNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException {
		Claim claim = claimService.findById(claimId);

		if ((!claim.getStatus().equals("DRAFT") && !claim.getStatus().equals("DITOLAK")) || claim.isFinallyRejected()) {
			throw new ClaimNotEditableException();
		}

		BudgetComponent budgetComponent = budgetComponentService.findById(claim.getAnggaran().getId(), request.getBudgetComponentId());

		if (request.getUnitPrice() > budgetComponent.getMaxRate()) {
			throw new UnitPriceExceedsMaxRateException();
		}

		long amount = (long) request.getQuantity() * request.getUnitPrice();

		if (amount > budgetComponent.getAllocatedAmount() - budgetComponent.calculateUsedAmount()) {
			throw new AmountExceedsAllocatedAmountException();
		}

		String id = IdGenerator.nextId("CLI", claimItemRepository.findTopByOrderByIdDesc().map(ClaimItem::getId));

		ClaimItem claimItem = ClaimItem.builder()
				.id(id)
				.description(request.getDescription())
				.quantity(request.getQuantity())
				.unitPrice(request.getUnitPrice())
				.amount((int) amount)
				.claim(claim)
				.budgetComponent(budgetComponent)
				.build();

		ClaimItem savedClaimItem = claimItemRepository.save(claimItem);

		claim.getClaimItems().add(savedClaimItem);
		claim.setTotalClaim(claim.getClaimItems().stream()
				.mapToInt(ClaimItem::getAmount)
				.sum());

		return savedClaimItem;
	}

	@Override
	public ClaimItem update(String claimId, String id, UpdateClaimItemRequest request) throws ClaimNotFoundException, ClaimItemNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException {
		ClaimItem claimItem = findById(claimId, id);
		Claim claim = claimItem.getClaim();

		if ((!claim.getStatus().equals("DRAFT") && !claim.getStatus().equals("DITOLAK")) || claim.isFinallyRejected()) {
			throw new ClaimNotEditableException();
		}

		BudgetComponent budgetComponent = budgetComponentService.findById(claim.getAnggaran().getId(), request.getBudgetComponentId());

		if (request.getUnitPrice() > budgetComponent.getMaxRate()) {
			throw new UnitPriceExceedsMaxRateException();
		}

		long amount = (long) request.getQuantity() * request.getUnitPrice();

		int usedAmountByOtherClaimItems = budgetComponent.calculateUsedAmount();

		if (budgetComponent.getId().equals(claimItem.getBudgetComponent().getId())) {
			usedAmountByOtherClaimItems -= claimItem.getAmount();
		}

		if (amount > budgetComponent.getAllocatedAmount() - usedAmountByOtherClaimItems) {
			throw new AmountExceedsAllocatedAmountException();
		}

		claimItem.setDescription(request.getDescription());
		claimItem.setQuantity(request.getQuantity());
		claimItem.setUnitPrice(request.getUnitPrice());
		claimItem.setAmount((int) amount);
		claimItem.setBudgetComponent(budgetComponent);

		ClaimItem savedClaimItem = claimItemRepository.save(claimItem);

		claim.setTotalClaim(claim.getClaimItems().stream()
				.mapToInt(ClaimItem::getAmount)
				.sum());

		return savedClaimItem;
	}

}
