package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.InvalidAnggaranPeriodException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AnggaranServiceImpl implements AnggaranService {

	private static final Logger log = LoggerFactory.getLogger(AnggaranServiceImpl.class);

	private final AnggaranRepository anggaranRepository;

	private final EntityManager entityManager;

	private final SekolahApiService sekolahApiService;

	public AnggaranServiceImpl(AnggaranRepository anggaranRepository, EntityManager entityManager,
			SekolahApiService sekolahApiService) {
		this.anggaranRepository = anggaranRepository;
		this.entityManager = entityManager;
		this.sekolahApiService = sekolahApiService;
	}

	@Override
	public List<Anggaran> findAll() {
		return anggaranRepository.findAllByOrderByIdAsc();
	}

	@Override
	public List<Anggaran> findAllWithNamaSekolah() {
		List<Anggaran> anggaranList = anggaranRepository.findAllByOrderByIdAsc();

		List<SekolahResponse> sekolahList;
		try {
			sekolahList = sekolahApiService.findAll();
		} catch (SekolahServiceUnavailableException exception) {
			log.warn("Daftar anggaran dikembalikan tanpa namaSekolah karena SIMBG2 tidak tersedia");
			return anggaranList;
		}

		Map<String, String> namaSekolahById = new HashMap<>();
		for (SekolahResponse sekolah : sekolahList) {
			namaSekolahById.put(sekolah.getId(), sekolah.getNamaSekolah());
		}
		for (Anggaran anggaran : anggaranList) {
			anggaran.setNamaSekolah(namaSekolahById.get(anggaran.getSekolahId()));
		}
		return anggaranList;
	}

	@Override
	public Anggaran findById(String id) throws AnggaranNotFoundException {
		return anggaranRepository.findById(id).orElseThrow(() -> new AnggaranNotFoundException(id));
	}

	@Override
	public Anggaran findByIdWithNamaSekolah(String id) throws AnggaranNotFoundException {
		Anggaran anggaran = findById(id);

		try {
			SekolahResponse sekolah = sekolahApiService.findById(anggaran.getSekolahId());
			anggaran.setNamaSekolah(sekolah.getNamaSekolah());
		} catch (SekolahNotFoundException | SekolahServiceUnavailableException exception) {
			log.warn("Detail anggaran {} dikembalikan tanpa namaSekolah: {}", id, exception.getMessage());
		}
		return anggaran;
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
	public Anggaran create(CreateAnggaranRequest request)
			throws InvalidAnggaranPeriodException, SekolahNotFoundException, SekolahServiceUnavailableException {
		if (request.getEndPeriod().isBefore(request.getStartPeriod())) {
			throw new InvalidAnggaranPeriodException();
		}

		SekolahResponse sekolah = sekolahApiService.findById(request.getSekolahId());

		String id = IdGenerator.nextId("ANG", anggaranRepository.findLastId());

		Anggaran anggaran = Anggaran.builder()
				.id(id)
				.startPeriod(request.getStartPeriod())
				.endPeriod(request.getEndPeriod())
				.totalAnggaran(request.getTotalAnggaran())
				.status(request.getStatus())
				.description(request.getDescription())
				.sekolahId(request.getSekolahId())
				.namaSekolah(sekolah.getNamaSekolah())
				.build();

		entityManager.persist(anggaran);

		return anggaran;
	}

}
