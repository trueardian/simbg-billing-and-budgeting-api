package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.InvalidAnggaranPeriodException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AnggaranServiceImpl implements AnggaranService {

	private final AnggaranRepository anggaranRepository;

	private final SekolahService sekolahService;

	public AnggaranServiceImpl(AnggaranRepository anggaranRepository, SekolahService sekolahService) {
		this.anggaranRepository = anggaranRepository;
		this.sekolahService = sekolahService;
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
	public Anggaran create(CreateAnggaranRequest request) throws InvalidAnggaranPeriodException, SekolahNotFoundException {
		if (request.getEndPeriod().isBefore(request.getStartPeriod())) {
			throw new InvalidAnggaranPeriodException();
		}

		Sekolah sekolah = sekolahService.findById(request.getSekolahId());

		int nextNumber = anggaranRepository.findTopByOrderByIdDesc()
				.map(lastAnggaran -> Integer.parseInt(lastAnggaran.getId().substring(3)) + 1)
				.orElse(1);

		Anggaran anggaran = Anggaran.builder()
				.id(String.format("ANG%04d", nextNumber))
				.startPeriod(request.getStartPeriod())
				.endPeriod(request.getEndPeriod())
				.totalAnggaran(request.getTotalAnggaran())
				.status(request.getStatus())
				.description(request.getDescription())
				.sekolah(sekolah)
				.build();

		return anggaranRepository.save(anggaran);
	}

}
