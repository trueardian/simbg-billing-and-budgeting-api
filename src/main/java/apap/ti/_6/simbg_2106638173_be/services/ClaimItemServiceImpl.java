package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.UpdateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.AmountExceedsAllocatedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimItemNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ComponentOutsideClaimBudgetException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.UnitPriceExceedsMaxRateException;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimItemServiceImpl implements ClaimItemService {

	private final ClaimItemRepository claimItemRepository;

	private final ClaimRepository claimRepository;

	private final BudgetComponentService budgetComponentService;

	private final AnggaranService anggaranService;

	private final EntityManager entityManager;

	public ClaimItemServiceImpl(ClaimItemRepository claimItemRepository, ClaimRepository claimRepository, BudgetComponentService budgetComponentService, AnggaranService anggaranService, EntityManager entityManager) {
		this.claimItemRepository = claimItemRepository;
		this.claimRepository = claimRepository;
		this.budgetComponentService = budgetComponentService;
		this.anggaranService = anggaranService;
		this.entityManager = entityManager;
	}

	@Override
	public List<ClaimItem> findAllByClaimId(String claimId, String dapurScope) throws ClaimNotFoundException {
		Claim claim = claimRepository.findVisibleById(claimId, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(claimId));

		return claimItemRepository.findAllByClaimOrderByIdAsc(claim);
	}

	@Override
	public ClaimItem findById(String claimId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException {
		Claim claim = claimRepository.findVisibleById(claimId, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(claimId));

		return claimItemRepository.findByIdAndClaim(id, claim).orElseThrow(() -> new ClaimItemNotFoundException(id));
	}

	@Override
	public void addItemsToNewClaim(Claim claim, List<CreateClaimItemRequest> requests) {
		for (CreateClaimItemRequest request : requests) {
			addItem(claim, request);
		}
	}

	@Override
	public ClaimItem create(String claimId, CreateClaimItemRequest request, String dapurScope) throws ClaimNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException {
		Claim claim = findEditableClaimForUpdate(claimId, dapurScope);
		anggaranService.findByIdForUpdate(claim.getAnggaran().getId());

		return addItem(claim, request);
	}

	private ClaimItem addItem(Claim claim, CreateClaimItemRequest request) {
		BudgetComponent budgetComponent = findComponentForClaim(claim, request.getBudgetComponentId());
		long amount = calculateAmount(budgetComponent, request.getQuantity(), request.getUnitPrice());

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

		claim.getClaimItems().add(claimItem);
		budgetComponent.getClaimItems().add(claimItem);
		entityManager.persist(claimItem);
		claim.setTotalClaim(claim.getTotalClaim() + amount);

		return claimItem;
	}

	@Override
	public ClaimItem update(String claimId, String id, UpdateClaimItemRequest request, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, ClaimNotEditableException, AnggaranNotFoundException, BudgetComponentNotFoundException, UnitPriceExceedsMaxRateException, AmountExceedsAllocatedAmountException {
		Claim claim = findEditableClaimForUpdate(claimId, dapurScope);
		anggaranService.findByIdForUpdate(claim.getAnggaran().getId());
		ClaimItem claimItem = claimItemRepository.findByIdAndClaim(id, claim).orElseThrow(() -> new ClaimItemNotFoundException(id));

		BudgetComponent budgetComponent = findComponentForClaim(claim, request.getBudgetComponentId());
		long amount = calculateAmount(budgetComponent, request.getQuantity(), request.getUnitPrice());
		long oldAmount = claimItem.getAmount();
		BudgetComponent oldComponent = claimItem.getBudgetComponent();
		boolean staysOnSameComponent = budgetComponent.getId().equals(oldComponent.getId());
		long usedAmountByOtherClaimItems = budgetComponent.calculateUsedAmount();

		if (staysOnSameComponent) {
			usedAmountByOtherClaimItems -= oldAmount;
		}

		if (amount > budgetComponent.getAllocatedAmount() - usedAmountByOtherClaimItems) {
			throw new AmountExceedsAllocatedAmountException();
		}

		claimItem.setDescription(request.getDescription());
		claimItem.setQuantity(request.getQuantity());
		claimItem.setUnitPrice(request.getUnitPrice());
		claimItem.setAmount(amount);
		claimItem.setPesananId(request.getPesananId());
		if (!staysOnSameComponent) {
			oldComponent.getClaimItems().remove(claimItem);
			budgetComponent.getClaimItems().add(claimItem);
			claimItem.setBudgetComponent(budgetComponent);
		}
		claim.setTotalClaim(claim.getTotalClaim() - oldAmount + amount);

		return claimItem;
	}

	private Claim findEditableClaimForUpdate(String claimId, String dapurScope) {
		Claim claim = claimRepository.findVisibleByIdForUpdate(claimId, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(claimId));

		if (!claim.getStatus().equals("DIAJUKAN")) {
			throw new ClaimNotEditableException(claim.getStatus());
		}

		return claim;
	}

	private BudgetComponent findComponentForClaim(Claim claim, String componentId) {
		BudgetComponent component = budgetComponentService.findById(componentId);
		String anggaranId = claim.getAnggaran().getId();

		if (!component.getAnggaran().getId().equals(anggaranId)) {
			throw new ComponentOutsideClaimBudgetException(componentId, anggaranId);
		}

		return component;
	}

	private long calculateAmount(BudgetComponent component, int quantity, long unitPrice) {
		if (unitPrice > component.getMaxRate()) {
			throw new UnitPriceExceedsMaxRateException();
		}

		try {
			return Math.multiplyExact(quantity, unitPrice);
		} catch (ArithmeticException exception) {
			throw new AmountExceedsAllocatedAmountException();
		}
	}

}
