package apap.ti._6.simbg_2106638173_be.utils;

import apap.ti._6.simbg_2106638173_be.models.IdCounter;
import apap.ti._6.simbg_2106638173_be.repositories.BuktiPengeluaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.IdCounterRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class BuktiPengeluaranCounterInitializer implements CommandLineRunner {

	private static final String PREFIX = "BPE";

	private final BuktiPengeluaranRepository buktiPengeluaranRepository;
	private final IdCounterRepository idCounterRepository;

	public BuktiPengeluaranCounterInitializer(BuktiPengeluaranRepository buktiPengeluaranRepository,
			IdCounterRepository idCounterRepository) {
		this.buktiPengeluaranRepository = buktiPengeluaranRepository;
		this.idCounterRepository = idCounterRepository;
	}

	@Override
	@Transactional
	public void run(String... args) {
		IdCounter counter = idCounterRepository.findByPrefixForUpdate(PREFIX).orElse(null);
		long maxBuktiNumber = buktiPengeluaranRepository.findLastId()
				.map(id -> Long.parseLong(id.substring(PREFIX.length())))
				.orElse(0L);
		if (counter == null) {
			idCounterRepository.save(new IdCounter(PREFIX, maxBuktiNumber));
		} else if (counter.getLastNumber() < maxBuktiNumber) {
			counter.setLastNumber(maxBuktiNumber);
		}
	}
}
