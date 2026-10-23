package apap.ti._6.simbg_2106638173_be.utils;

import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import apap.ti._6.simbg_2106638173_be.repositories.SekolahRepository;
import java.util.Locale;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class Seeder implements CommandLineRunner {

	private final SekolahRepository sekolahRepository;

	public Seeder(SekolahRepository sekolahRepository) {
		this.sekolahRepository = sekolahRepository;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (sekolahRepository.count() > 0) {
			return;
		}

		Faker faker = new Faker(Locale.of("id", "ID"));

		for (int i = 1; i <= 10; i++) {
			String educationLevel = faker.options().option("SD", "SMP", "SMA", "SMK");
			Sekolah sekolah = Sekolah.builder()
					.id(String.format("SKL%04d", i))
					.nama(educationLevel + " " + faker.address().cityName())
					.educationLevel(educationLevel)
					.address(faker.address().fullAddress())
					.build();
			sekolahRepository.save(sekolah);
		}
	}

}
