package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.UpdateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationBelowUsedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationExceedsTotalAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.repositories.BudgetComponentRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BudgetComponentServiceImpl implements BudgetComponentService {

	private final BudgetComponentRepository budgetComponentRepository;

	private final AnggaranService anggaranService;

	public BudgetComponentServiceImpl(BudgetComponentRepository budgetComponentRepository, AnggaranService anggaranService) {
		this.budgetComponentRepository = budgetComponentRepository;
		this.anggaranService = anggaranService;
	}

	@Override
	public List<BudgetComponent> findAllByAnggaranId(String anggaranId) throws AnggaranNotFoundException {
		Anggaran anggaran = anggaranService.findById(anggaranId);

		return budgetComponentRepository.findAllByAnggaranOrderByIdAsc(anggaran);
	}

	@Override
	public BudgetComponent findById(String anggaranId, String id) throws AnggaranNotFoundException, BudgetComponentNotFoundException {
		Anggaran anggaran = anggaranService.findById(anggaranId);

		return budgetComponentRepository.findByIdAndAnggaran(id, anggaran).orElseThrow(() -> new BudgetComponentNotFoundException(id));
	}

	@Override
	public BudgetComponent create(String anggaranId, CreateBudgetComponentRequest request) throws AnggaranNotFoundException, AllocationExceedsTotalAnggaranException {
		Anggaran anggaran = anggaranService.findByIdForUpdate(anggaranId);

		long totalAllocated = anggaran.getBudgetComponents().stream()
				.mapToLong(BudgetComponent::getAllocatedAmount)
				.sum();

		if (request.getAllocatedAmount() > anggaran.getTotalAnggaran() - totalAllocated) {
			throw new AllocationExceedsTotalAnggaranException();
		}

		String id = IdGenerator.nextId("BGC", budgetComponentRepository.findTopByOrderByIdDesc().map(BudgetComponent::getId));

		BudgetComponent budgetComponent = BudgetComponent.builder()
				.id(id)
				.componentName(request.getComponentName())
				.allocatedAmount(request.getAllocatedAmount())
				.maxRate(request.getMaxRate())
				.rateBasis(request.getRateBasis())
				.description(request.getDescription())
				.bahanBakuId(request.getBahanBakuId())
				.anggaran(anggaran)
				.build();

		return budgetComponentRepository.save(budgetComponent);
	}

	@Override
	public BudgetComponent update(String anggaranId, String id, UpdateBudgetComponentRequest request) throws AnggaranNotFoundException, BudgetComponentNotFoundException, AllocationExceedsTotalAnggaranException, AllocationBelowUsedAmountException {
		Anggaran anggaran = anggaranService.findByIdForUpdate(anggaranId);
		BudgetComponent budgetComponent = budgetComponentRepository.findByIdAndAnggaran(id, anggaran).orElseThrow(() -> new BudgetComponentNotFoundException(id));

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

		budgetComponent.setComponentName(request.getComponentName());
		budgetComponent.setAllocatedAmount(request.getAllocatedAmount());
		budgetComponent.setMaxRate(request.getMaxRate());
		budgetComponent.setRateBasis(request.getRateBasis());
		budgetComponent.setDescription(request.getDescription());
		budgetComponent.setBahanBakuId(request.getBahanBakuId());

		return budgetComponentRepository.save(budgetComponent);
	}

}
