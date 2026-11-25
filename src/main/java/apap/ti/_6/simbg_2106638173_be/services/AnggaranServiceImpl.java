package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.InvalidAnggaranPeriodException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AnggaranServiceImpl implements AnggaranService {

	private final AnggaranRepository anggaranRepository;

	private final EntityManager entityManager;

	public AnggaranServiceImpl(AnggaranRepository anggaranRepository, EntityManager entityManager) {
		this.anggaranRepository = anggaranRepository;
		this.entityManager = entityManager;
	}

	@Override
	public List<Anggaran> findAll() {
		return anggaranRepository.findAllByOrderByIdAsc();
	}

	@Override
	public Anggaran findById(String id) throws AnggaranNotFoundException {
		return anggaranRepository.findById(id).orElseThrow(() -> new AnggaranNotFoundException(id));
	}

	@Override
	public Anggaran findByIdForUpdate(String id) throws AnggaranNotFoundException {
		return anggaranRepository.findByIdForUpdate(id).orElseThrow(() -> new AnggaranNotFoundException(id));
	}

	@Override
	public List<String> findAllSekolahIds() {
		return anggaranRepository.findDistinctSekolahIds();
	}

	@Override
	public Anggaran create(CreateAnggaranRequest request) throws InvalidAnggaranPeriodException {
		if (request.getEndPeriod().isBefore(request.getStartPeriod())) {
			throw new InvalidAnggaranPeriodException();
		}

		String id = IdGenerator.nextId("ANG", anggaranRepository.findLastId());

		Anggaran anggaran = Anggaran.builder()
				.id(id)
				.startPeriod(request.getStartPeriod())
				.endPeriod(request.getEndPeriod())
				.totalAnggaran(request.getTotalAnggaran())
				.status(request.getStatus())
				.description(request.getDescription())
				.sekolahId(request.getSekolahId())
				.build();

		entityManager.persist(anggaran);

		return anggaran;
	}

}
