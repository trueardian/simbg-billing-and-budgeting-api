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
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimItemServiceImpl implements ClaimItemService {

	private final ClaimItemRepository claimItemRepository;

	private final ClaimService claimService;

	private final BudgetComponentService budgetComponentService;

	private final AnggaranService anggaranService;

	private final EntityManager entityManager;

	public ClaimItemServiceImpl(ClaimItemRepository claimItemRepository, ClaimService claimService, BudgetComponentService budgetComponentService, AnggaranService anggaranService, EntityManager entityManager) {
		this.claimItemRepository = claimItemRepository;
		this.claimService = claimService;
		this.budgetComponentService = budgetComponentService;
		this.anggaranService = anggaranService;
		this.entityManager = entityManager;
	}

	@Override
	public List<ClaimItem> findAllByClaimId(String claimId, String dapurScope) throws ClaimNotFoundException {
		Claim claim = claimService.findById(claimId, dapurScope);

		return claimItemRepository.findAllByClaimOrderByIdAsc(claim);
	}

	@Override
	public ClaimItem findById(String claimId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException {
		Claim claim = claimService.findById(claimId, dapurScope);

		return claimItemRepository.findByIdAndClaim(id, claim).orElseThrow(() -> new ClaimItemNotFoundException(id));
	}

	@Override
	public ClaimItem create(String claimId, CreateClaimItemRequest request, String dapurScope) throws ClaimNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException {
		Claim claim = claimService.findByIdForUpdate(claimId, dapurScope);

		if ((!claim.getStatus().equals("DRAFT") && !claim.getStatus().equals("DITOLAK")) || claim.isFinallyRejected()) {
			throw new ClaimNotEditableException();
		}

		anggaranService.findByIdForUpdate(claim.getAnggaran().getId());
		BudgetComponent budgetComponent = budgetComponentService.findById(claim.getAnggaran().getId(), request.getBudgetComponentId());

		if (request.getUnitPrice() > budgetComponent.getMaxRate()) {
			throw new UnitPriceExceedsMaxRateException();
		}

		long amount;
		try {
			amount = Math.multiplyExact(request.getQuantity(), request.getUnitPrice());
		} catch (ArithmeticException exception) {
			throw new AmountExceedsAllocatedAmountException();
		}

		if (amount > budgetComponent.getAllocatedAmount() - budgetComponent.calculateUsedAmount()) {
			throw new AmountExceedsAllocatedAmountException();
		}

		String id = IdGenerator.nextId("CLI", claimItemRepository.findLastId());

		ClaimItem claimItem = ClaimItem.builder()
				.id(id)
				.description(request.getDescription())
				.quantity(request.getQuantity())
				.unitPrice(request.getUnitPrice())
				.amount(amount)
				.pesananId(request.getPesananId())
				.claim(claim)
				.budgetComponent(budgetComponent)
				.build();

		entityManager.persist(claimItem);

		claim.getClaimItems().add(claimItem);
		claim.setTotalClaim(claim.getClaimItems().stream()
				.mapToLong(ClaimItem::getAmount)
				.sum());

		return claimItem;
	}

	@Override
	public ClaimItem update(String claimId, String id, UpdateClaimItemRequest request, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException {
		Claim claim = claimService.findByIdForUpdate(claimId, dapurScope);
		anggaranService.findByIdForUpdate(claim.getAnggaran().getId());
		ClaimItem claimItem = claimItemRepository.findByIdAndClaim(id, claim).orElseThrow(() -> new ClaimItemNotFoundException(id));

		if ((!claim.getStatus().equals("DRAFT") && !claim.getStatus().equals("DITOLAK")) || claim.isFinallyRejected()) {
			throw new ClaimNotEditableException();
		}

		BudgetComponent budgetComponent = budgetComponentService.findById(claim.getAnggaran().getId(), request.getBudgetComponentId());

		if (request.getUnitPrice() > budgetComponent.getMaxRate()) {
			throw new UnitPriceExceedsMaxRateException();
		}

		long amount;
		try {
			amount = Math.multiplyExact(request.getQuantity(), request.getUnitPrice());
		} catch (ArithmeticException exception) {
			throw new AmountExceedsAllocatedAmountException();
		}

		long usedAmountByOtherClaimItems = budgetComponent.calculateUsedAmount();

		if (budgetComponent.getId().equals(claimItem.getBudgetComponent().getId())) {
			usedAmountByOtherClaimItems -= claimItem.getAmount();
		}

		if (amount > budgetComponent.getAllocatedAmount() - usedAmountByOtherClaimItems) {
			throw new AmountExceedsAllocatedAmountException();
		}

		claimItem.setDescription(request.getDescription());
		claimItem.setQuantity(request.getQuantity());
		claimItem.setUnitPrice(request.getUnitPrice());
		claimItem.setAmount(amount);
		claimItem.setPesananId(request.getPesananId());
		claimItem.setBudgetComponent(budgetComponent);

		ClaimItem savedClaimItem = claimItemRepository.save(claimItem);

		claim.setTotalClaim(claim.getClaimItems().stream()
				.mapToLong(ClaimItem::getAmount)
				.sum());

		return savedClaimItem;
	}

}
