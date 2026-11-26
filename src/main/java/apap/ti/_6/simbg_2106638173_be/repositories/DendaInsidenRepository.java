package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DendaInsidenRepository extends JpaRepository<DendaInsiden, String> {

	List<DendaInsiden> findAllByOrderByIdAsc();

	List<DendaInsiden> findAllBySekolahIdInOrderByIdAsc(Collection<String> sekolahIds);

	Optional<DendaInsiden> findByLaporanInsidenId(String laporanInsidenId);

	boolean existsByLaporanInsidenId(String laporanInsidenId);

	@Query("SELECT dendaInsiden.id FROM DendaInsiden dendaInsiden ORDER BY LENGTH(dendaInsiden.id) DESC, dendaInsiden.id DESC LIMIT 1")
	Optional<String> findLastId();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT dendaInsiden FROM DendaInsiden dendaInsiden WHERE dendaInsiden.id = :id")
	Optional<DendaInsiden> findByIdForUpdate(String id);

}
