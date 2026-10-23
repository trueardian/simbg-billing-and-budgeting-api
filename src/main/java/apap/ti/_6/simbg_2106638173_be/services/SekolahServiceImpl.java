package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import apap.ti._6.simbg_2106638173_be.repositories.SekolahRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SekolahServiceImpl implements SekolahService {

	private final SekolahRepository sekolahRepository;

	public SekolahServiceImpl(SekolahRepository sekolahRepository) {
		this.sekolahRepository = sekolahRepository;
	}

	@Override
	public List<Sekolah> findAll() {
		return sekolahRepository.findAllByOrderByIdAsc();
	}

	@Override
	public Sekolah findById(String id) throws SekolahNotFoundException {
		return sekolahRepository.findById(id).orElseThrow(() -> new SekolahNotFoundException(id));
	}

}
