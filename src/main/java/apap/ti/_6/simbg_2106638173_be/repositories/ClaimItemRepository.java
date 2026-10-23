package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimItemRepository extends JpaRepository<ClaimItem, String> {

	List<ClaimItem> findAllByClaimOrderByIdAsc(Claim claim);

	Optional<ClaimItem> findByIdAndClaim(String id, Claim claim);

	Optional<ClaimItem> findTopByOrderByIdDesc();

}
