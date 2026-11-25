package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentInvoiceRepository extends JpaRepository<PaymentInvoice, String> {

	List<PaymentInvoice> findAllByOrderByInvoiceNumberAsc();

	List<PaymentInvoice> findAllByClaimSubmittedByOrderByInvoiceNumberAsc(String submittedBy);

	List<PaymentInvoice> findAllByClaimDapurIdOrderByInvoiceNumberAsc(String dapurId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT paymentInvoice FROM PaymentInvoice paymentInvoice WHERE paymentInvoice.invoiceNumber = :invoiceNumber")
	Optional<PaymentInvoice> findByInvoiceNumberForUpdate(String invoiceNumber);

	@Query("SELECT paymentInvoice.invoiceNumber FROM PaymentInvoice paymentInvoice WHERE paymentInvoice.invoiceNumber LIKE CONCAT(:prefix, '%') ORDER BY LENGTH(paymentInvoice.invoiceNumber) DESC, paymentInvoice.invoiceNumber DESC LIMIT 1")
	Optional<String> findLastInvoiceNumber(String prefix);

	boolean existsByClaimId(String claimId);

}
