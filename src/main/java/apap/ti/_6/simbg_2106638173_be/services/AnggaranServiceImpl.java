package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.repositories.AnggaranRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AnggaranServiceImpl implements AnggaranService {

	private final AnggaranRepository anggaranRepository;

	public AnggaranServiceImpl(AnggaranRepository anggaranRepository) {
		this.anggaranRepository = anggaranRepository;
	}

	@Override
	public List<Anggaran> findAll() {
		return anggaranRepository.findAllByOrderByIdAsc();
	}

}
