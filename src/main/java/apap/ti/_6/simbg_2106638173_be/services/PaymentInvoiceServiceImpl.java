package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.paymentinvoice.CreatePaymentInvoiceRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.StatistikItemResponse;
import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.StatistikResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.ClaimNotApprovedException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.InvalidDueDateException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.InvoiceAlreadyIssuedException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.PaymentInvoiceNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.Claim;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.repositories.PaymentInvoiceRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentInvoiceServiceImpl implements PaymentInvoiceService {

	private final PaymentInvoiceRepository paymentInvoiceRepository;

	private final ClaimService claimService;

	private final EntityManager entityManager;

	public PaymentInvoiceServiceImpl(PaymentInvoiceRepository paymentInvoiceRepository, ClaimService claimService, EntityManager entityManager) {
		this.paymentInvoiceRepository = paymentInvoiceRepository;
		this.claimService = claimService;
		this.entityManager = entityManager;
	}

	@Override
	public List<PaymentInvoice> findAll(String dapurScope) {
		if (dapurScope == null) {
			return paymentInvoiceRepository.findAllByOrderByInvoiceNumberAsc();
		}

		return paymentInvoiceRepository.findAllByClaimDapurIdOrderByInvoiceNumberAsc(dapurScope);
	}

	@Override
	public List<PaymentInvoice> findAllByClaimSubmittedBy(String submittedBy) {
		return paymentInvoiceRepository.findAllByClaimSubmittedByOrderByInvoiceNumberAsc(submittedBy);
	}

	@Override
	public PaymentInvoice findByInvoiceNumber(String invoiceNumber, String dapurScope) throws PaymentInvoiceNotFoundException {
		return paymentInvoiceRepository.findById(invoiceNumber)
				.filter(paymentInvoice -> paymentInvoice.getClaim().isVisibleTo(dapurScope))
				.orElseThrow(() -> new PaymentInvoiceNotFoundException(invoiceNumber));
	}

	@Override
	public PaymentInvoice findByInvoiceNumberForUpdate(String invoiceNumber) throws PaymentInvoiceNotFoundException {
		return paymentInvoiceRepository.findByInvoiceNumberForUpdate(invoiceNumber)
				.orElseThrow(() -> new PaymentInvoiceNotFoundException(invoiceNumber));
	}

	@Override
	public PaymentInvoice create(CreatePaymentInvoiceRequest request) throws ClaimNotFoundException, ClaimNotApprovedException, InvoiceAlreadyIssuedException, InvalidDueDateException {
		Claim claim = claimService.findById(request.getClaimId(), null);

		if (!claim.getStatus().equals("DISETUJUI")) {
			throw new ClaimNotApprovedException(claim.getId());
		}

		if (paymentInvoiceRepository.existsByClaimId(claim.getId())) {
			throw new InvoiceAlreadyIssuedException(claim.getId());
		}

		if (!request.getDueDate().isAfter(request.getInvoiceDate())) {
			throw new InvalidDueDateException();
		}

		String prefix = "INV-MBG-" + request.getInvoiceDate().getYear() + "-";
		String invoiceNumber = IdGenerator.nextId(prefix, paymentInvoiceRepository.findLastInvoiceNumber(prefix));

		PaymentInvoice paymentInvoice = PaymentInvoice.builder()
				.invoiceNumber(invoiceNumber)
				.invoiceDate(request.getInvoiceDate())
				.dueDate(request.getDueDate())
				.totalAmount(claim.getTotalClaim())
				.claim(claim)
				.build();

		entityManager.persist(paymentInvoice);

		return paymentInvoice;
	}

	@Override
	public StatistikResponse getStatistik() {
		List<Claim> claims = claimService.findAll(null);
		List<StatistikItemResponse> claimStatistics = new ArrayList<>();
		for (String status : List.of("DIAJUKAN", "DISETUJUI", "DITOLAK", "DIBATALKAN")) {
			long jumlah = 0;
			long totalNominal = 0;
			for (Claim claim : claims) {
				if (claim.getStatus().equals(status)) {
					jumlah++;
					totalNominal += claim.getTotalClaim();
				}
			}
			claimStatistics.add(StatistikItemResponse.builder()
					.status(status)
					.jumlah(jumlah)
					.totalNominal(totalNominal)
					.build());
		}

		List<PaymentInvoice> paymentInvoices = paymentInvoiceRepository.findAll();
		TreeSet<LocalDate> months = new TreeSet<>();
		for (PaymentInvoice paymentInvoice : paymentInvoices) {
			months.add(paymentInvoice.getInvoiceDate().withDayOfMonth(1));
		}
		List<StatistikItemResponse> invoiceStatistics = new ArrayList<>();
		for (LocalDate month : months) {
			long jumlah = 0;
			long totalNominal = 0;
			for (PaymentInvoice paymentInvoice : paymentInvoices) {
				if (paymentInvoice.getInvoiceDate().withDayOfMonth(1).equals(month)) {
					jumlah++;
					totalNominal += paymentInvoice.getTotalAmount();
				}
			}
			invoiceStatistics.add(StatistikItemResponse.builder()
					.status(month.toString())
					.jumlah(jumlah)
					.totalNominal(totalNominal)
					.build());
		}

		return StatistikResponse.builder()
				.claimStatistics(claimStatistics)
				.invoiceStatistics(invoiceStatistics)
				.build();
	}

}
