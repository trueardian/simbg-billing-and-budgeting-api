package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.BuktiPengeluaranNotEditableException;
import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.BuktiPengeluaranNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.buktipengeluaran.InvalidBuktiPengeluaranFileException;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.claimitem.ClaimItemNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaran;
import apap.ti._6.simbg_2106638173_be.models.BuktiPengeluaranIsi;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.ClaimItem;
import apap.ti._6.simbg_2106638173_be.models.IdCounter;
import apap.ti._6.simbg_2106638173_be.repositories.BuktiPengeluaranIsiRepository;
import apap.ti._6.simbg_2106638173_be.repositories.BuktiPengeluaranRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimItemRepository;
import apap.ti._6.simbg_2106638173_be.repositories.ClaimRepository;
import apap.ti._6.simbg_2106638173_be.repositories.IdCounterRepository;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class BuktiPengeluaranServiceImpl implements BuktiPengeluaranService {

	private static final byte[] PDF_SIGNATURE = {'%', 'P', 'D', 'F', '-'};
	private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

	private final BuktiPengeluaranRepository buktiPengeluaranRepository;

	private final BuktiPengeluaranIsiRepository buktiPengeluaranIsiRepository;

	private final ClaimRepository claimRepository;

	private final ClaimItemRepository claimItemRepository;

	private final IdCounterRepository idCounterRepository;

	private final EntityManager entityManager;

	public BuktiPengeluaranServiceImpl(BuktiPengeluaranRepository buktiPengeluaranRepository, BuktiPengeluaranIsiRepository buktiPengeluaranIsiRepository, ClaimRepository claimRepository, ClaimItemRepository claimItemRepository, IdCounterRepository idCounterRepository, EntityManager entityManager) {
		this.buktiPengeluaranRepository = buktiPengeluaranRepository;
		this.buktiPengeluaranIsiRepository = buktiPengeluaranIsiRepository;
		this.claimRepository = claimRepository;
		this.claimItemRepository = claimItemRepository;
		this.idCounterRepository = idCounterRepository;
		this.entityManager = entityManager;
	}

	@Override
	public List<BuktiPengeluaran> findAll(String claimId, String claimItemId, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException {
		Claim claim = claimRepository.findVisibleById(claimId, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(claimId));

		return findClaimItem(claim, claimItemId).getBuktiPengeluaran();
	}

	@Override
	public BuktiPengeluaran findById(String claimId, String claimItemId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotFoundException {
		Claim claim = claimRepository.findVisibleById(claimId, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(claimId));

		return findBuktiPengeluaran(findClaimItem(claim, claimItemId), id);
	}

	@Override
	public BuktiPengeluaranIsi findIsiById(String claimId, String claimItemId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotFoundException {
		BuktiPengeluaran buktiPengeluaran = findById(claimId, claimItemId, id, dapurScope);

		return buktiPengeluaranIsiRepository.findById(buktiPengeluaran.getId())
				.orElseThrow(() -> new BuktiPengeluaranNotFoundException(id));
	}

	@Override
	public BuktiPengeluaran create(String claimId, String claimItemId, MultipartFile file, String actorId, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotEditableException, InvalidBuktiPengeluaranFileException {
		Claim claim = findEditableClaimForUpdate(claimId, dapurScope);
		ClaimItem claimItem = findClaimItem(claim, claimItemId);

		if (file == null || file.isEmpty()) {
			throw new InvalidBuktiPengeluaranFileException("File bukti pengeluaran wajib diunggah");
		}

		if (file.getSize() > BuktiPengeluaranIsi.MAX_SIZE_BYTES) {
			throw new InvalidBuktiPengeluaranFileException("Ukuran file bukti pengeluaran maksimal 5 MB");
		}

		String namaFile = StringUtils.getFilename(StringUtils.cleanPath(file.getOriginalFilename()));
		if (!StringUtils.hasText(namaFile) || namaFile.length() > 255) {
			throw new InvalidBuktiPengeluaranFileException("Nama file bukti pengeluaran wajib diisi dan maksimal 255 karakter");
		}

		byte[] isi;
		try {
			isi = file.getBytes();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}

		String tipeFile = detectTipeFile(isi);
		IdCounter idCounter = idCounterRepository.findByPrefixForUpdate("BPE").orElseThrow();
		idCounter.setLastNumber(idCounter.getLastNumber() + 1);
		String id = String.format("BPE%04d", idCounter.getLastNumber());

		BuktiPengeluaran buktiPengeluaran = BuktiPengeluaran.builder()
				.id(id)
				.claimItem(claimItem)
				.namaFile(namaFile)
				.fileUrl("/claim/" + claim.getId() + "/item/" + claimItem.getId() + "/bukti/" + id + "/file")
				.tipeFile(tipeFile)
				.uploadedBy(actorId)
				.createdAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS))
				.build();

		entityManager.persist(buktiPengeluaran);
		entityManager.persist(BuktiPengeluaranIsi.builder()
				.buktiPengeluaran(buktiPengeluaran)
				.isi(isi)
				.build());
		claimItem.getBuktiPengeluaran().add(buktiPengeluaran);

		return buktiPengeluaran;
	}

	@Override
	public void delete(String claimId, String claimItemId, String id, String dapurScope) throws ClaimNotFoundException, ClaimItemNotFoundException, BuktiPengeluaranNotFoundException, BuktiPengeluaranNotEditableException {
		Claim claim = findEditableClaimForUpdate(claimId, dapurScope);
		ClaimItem claimItem = findClaimItem(claim, claimItemId);
		BuktiPengeluaran buktiPengeluaran = findBuktiPengeluaran(claimItem, id);

		buktiPengeluaranIsiRepository.deleteById(buktiPengeluaran.getId());
		claimItem.getBuktiPengeluaran().remove(buktiPengeluaran);
		buktiPengeluaranRepository.delete(buktiPengeluaran);
	}

	private Claim findEditableClaimForUpdate(String claimId, String dapurScope) {
		Claim claim = claimRepository.findVisibleByIdForUpdate(claimId, dapurScope)
				.orElseThrow(() -> new ClaimNotFoundException(claimId));

		if (!claim.getStatus().equals("DIAJUKAN")) {
			throw new BuktiPengeluaranNotEditableException(claim.getStatus());
		}

		return claim;
	}

	private ClaimItem findClaimItem(Claim claim, String claimItemId) {
		return claimItemRepository.findByIdAndClaim(claimItemId, claim)
				.orElseThrow(() -> new ClaimItemNotFoundException(claimItemId));
	}

	private BuktiPengeluaran findBuktiPengeluaran(ClaimItem claimItem, String id) {
		return buktiPengeluaranRepository.findByIdAndClaimItem(id, claimItem)
				.orElseThrow(() -> new BuktiPengeluaranNotFoundException(id));
	}

	private String detectTipeFile(byte[] isi) {
		if (startsWith(isi, PDF_SIGNATURE)) {
			return "application/pdf";
		}
		if (startsWith(isi, PNG_SIGNATURE)) {
			return "image/png";
		}
		if (startsWith(isi, JPEG_SIGNATURE)) {
			return "image/jpeg";
		}
		throw new InvalidBuktiPengeluaranFileException("Format file bukti pengeluaran harus PDF, JPG, atau PNG");
	}

	private boolean startsWith(byte[] isi, byte[] signature) {
		return isi.length >= signature.length && Arrays.equals(isi, 0, signature.length, signature, 0, signature.length);
	}

}
