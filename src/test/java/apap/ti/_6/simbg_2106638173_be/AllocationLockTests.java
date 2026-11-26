package apap.ti._6.simbg_2106638173_be;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import apap.ti._6.simbg_2106638173_be.services.BahanBakuApiService;
import apap.ti._6.simbg_2106638173_be.dto.responses.bahanbaku.BahanBakuResponse;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.CreateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.budgetcomponent.UpdateBudgetComponentRequest;
import apap.ti._6.simbg_2106638173_be.dto.requests.claimitem.CreateClaimItemRequest;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationBelowUsedAmountException;
import apap.ti._6.simbg_2106638173_be.exceptions.budgetcomponent.AllocationExceedsTotalAnggaranException;
import apap.ti._6.simbg_2106638173_be.services.BudgetComponentService;
import apap.ti._6.simbg_2106638173_be.services.ClaimItemService;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:simbg-allocation-lock;MODE=PostgreSQL;LOCK_TIMEOUT=10000",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=test-only-simbg5-signing-secret-32-bytes"
})
class AllocationLockTests {

	private final ExecutorService executor = Executors.newFixedThreadPool(2);

	@Autowired
	private TransactionTemplate transactionTemplate;

	@MockitoBean
	private BahanBakuApiService bahanBakuApiService;

	@BeforeEach
	void stubSimbg4() {
		when(bahanBakuApiService.findById(anyString(), anyString())).thenReturn(BahanBakuResponse.builder()
				.id("BHN0005")
				.nama("Telur Ayam")
				.status("AKTIF")
				.build());
	}

	@Autowired
	private BudgetComponentService budgetComponentService;

	@Autowired
	private ClaimItemService claimItemService;

	@AfterEach
	void shutDownExecutor() {
		executor.shutdownNow();
	}

	@Test
	void concurrentComponentsCannotOverAllocateTheAnggaran() throws Exception {
		CountDownLatch firstSaved = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);

		Future<?> first = executor.submit(() -> transactionTemplate.executeWithoutResult(transaction -> {
			budgetComponentService.create("ANG0004", createComponent(200_000_000L), "token");
			firstSaved.countDown();
			await(releaseFirst);
		}));
		firstSaved.await();
		Future<?> second = executor.submit(() -> budgetComponentService.create("ANG0004", createComponent(200_000_000L), "token"));

		assertBlocked(second);
		releaseFirst.countDown();
		first.get();
		ExecutionException failure = assertThrows(ExecutionException.class, second::get);
		assertInstanceOf(AllocationExceedsTotalAnggaranException.class, failure.getCause());
	}

	@Test
	void componentAllocationCannotDropBelowAConcurrentClaimItem() throws Exception {
		CountDownLatch firstSaved = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);

		Future<?> first = executor.submit(() -> transactionTemplate.executeWithoutResult(transaction -> {
			claimItemService.create("CLM0004", createClaimItem("BGC0002", 1_000, 3_500L), null);
			firstSaved.countDown();
			await(releaseFirst);
		}));
		firstSaved.await();
		Future<?> second = executor.submit(() -> budgetComponentService.update("ANG0001", "BGC0002", updateComponent(57_000_000L), "token"));

		assertBlocked(second);
		releaseFirst.countDown();
		first.get();
		ExecutionException failure = assertThrows(ExecutionException.class, second::get);
		assertInstanceOf(AllocationBelowUsedAmountException.class, failure.getCause());
	}

	void assertBlocked(Future<?> future) throws Exception {
		assertThrows(TimeoutException.class, () -> future.get(500, TimeUnit.MILLISECONDS));
	}

	private static void await(CountDownLatch latch) {
		try {
			latch.await();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private static CreateBudgetComponentRequest createComponent(long allocatedAmount) {
		CreateBudgetComponentRequest request = new CreateBudgetComponentRequest();
		request.setBahanBakuId("BHN0004");
		request.setAllocatedAmount(allocatedAmount);
		request.setMaxRate(10_000L);
		request.setRateBasis("PER_PORSI");
		return request;
	}

	private static UpdateBudgetComponentRequest updateComponent(long allocatedAmount) {
		UpdateBudgetComponentRequest request = new UpdateBudgetComponentRequest();
		request.setBahanBakuId("BHN0012");
		request.setAllocatedAmount(allocatedAmount);
		request.setMaxRate(4_000L);
		request.setRateBasis("PER_PORSI");
		return request;
	}

	private static CreateClaimItemRequest createClaimItem(String budgetComponentId, int quantity, long unitPrice) {
		CreateClaimItemRequest request = new CreateClaimItemRequest();
		request.setBudgetComponentId(budgetComponentId);
		request.setDescription("Pisang ambon tambahan");
		request.setQuantity(quantity);
		request.setUnitPrice(unitPrice);
		return request;
	}

}
