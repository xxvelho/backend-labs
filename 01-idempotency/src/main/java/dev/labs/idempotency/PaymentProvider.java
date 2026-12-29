package dev.labs.idempotency;

public interface PaymentProvider {

    void charge(String key, long amountCents);
}
