package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.Claim;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ClaimRepository extends JpaRepository<Claim, String> {

	List<Claim> findAllByOrderByIdAsc();

	List<Claim> findAllByDapurIdOrderByIdAsc(String dapurId);

	default Optional<Claim> findVisibleById(String id, String dapurScope) {
		return findById(id).filter(claim -> claim.isVisibleTo(dapurScope));
	}

	default Optional<Claim> findVisibleByIdForUpdate(String id, String dapurScope) {
		return findByIdForUpdate(id).filter(claim -> claim.isVisibleTo(dapurScope));
	}

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT claim FROM Claim claim WHERE claim.id = :id")
	Optional<Claim> findByIdForUpdate(String id);

	@Query("SELECT claim.id FROM Claim claim ORDER BY LENGTH(claim.id) DESC, claim.id DESC LIMIT 1")
	Optional<String> findLastId();

}
