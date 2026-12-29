package dev.labs.idempotency.service;

import dev.labs.idempotency.client.PaymentProvider;
import dev.labs.idempotency.model.Payment;
import dev.labs.idempotency.model.PaymentStatus;
import dev.labs.idempotency.repository.PaymentRepository;
import org.springframework.stereotype.Service;

@Service
public class CheckThenCharge {

    private final PaymentRepository payments;
    private final PaymentProvider provider;

    public CheckThenCharge(PaymentRepository payments, PaymentProvider provider) {
        this.payments = payments;
        this.provider = provider;
    }

    public void pay(String key, long amountCents) {
        if (payments.existsById(key)) {
            return;
        }
        provider.charge(key, amountCents);
        payments.save(new Payment(key, amountCents, PaymentStatus.PAID));
    }
}
