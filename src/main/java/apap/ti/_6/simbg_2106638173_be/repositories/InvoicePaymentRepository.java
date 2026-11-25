package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.InvoicePayment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InvoicePaymentRepository extends JpaRepository<InvoicePayment, String> {

	boolean existsByReferenceNumber(String referenceNumber);

	@Query("SELECT invoicePayment.id FROM InvoicePayment invoicePayment ORDER BY LENGTH(invoicePayment.id) DESC, invoicePayment.id DESC LIMIT 1")
	Optional<String> findLastId();

}
