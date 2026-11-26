package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.anggaran.CreateAnggaranRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.AnggaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.anggaran.InvalidAnggaranPeriodException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import java.util.List;

public interface AnggaranService {

	List<Anggaran> findAll();

	List<Anggaran> findAllWithNamaSekolah();

	Anggaran findById(String id) throws AnggaranNotFoundException;

	Anggaran findByIdWithNamaSekolah(String id) throws AnggaranNotFoundException;

	Anggaran findByIdForUpdate(String id) throws AnggaranNotFoundException;

	List<String> findAllSekolahIds();

	Anggaran create(CreateAnggaranRequest request)
			throws InvalidAnggaranPeriodException, SekolahNotFoundException, SekolahServiceUnavailableException;

}
