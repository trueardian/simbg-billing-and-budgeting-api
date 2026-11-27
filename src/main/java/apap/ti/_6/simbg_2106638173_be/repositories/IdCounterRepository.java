package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.IdCounter;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface IdCounterRepository extends JpaRepository<IdCounter, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT idCounter FROM IdCounter idCounter WHERE idCounter.prefix = :prefix")
	Optional<IdCounter> findByPrefixForUpdate(String prefix);

}
