package dev.labs.idempotency;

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
