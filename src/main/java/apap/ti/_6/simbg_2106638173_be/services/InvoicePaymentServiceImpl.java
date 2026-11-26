package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.invoicepayment.CreateInvoicePaymentRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.DuplicateReferenceNumberException;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.InvoiceAlreadyPaidException;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.PaymentExceedsRemainingAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.PaymentInvoiceNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.InvoicePayment;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import apap.ti._6.simbg_2106638173_be.repositories.InvoicePaymentRepository;
import apap.ti._6.simbg_2106638173_be.utils.IdGenerator;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InvoicePaymentServiceImpl implements InvoicePaymentService {

	private final InvoicePaymentRepository invoicePaymentRepository;

	private final PaymentInvoiceService paymentInvoiceService;

	private final EntityManager entityManager;

	public InvoicePaymentServiceImpl(InvoicePaymentRepository invoicePaymentRepository, PaymentInvoiceService paymentInvoiceService, EntityManager entityManager) {
		this.invoicePaymentRepository = invoicePaymentRepository;
		this.paymentInvoiceService = paymentInvoiceService;
		this.entityManager = entityManager;
	}

	@Override
	public PaymentInvoice create(String invoiceNumber, CreateInvoicePaymentRequest request, String actorId) throws PaymentInvoiceNotFoundException, DuplicateReferenceNumberException, InvoiceAlreadyPaidException, PaymentExceedsRemainingAmountException {
		PaymentInvoice paymentInvoice = paymentInvoiceService.findByInvoiceNumberForUpdate(invoiceNumber);

		// Dicek sebelum status LUNAS dan sisa tagihan supaya kiriman ulang terbaca sebagai duplikat, bukan kesalahan nominal
		if (invoicePaymentRepository.existsByReferenceNumber(request.getReferenceNumber())) {
			throw new DuplicateReferenceNumberException(request.getReferenceNumber());
		}

		long remainingAmount = paymentInvoice.getTotalAmount() - paymentInvoice.calculatePaidAmount();

		if (remainingAmount == 0) {
			throw new InvoiceAlreadyPaidException(invoiceNumber);
		}

		if (request.getAmount() > remainingAmount) {
			throw new PaymentExceedsRemainingAmountException(remainingAmount);
		}

		String id = IdGenerator.nextId("PAY", invoicePaymentRepository.findLastId());

		InvoicePayment invoicePayment = InvoicePayment.builder()
				.id(id)
				.amount(request.getAmount())
				.paymentDate(request.getPaymentDate())
				.referenceNumber(request.getReferenceNumber())
				.recordedBy(actorId)
				.paymentInvoice(paymentInvoice)
				.build();

		entityManager.persist(invoicePayment);
		paymentInvoice.getPayments().add(invoicePayment);

		return paymentInvoice;
	}

}
