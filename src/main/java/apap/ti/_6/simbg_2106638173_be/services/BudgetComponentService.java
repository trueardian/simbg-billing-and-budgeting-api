package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.UpdateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuNonaktifException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.bahanbaku.BahanBakuServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationBelowUsedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationExceedsTotalAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.MaxRateBelowUsedUnitPriceException;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import java.util.List;

public interface BudgetComponentService {

	List<BudgetComponent> findAllByAnggaranId(String anggaranId) throws AnggaranNotFoundException;

	BudgetComponent findById(String id) throws BudgetComponentNotFoundException;

	BudgetComponent findById(String anggaranId, String id) throws AnggaranNotFoundException, BudgetComponentNotFoundException;

	BudgetComponent create(String anggaranId, CreateBudgetComponentRequest request, String token) throws AnggaranNotFoundException, BahanBakuNotFoundException, BahanBakuNonaktifException, BahanBakuServiceUnavailableException, AllocationExceedsTotalAnggaranException;

	BudgetComponent update(String anggaranId, String id, UpdateBudgetComponentRequest request, String token) throws AnggaranNotFoundException, BudgetComponentNotFoundException, BahanBakuNotFoundException, BahanBakuNonaktifException, BahanBakuServiceUnavailableException, AllocationExceedsTotalAnggaranException, AllocationBelowUsedAmountException, MaxRateBelowUsedUnitPriceException;

}
