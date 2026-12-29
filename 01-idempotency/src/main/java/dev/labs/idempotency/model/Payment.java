package dev.labs.idempotency.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

@Entity
public class Payment {

    @Id
    private String idempotencyKey;
    private long amountCents;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    protected Payment() {
    }

    public Payment(String idempotencyKey, long amountCents, PaymentStatus status) {
        this.idempotencyKey = idempotencyKey;
        this.amountCents = amountCents;
        this.status = status;
    }

    public PaymentStatus getStatus() {
        return status;
    }
}
