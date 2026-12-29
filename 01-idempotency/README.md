# 01: Charging only once

**Question:** 50 identical payment requests arrive at the same time. How many times is the customer charged?

| Strategy | Order of steps | Charges per round | Failed requests |
|---|---|---|---|
| `CheckThenCharge` | look for the payment, charge, save | 41 to 50, almost always 50 | 102 to 144 of 1,000 |
| `ClaimThenCharge` | insert the key, charge, mark as paid | 1 | 0 |

20 rounds of 50 requests per strategy, 7 runs on one machine. Five runs had 50 charges in every round. In the other two, the lowest round had 41 and 49. The provider is a fake that takes 100 ms per charge.

## Why it happens

In `CheckThenCharge`, all requests look for the payment before the first one saves it, so all of them charge. Sometimes a few arrive late enough to find it. The table still ends with **one row** per key, because the key is the primary key. The database looks right while the customer was charged up to 50 times.

Most duplicate charges are also silent. `save()` looks for the row before writing, so requests that arrive after the first commit find it and update it without an error. Only the ones that try to insert at the same moment fail with a duplicate key.

`ClaimThenCharge` runs `INSERT ... ON CONFLICT DO NOTHING` first. PostgreSQL lets a single request create the row, and only that one calls the provider.

## Run

```bash
cd 01-idempotency
./mvnw test
```

Look for the lines starting with `RESULT`.

## What this lab does not solve

- If the application crashes after the claim, the payment stays in `PROCESSING`. A real system needs a recovery job, and should send the same key to the provider so a retry is safe.
- The losing requests just return. A real API should tell the client that the payment is in progress or return the saved result.
- A real API should also reject the same key sent with a different amount.
