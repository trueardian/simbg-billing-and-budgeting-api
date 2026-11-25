package apap.ti._6.simbg_2106638173_be.repositories;

import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentInvoiceRepository extends JpaRepository<PaymentInvoice, String> {

	List<PaymentInvoice> findAllByOrderByInvoiceNumberAsc();

	List<PaymentInvoice> findAllByClaimSubmittedByOrderByInvoiceNumberAsc(String submittedBy);

	Optional<PaymentInvoice> findTopByInvoiceNumberStartingWithOrderByInvoiceNumberDesc(String prefix);

	boolean existsByClaimId(String claimId);

}
