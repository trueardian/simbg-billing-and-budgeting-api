package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.CreateDendaInsidenRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.UpdateDendaInsidenStatusRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.sekolah.SekolahResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.CancellationReasonRequiredException;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.DendaInsidenNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.DuplicateDendaInsidenException;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.InvalidDendaInsidenStatusTransitionException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenNotEligibleException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import apap.ti._6.simbg_2106638173_be.repositories.DendaInsidenRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DendaInsidenServiceImpl implements DendaInsidenService {

	private static final Logger log = LoggerFactory.getLogger(DendaInsidenServiceImpl.class);

	private static final Set<String> ELIGIBLE_LAPORAN_STATUSES = Set.of("DITINJAU", "SELESAI");

	private final DendaInsidenRepository dendaInsidenRepository;

	private final LaporanInsidenApiService laporanInsidenApiService;

	private final SekolahApiService sekolahApiService;

	private final EntityManager entityManager;

	public DendaInsidenServiceImpl(DendaInsidenRepository dendaInsidenRepository, LaporanInsidenApiService laporanInsidenApiService,
			SekolahApiService sekolahApiService, EntityManager entityManager) {
		this.dendaInsidenRepository = dendaInsidenRepository;
		this.laporanInsidenApiService = laporanInsidenApiService;
		this.sekolahApiService = sekolahApiService;
		this.entityManager = entityManager;
	}

	@Override
	public List<LaporanInsidenResponse> findAllLaporan(String operatorScope) throws SekolahServiceUnavailableException, LaporanInsidenServiceUnavailableException {
		List<LaporanInsidenResponse> laporanList = laporanInsidenApiService.findAll();

		if (operatorScope != null) {
			Set<String> sekolahIds = findSekolahIdsOf(operatorScope);
			laporanList = laporanList.stream()
					.filter(laporan -> sekolahIds.contains(laporan.getSekolahId()))
					.toList();
		}

		Map<String, String> dendaIdByLaporanId = new HashMap<>();
		for (DendaInsiden dendaInsiden : dendaInsidenRepository.findAll()) {
			dendaIdByLaporanId.put(dendaInsiden.getLaporanInsidenId(), dendaInsiden.getId());
		}
		for (LaporanInsidenResponse laporan : laporanList) {
			markDenda(laporan, dendaIdByLaporanId.get(laporan.getId()));
		}
		return laporanList;
	}

	@Override
	public LaporanInsidenResponse findLaporanById(String id, String operatorScope) throws SekolahServiceUnavailableException, LaporanInsidenNotFoundException, LaporanInsidenServiceUnavailableException {
		LaporanInsidenResponse laporan = laporanInsidenApiService.findById(id);

		if (operatorScope != null && !findSekolahIdsOf(operatorScope).contains(laporan.getSekolahId())) {
			throw new LaporanInsidenNotFoundException(id);
		}

		String dendaId = dendaInsidenRepository.findByLaporanInsidenId(id)
				.map(DendaInsiden::getId)
				.orElse(null);
		markDenda(laporan, dendaId);
		return laporan;
	}

	@Override
	public List<DendaInsiden> findAll(String operatorScope) throws SekolahServiceUnavailableException {
		List<DendaInsiden> dendaList;
		if (operatorScope == null) {
			dendaList = dendaInsidenRepository.findAllByOrderByIdAsc();
		} else {
			dendaList = dendaInsidenRepository.findAllBySekolahIdInOrderByIdAsc(findSekolahIdsOf(operatorScope));
		}

		List<LaporanInsidenResponse> laporanList;
		try {
			laporanList = laporanInsidenApiService.findAll();
		} catch (LaporanInsidenServiceUnavailableException exception) {
			log.warn("Daftar denda dikembalikan tanpa laporanInsiden karena SIMBG2 tidak tersedia");
			return dendaList;
		}

		Map<String, LaporanInsidenResponse> laporanById = new HashMap<>();
		for (LaporanInsidenResponse laporan : laporanList) {
			laporanById.put(laporan.getId(), laporan);
		}
		for (DendaInsiden dendaInsiden : dendaList) {
			LaporanInsidenResponse laporan = laporanById.get(dendaInsiden.getLaporanInsidenId());
			if (laporan != null) {
				markDenda(laporan, dendaInsiden.getId());
			}
			dendaInsiden.setLaporanInsiden(laporan);
		}
		return dendaList;
	}

	@Override
	public DendaInsiden findById(String id, String operatorScope) throws SekolahServiceUnavailableException, DendaInsidenNotFoundException {
		DendaInsiden dendaInsiden = dendaInsidenRepository.findById(id).orElseThrow(() -> new DendaInsidenNotFoundException(id));

		if (operatorScope != null && !findSekolahIdsOf(operatorScope).contains(dendaInsiden.getSekolahId())) {
			throw new DendaInsidenNotFoundException(id);
		}

		attachLaporanInsiden(dendaInsiden);
		return dendaInsiden;
	}

	@Override
	public DendaInsiden create(CreateDendaInsidenRequest request, String actorId) throws DuplicateDendaInsidenException, LaporanInsidenNotFoundException, LaporanInsidenServiceUnavailableException, LaporanInsidenNotEligibleException {
		if (dendaInsidenRepository.existsByLaporanInsidenId(request.getLaporanInsidenId())) {
			throw new DuplicateDendaInsidenException(request.getLaporanInsidenId());
		}

		LaporanInsidenResponse laporan = laporanInsidenApiService.findById(request.getLaporanInsidenId());

		if (!ELIGIBLE_LAPORAN_STATUSES.contains(laporan.getStatus())) {
			throw new LaporanInsidenNotEligibleException(laporan.getId(), laporan.getStatus());
		}

		String id = IdGenerator.nextId("DND", dendaInsidenRepository.findLastId());

		DendaInsiden dendaInsiden = DendaInsiden.builder()
				.id(id)
				.laporanInsidenId(laporan.getId())
				.sekolahId(laporan.getSekolahId())
				.jenisDenda(request.getJenisDenda())
				.nominal(request.getNominal())
				.alasanPenetapan(request.getAlasanPenetapan())
				.status("DITETAPKAN")
				.ditetapkanAt(LocalDateTime.now())
				.ditetapkanOleh(actorId)
				.build();

		entityManager.persist(dendaInsiden);

		markDenda(laporan, id);
		dendaInsiden.setLaporanInsiden(laporan);
		return dendaInsiden;
	}

	@Override
	public DendaInsiden updateStatus(String id, UpdateDendaInsidenStatusRequest request, String actorId) throws DendaInsidenNotFoundException, InvalidDendaInsidenStatusTransitionException, CancellationReasonRequiredException {
		DendaInsiden dendaInsiden = dendaInsidenRepository.findByIdForUpdate(id).orElseThrow(() -> new DendaInsidenNotFoundException(id));
		String newStatus = request.getStatus();

		if (!dendaInsiden.getStatus().equals("DITETAPKAN")) {
			throw new InvalidDendaInsidenStatusTransitionException(dendaInsiden.getStatus(), newStatus);
		}

		if (newStatus.equals("DIBATALKAN")) {
			if (request.getAlasanPembatalan() == null || request.getAlasanPembatalan().isBlank()) {
				throw new CancellationReasonRequiredException();
			}

			dendaInsiden.setAlasanPembatalan(request.getAlasanPembatalan());
		}

		dendaInsiden.setStatus(newStatus);
		dendaInsiden.setStatusDiubahAt(LocalDateTime.now());
		dendaInsiden.setStatusDiubahOleh(actorId);

		attachLaporanInsiden(dendaInsiden);
		return dendaInsiden;
	}

	private Set<String> findSekolahIdsOf(String operatorSekolahId) throws SekolahServiceUnavailableException {
		return sekolahApiService.findAllByOperator(operatorSekolahId).stream()
				.map(SekolahResponse::getId)
				.collect(Collectors.toSet());
	}

	private void attachLaporanInsiden(DendaInsiden dendaInsiden) {
		try {
			LaporanInsidenResponse laporan = laporanInsidenApiService.findById(dendaInsiden.getLaporanInsidenId());
			markDenda(laporan, dendaInsiden.getId());
			dendaInsiden.setLaporanInsiden(laporan);
		} catch (LaporanInsidenNotFoundException | LaporanInsidenServiceUnavailableException exception) {
			log.warn("Denda {} dikembalikan tanpa laporanInsiden: {}", dendaInsiden.getId(), exception.getMessage());
		}
	}

	private void markDenda(LaporanInsidenResponse laporan, String dendaId) {
		laporan.setDendaId(dendaId);
		laporan.setDapatDidenda(dendaId == null && ELIGIBLE_LAPORAN_STATUSES.contains(laporan.getStatus()));
	}

}
