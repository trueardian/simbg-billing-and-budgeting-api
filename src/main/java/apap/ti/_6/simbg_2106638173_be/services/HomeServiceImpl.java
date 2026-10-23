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

	private final SekolahService sekolahService;

	private final AnggaranService anggaranService;

	private final PaymentInvoiceService paymentInvoiceService;

	public HomeServiceImpl(SekolahService sekolahService, AnggaranService anggaranService, PaymentInvoiceService paymentInvoiceService) {
		this.sekolahService = sekolahService;
		this.anggaranService = anggaranService;
		this.paymentInvoiceService = paymentInvoiceService;
	}

	@Override
	public HomeResponse getSummary() {
		long totalAnggaran = 0;
		for (Anggaran anggaran : anggaranService.findAll()) {
			totalAnggaran += anggaran.getTotalAnggaran();
		}

		List<PaymentInvoice> paymentInvoices = paymentInvoiceService.findAll();
		long totalNominalInvoice = 0;
		for (PaymentInvoice paymentInvoice : paymentInvoices) {
			totalNominalInvoice += paymentInvoice.getTotalAmount();
		}

		return HomeResponse.builder()
				.jumlahSekolah(sekolahService.findAll().size())
				.totalAnggaran(totalAnggaran)
				.jumlahInvoice(paymentInvoices.size())
				.totalNominalInvoice(totalNominalInvoice)
				.build();
	}

}
