package apap.ti._6.simbg_2106638173_be.services;

import apap.ti._6.simbg_2106638173_be.dto.responses.home.HomeResponse;
import apap.ti._6.simbg_2106638173_be.models.Anggaran;
import apap.ti._6.simbg_2106638173_be.models.PaymentInvoice;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class HomeServiceImpl implements HomeService {

	private final AnggaranService anggaranService;

	private final PaymentInvoiceService paymentInvoiceService;

	public HomeServiceImpl(AnggaranService anggaranService, PaymentInvoiceService paymentInvoiceService) {
		this.anggaranService = anggaranService;
		this.paymentInvoiceService = paymentInvoiceService;
	}

	@Override
	public HomeResponse getSummary(String role, String actorId) {
		long totalAnggaran = 0;
		for (Anggaran anggaran : anggaranService.findAll()) {
			totalAnggaran += anggaran.getTotalAnggaran();
		}

		List<PaymentInvoice> paymentInvoices;
		if (role.equals("KEPALA_SPPG")) {
			paymentInvoices = paymentInvoiceService.findAllByClaimSubmittedBy(actorId);
		} else {
			paymentInvoices = paymentInvoiceService.findAll();
		}

		long totalNominalInvoice = 0;
		for (PaymentInvoice paymentInvoice : paymentInvoices) {
			totalNominalInvoice += paymentInvoice.getTotalAmount();
		}

		// Integrasi SIMBG2: hitung jumlah sekolah dari GET /api/internal/sekolah, bukan dari sekolahId yang dipakai Anggaran.
		// Kembalikan 503 jika SIMBG2 tidak tersedia.
		long jumlahSekolah = anggaranService.findAllSekolahIds().size();

		return HomeResponse.builder()
				.jumlahSekolah(jumlahSekolah)
				.totalAnggaran(totalAnggaran)
				.jumlahInvoice(paymentInvoices.size())
				.totalNominalInvoice(totalNominalInvoice)
				.build();
	}

}
