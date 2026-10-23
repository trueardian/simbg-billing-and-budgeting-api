package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnggaranRepository extends JpaRepository<Anggaran, String> {

	List<Anggaran> findAllByOrderByIdAsc();

}
