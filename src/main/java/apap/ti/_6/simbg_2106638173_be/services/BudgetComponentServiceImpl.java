package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationExceedsTotalAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import apap.ti._6.simbg_2106638173_be.repositories.BudgetComponentRepository;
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
		Anggaran anggaran = anggaranService.findById(anggaranId);

		int totalAllocated = anggaran.getBudgetComponents().stream()
				.mapToInt(BudgetComponent::getAllocatedAmount)
				.sum();

		if (request.getAllocatedAmount() > anggaran.getTotalAnggaran() - totalAllocated) {
			throw new AllocationExceedsTotalAnggaranException();
		}

		int nextNumber = budgetComponentRepository.findTopByOrderByIdDesc()
				.map(lastBudgetComponent -> Integer.parseInt(lastBudgetComponent.getId().substring(3)) + 1)
				.orElse(1);

		BudgetComponent budgetComponent = BudgetComponent.builder()
				.id(String.format("BGC%04d", nextNumber))
				.componentName(request.getComponentName())
				.allocatedAmount(request.getAllocatedAmount())
				.maxRate(request.getMaxRate())
				.rateBasis(request.getRateBasis())
				.description(request.getDescription())
				.anggaran(anggaran)
				.build();

		return budgetComponentRepository.save(budgetComponent);
	}

}
