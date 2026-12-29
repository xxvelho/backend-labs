package dev.labs.idempotency;

import static org.assertj.core.api.Assertions.assertThat;

import dev.labs.idempotency.client.PaymentProvider;
import dev.labs.idempotency.model.Payment;
import dev.labs.idempotency.model.PaymentStatus;
import dev.labs.idempotency.repository.PaymentRepository;
import dev.labs.idempotency.service.CheckThenCharge;
import dev.labs.idempotency.service.ClaimThenCharge;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
class IdempotencyTest {

    private static final int REQUESTS = 50;
    private static final int ROUNDS = 20;

    @Autowired
    CheckThenCharge checkThenCharge;
    @Autowired
    ClaimThenCharge claimThenCharge;
    @Autowired
    PaymentRepository payments;
    @Autowired
    FakeProvider provider;

    @Test
    void checkingFirstChargesMoreThanOnce() throws Exception {
        List<Integer> charges = run("check-then-charge", checkThenCharge::pay);

        assertThat(charges).allMatch(n -> n > 1);
    }

    @Test
    void claimingFirstChargesExactlyOnce() throws Exception {
        List<Integer> charges = run("claim-then-charge", claimThenCharge::pay);

        assertThat(charges).allMatch(n -> n == 1);
    }

    private List<Integer> run(String name, Strategy strategy) throws Exception {
        List<Integer> charges = new ArrayList<>();
        int errors = 0;
        for (int round = 0; round < ROUNDS; round++) {
            provider.charges.set(0);
            String key = UUID.randomUUID().toString();
            errors += sendAtTheSameTime(() -> strategy.pay(key, 1_000));
            charges.add(provider.charges.get());
            assertThat(payments.findById(key)).get()
                    .extracting(Payment::getStatus).isEqualTo(PaymentStatus.PAID);
        }
        var stats = charges.stream().mapToInt(Integer::intValue).summaryStatistics();
        System.out.printf("RESULT %s: %d rounds x %d requests | charges per round: min %d, avg %.1f, max %d | errors: %d%n",
                name, ROUNDS, REQUESTS, stats.getMin(), stats.getAverage(), stats.getMax(), errors);
        return charges;
    }

    private int sendAtTheSameTime(Runnable request) throws InterruptedException {
        var ready = new CountDownLatch(REQUESTS);
        var start = new CountDownLatch(1);
        int errors = 0;
        try (var executor = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    request.run();
                    return null;
                }));
            }
            ready.await();
            start.countDown();
            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (ExecutionException e) {
                    errors++;
                }
            }
        }
        return errors;
    }

    interface Strategy {
        void pay(String key, long amountCents);
    }

    static class FakeProvider implements PaymentProvider {

        final AtomicInteger charges = new AtomicInteger();

        @Override
        public void charge(String key, long amountCents) {
            charges.incrementAndGet();
            try {
                Thread.sleep(Duration.ofMillis(100));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @TestConfiguration
    static class Config {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17-alpine");
        }

        @Bean
        FakeProvider fakeProvider() {
            return new FakeProvider();
        }
    }
}
