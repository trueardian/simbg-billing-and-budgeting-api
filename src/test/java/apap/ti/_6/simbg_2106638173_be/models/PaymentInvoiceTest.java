package apap.ti._6.simbg_2106638173_be.models;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentInvoiceTest {

	@Test
	void statusFollowsTheTotalPayment() {
		assertEquals("BELUM_DIBAYAR", invoiceWithPayments().calculateStatus());
		assertEquals("DIBAYAR_SEBAGIAN", invoiceWithPayments(400_000L, 599_999L).calculateStatus());
		assertEquals("LUNAS", invoiceWithPayments(400_000L, 600_000L).calculateStatus());
	}

	@Test
	void paidAmountSumsEveryPayment() {
		assertEquals(1_000_000L, invoiceWithPayments(400_000L, 600_000L).calculatePaidAmount());
	}

	private static PaymentInvoice invoiceWithPayments(long... amounts) {
		PaymentInvoice paymentInvoice = PaymentInvoice.builder().totalAmount(1_000_000L).build();
		for (long amount : amounts) {
			paymentInvoice.getPayments().add(InvoicePayment.builder().amount(amount).build());
		}
		return paymentInvoice;
	}

}
