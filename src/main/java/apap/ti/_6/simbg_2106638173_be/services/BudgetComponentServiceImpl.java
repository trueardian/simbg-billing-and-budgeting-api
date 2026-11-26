package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.UpdateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuNonaktifException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationBelowUsedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationExceedsTotalAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.MaxRateBelowUsedUnitPriceException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.repositories.BudgetComponentRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BudgetComponentServiceImpl implements BudgetComponentService {

	private final BudgetComponentRepository budgetComponentRepository;

	private final AnggaranService anggaranService;

	private final BahanBakuApiService bahanBakuApiService;

	private final EntityManager entityManager;

	public BudgetComponentServiceImpl(BudgetComponentRepository budgetComponentRepository, AnggaranService anggaranService, BahanBakuApiService bahanBakuApiService, EntityManager entityManager) {
		this.budgetComponentRepository = budgetComponentRepository;
		this.anggaranService = anggaranService;
		this.bahanBakuApiService = bahanBakuApiService;
		this.entityManager = entityManager;
	}

	@Override
	public List<BudgetComponent> findAllByAnggaranId(String anggaranId) throws AnggaranNotFoundException {
		Anggaran anggaran = anggaranService.findById(anggaranId);

		return budgetComponentRepository.findAllByAnggaranOrderByIdAsc(anggaran);
	}

	@Override
	public BudgetComponent findById(String id) throws BudgetComponentNotFoundException {
		return budgetComponentRepository.findById(id).orElseThrow(() -> new BudgetComponentNotFoundException(id));
	}

	@Override
	public BudgetComponent findById(String anggaranId, String id) throws AnggaranNotFoundException, BudgetComponentNotFoundException {
		Anggaran anggaran = anggaranService.findById(anggaranId);

		return budgetComponentRepository.findByIdAndAnggaran(id, anggaran).orElseThrow(() -> new BudgetComponentNotFoundException(id));
	}

	@Override
	public BudgetComponent create(String anggaranId, CreateBudgetComponentRequest request, String token) throws AnggaranNotFoundException, BahanBakuNotFoundException, BahanBakuNonaktifException, BahanBakuServiceUnavailableException, AllocationExceedsTotalAnggaranException {
		anggaranService.findById(anggaranId);

		BahanBakuResponse bahanBaku = bahanBakuApiService.findById(request.getBahanBakuId(), token);
		if (!bahanBaku.getStatus().equals("AKTIF")) {
			throw new BahanBakuNonaktifException(request.getBahanBakuId());
		}

		Anggaran anggaran = anggaranService.findByIdForUpdate(anggaranId);

		long totalAllocated = anggaran.getBudgetComponents().stream()
				.mapToLong(BudgetComponent::getAllocatedAmount)
				.sum();

		if (request.getAllocatedAmount() > anggaran.getTotalAnggaran() - totalAllocated) {
			throw new AllocationExceedsTotalAnggaranException();
		}

		String id = IdGenerator.nextId("BGC", budgetComponentRepository.findLastId());

		BudgetComponent budgetComponent = BudgetComponent.builder()
				.id(id)
				.componentName(bahanBaku.getNama())
				.allocatedAmount(request.getAllocatedAmount())
				.maxRate(request.getMaxRate())
				.rateBasis(request.getRateBasis())
				.description(request.getDescription())
				.bahanBakuId(request.getBahanBakuId())
				.anggaran(anggaran)
				.build();

		entityManager.persist(budgetComponent);

		return budgetComponent;
	}

	@Override
	public BudgetComponent update(String anggaranId, String id, UpdateBudgetComponentRequest request, String token) throws AnggaranNotFoundException, BudgetComponentNotFoundException, BahanBakuNotFoundException, BahanBakuNonaktifException, BahanBakuServiceUnavailableException, AllocationExceedsTotalAnggaranException, AllocationBelowUsedAmountException, MaxRateBelowUsedUnitPriceException {
		BudgetComponent budgetComponent = findById(anggaranId, id);

		BahanBakuResponse bahanBaku = bahanBakuApiService.findById(request.getBahanBakuId(), token);
		boolean bahanBakuChanged = !request.getBahanBakuId().equals(budgetComponent.getBahanBakuId());
		if (bahanBakuChanged && !bahanBaku.getStatus().equals("AKTIF")) {
			throw new BahanBakuNonaktifException(request.getBahanBakuId());
		}

		Anggaran anggaran = anggaranService.findByIdForUpdate(anggaranId);

		long totalAllocatedByOtherComponents = anggaran.getBudgetComponents().stream()
				.filter(otherBudgetComponent -> !otherBudgetComponent.getId().equals(id))
				.mapToLong(BudgetComponent::getAllocatedAmount)
				.sum();

		if (request.getAllocatedAmount() > anggaran.getTotalAnggaran() - totalAllocatedByOtherComponents) {
			throw new AllocationExceedsTotalAnggaranException();
		}

		if (request.getAllocatedAmount() < budgetComponent.calculateUsedAmount()) {
			throw new AllocationBelowUsedAmountException();
		}

		long highestUsedUnitPrice = budgetComponent.calculateHighestUsedUnitPrice();
		if (request.getMaxRate() < highestUsedUnitPrice) {
			throw new MaxRateBelowUsedUnitPriceException(highestUsedUnitPrice);
		}

		budgetComponent.setComponentName(bahanBaku.getNama());
		budgetComponent.setAllocatedAmount(request.getAllocatedAmount());
		budgetComponent.setMaxRate(request.getMaxRate());
		budgetComponent.setRateBasis(request.getRateBasis());
		budgetComponent.setDescription(request.getDescription());
		budgetComponent.setBahanBakuId(request.getBahanBakuId());

		return budgetComponentRepository.save(budgetComponent);
	}

}
