package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AnggaranRepository extends JpaRepository<Anggaran, String> {

	List<Anggaran> findAllByOrderByIdAsc();

	@Query("SELECT anggaran.id FROM Anggaran anggaran ORDER BY LENGTH(anggaran.id) DESC, anggaran.id DESC LIMIT 1")
	Optional<String> findLastId();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT anggaran FROM Anggaran anggaran WHERE anggaran.id = :id")
	Optional<Anggaran> findByIdForUpdate(String id);

	@Query("SELECT DISTINCT anggaran.sekolahId FROM Anggaran anggaran ORDER BY anggaran.sekolahId ASC")
	List<String> findDistinctSekolahIds();

}
