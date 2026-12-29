create table payment (
    idempotency_key varchar(64) primary key,
    amount_cents    bigint      not null check (amount_cents > 0),
    status          varchar(16) not null
);
