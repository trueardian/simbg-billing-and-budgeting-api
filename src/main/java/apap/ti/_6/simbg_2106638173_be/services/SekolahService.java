package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.Sekolah;
import java.util.List;

public interface SekolahService {

	List<Sekolah> findAll();

	Sekolah findById(String id) throws SekolahNotFoundException;

}
