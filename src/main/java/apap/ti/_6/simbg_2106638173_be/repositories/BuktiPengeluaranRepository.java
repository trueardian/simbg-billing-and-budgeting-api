package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BuktiPengeluaranRepository extends JpaRepository<BuktiPengeluaran, String> {

	Optional<BuktiPengeluaran> findByIdAndClaimItem(String id, ClaimItem claimItem);

	@Query("SELECT buktiPengeluaran.id FROM BuktiPengeluaran buktiPengeluaran ORDER BY LENGTH(buktiPengeluaran.id) DESC, buktiPengeluaran.id DESC LIMIT 1")
	Optional<String> findLastId();

}
