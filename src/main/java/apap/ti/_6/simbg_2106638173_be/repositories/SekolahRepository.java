package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SekolahRepository extends JpaRepository<Sekolah, String> {

	List<Sekolah> findAllByOrderByIdAsc();

}
