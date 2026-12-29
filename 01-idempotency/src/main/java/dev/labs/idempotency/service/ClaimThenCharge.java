package dev.labs.idempotency.service;

import dev.labs.idempotency.client.PaymentProvider;
import dev.labs.idempotency.repository.PaymentRepository;
import org.springframework.stereotype.Service;

@Service
public class ClaimThenCharge {

    private final PaymentRepository payments;
    private final PaymentProvider provider;

    public ClaimThenCharge(PaymentRepository payments, PaymentProvider provider) {
        this.payments = payments;
        this.provider = provider;
    }

    public void pay(String key, long amountCents) {
        if (payments.claim(key, amountCents) == 0) {
            return;
        }
        provider.charge(key, amountCents);
        payments.markPaid(key);
    }
}
