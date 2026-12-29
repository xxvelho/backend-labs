package dev.labs.idempotency.repository;

import dev.labs.idempotency.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    @Transactional
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into payment (idempotency_key, amount_cents, status)
            values (:key, :amountCents, 'PROCESSING')
            on conflict (idempotency_key) do nothing
            """)
    int claim(String key, long amountCents);

    @Transactional
    @Modifying
    @Query("update Payment p set p.status = PAID where p.idempotencyKey = :key")
    void markPaid(String key);
}
