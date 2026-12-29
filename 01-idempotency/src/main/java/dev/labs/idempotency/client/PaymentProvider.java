package dev.labs.idempotency.client;

public interface PaymentProvider {

    void charge(String key, long amountCents);
}
