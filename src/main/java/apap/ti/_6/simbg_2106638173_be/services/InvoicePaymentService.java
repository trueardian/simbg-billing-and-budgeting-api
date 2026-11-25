package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.requests.invoicepayment.CreateInvoicePaymentRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.DuplicateReferenceNumberException;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.InvoiceAlreadyPaidException;
import apap.ti._6.simbg_2106638173_be.exceptions.invoicepayment.PaymentExceedsRemainingAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.paymentinvoice.PaymentInvoiceNotFoundException;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;

public interface InvoicePaymentService {

	PaymentInvoice create(String invoiceNumber, CreateInvoicePaymentRequest request, String actorId) throws PaymentInvoiceNotFoundException, DuplicateReferenceNumberException, InvoiceAlreadyPaidException, PaymentExceedsRemainingAmountException;

}
