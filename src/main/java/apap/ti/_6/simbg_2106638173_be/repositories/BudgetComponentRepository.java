package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.BudgetComponent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetComponentRepository extends JpaRepository<BudgetComponent, String> {

	List<BudgetComponent> findAllByAnggaranOrderByIdAsc(Anggaran anggaran);

	Optional<BudgetComponent> findByIdAndAnggaran(String id, Anggaran anggaran);

	Optional<BudgetComponent> findTopByOrderByIdDesc();

}
