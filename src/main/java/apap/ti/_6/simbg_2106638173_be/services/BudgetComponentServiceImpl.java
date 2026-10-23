package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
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

}
