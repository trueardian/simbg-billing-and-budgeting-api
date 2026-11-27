package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.BuktiPengeluaranNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.BuktiPengeluaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.InvalidBuktiPengeluaranFileException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimItemNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaranIsi;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface BuktiPengeluaranService {

	List<BuktiPengeluaran> findAll(String claimId, String claimItemId, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException;

	BuktiPengeluaran findById(String claimId, String claimItemId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotFoundException;

	BuktiPengeluaranIsi findIsiById(String claimId, String claimItemId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotFoundException;

	BuktiPengeluaran create(String claimId, String claimItemId, MultipartFile file, String actorId, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotEditableException, InvalidBuktiPengeluaranFileException;

	void delete(String claimId, String claimItemId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotFoundException, BuktiPengeluaranNotEditableException;

}
