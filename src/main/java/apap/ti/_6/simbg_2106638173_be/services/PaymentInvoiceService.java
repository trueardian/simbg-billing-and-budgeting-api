package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.paymentinvoice.CreatePaymentInvoiceRequest;
import apap.ti._6.simbg_2106638173_be.dto.responses.paymentinvoice.StatistikResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.claim.ClaimNotFoundException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.ClaimNotApprovedException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.InvalidDueDateException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.InvoiceAlreadyIssuedException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.PaymentInvoiceNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import java.util.List;

public interface PaymentInvoiceService {

	List<PaymentInvoice> findAll(String dapurScope);

	List<PaymentInvoice> findAllByClaimSubmittedBy(String submittedBy);

	PaymentInvoice findByInvoiceNumber(String invoiceNumber, String dapurScope) throws PaymentInvoiceNotFoundException;

	PaymentInvoice findByInvoiceNumberForUpdate(String invoiceNumber) throws PaymentInvoiceNotFoundException;

	PaymentInvoice create(CreatePaymentInvoiceRequest request) throws ClaimNotFoundException, ClaimNotApprovedException, InvoiceAlreadyIssuedException, InvalidDueDateException;

	StatistikResponse getStatistik();

}
