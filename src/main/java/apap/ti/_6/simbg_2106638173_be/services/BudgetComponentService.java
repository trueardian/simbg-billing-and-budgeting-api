package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.UpdateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationBelowUsedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationExceedsTotalAnggaranException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.BudgetComponentNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.MaxRateBelowUsedUnitPriceException;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import java.util.List;

public interface BudgetComponentService {

	List<BudgetComponent> findAllByAnggaranId(String anggaranId) throws AnggaranNotFoundException;

	BudgetComponent findById(String anggaranId, String id) throws AnggaranNotFoundException, BudgetComponentNotFoundException;

	BudgetComponent create(String anggaranId, CreateBudgetComponentRequest request) throws AnggaranNotFoundException, AllocationExceedsTotalAnggaranException;

	BudgetComponent update(String anggaranId, String id, UpdateBudgetComponentRequest request) throws AnggaranNotFoundException, BudgetComponentNotFoundException, AllocationExceedsTotalAnggaranException, AllocationBelowUsedAmountException, MaxRateBelowUsedUnitPriceException;

}
