package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.CreateDendaInsidenRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.dendainsiden.UpdateDendaInsidenStatusRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.laporaninsiden.LaporanInsidenResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.CancellationReasonRequiredException;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.DendaInsidenNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.DuplicateDendaInsidenException;
import apap.ti._6.simbg_2106638173_be.exceptions.dendainsiden.InvalidDendaInsidenStatusTransitionException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenNotEligibleException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.laporaninsiden.LaporanInsidenServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.exceptions.sekolah.SekolahServiceUnavailableException;
import apap.ti._6.simbg_2106638173_be.models.DendaInsiden;
import java.util.List;

public interface DendaInsidenService {

	List<LaporanInsidenResponse> findAllLaporan(String operatorScope) throws SekolahServiceUnavailableException, LaporanInsidenServiceUnavailableException;

	LaporanInsidenResponse findLaporanById(String id, String operatorScope) throws SekolahServiceUnavailableException, LaporanInsidenNotFoundException, LaporanInsidenServiceUnavailableException;

	List<DendaInsiden> findAll(String operatorScope) throws SekolahServiceUnavailableException;

	DendaInsiden findById(String id, String operatorScope) throws SekolahServiceUnavailableException, DendaInsidenNotFoundException;

	DendaInsiden create(CreateDendaInsidenRequest request, String actorId) throws DuplicateDendaInsidenException, LaporanInsidenNotFoundException, LaporanInsidenServiceUnavailableException, LaporanInsidenNotEligibleException;

	DendaInsiden updateStatus(String id, UpdateDendaInsidenStatusRequest request, String actorId) throws DendaInsidenNotFoundException, InvalidDendaInsidenStatusTransitionException, CancellationReasonRequiredException;

}
