BEGIN;

CREATE TEMP TABLE csv_customers_stage (
    row_number BIGINT GENERATED ALWAYS AS IDENTITY,
    id INTEGER NOT NULL,
    full_name TEXT NOT NULL,
    email TEXT NOT NULL,
    balance NUMERIC(12,2) NOT NULL
) ON COMMIT DROP;

COPY csv_customers_stage (id, full_name, email, balance)
FROM '/imports/customers.csv' WITH (FORMAT csv, HEADER true);

SELECT COUNT(*) AS csv_rows,
       COUNT(DISTINCT id) AS unique_ids,
       COUNT(*) - COUNT(DISTINCT id) AS duplicate_rows
FROM csv_customers_stage;

-- The last CSV row for an ID wins. Identical re-imports skip updates.
INSERT INTO public.customers AS existing (id, full_name, email, balance)
SELECT DISTINCT ON (id) id, btrim(full_name), lower(btrim(email)), balance
FROM csv_customers_stage
ORDER BY id, row_number DESC
ON CONFLICT (id) DO UPDATE
SET full_name = EXCLUDED.full_name,
    email = EXCLUDED.email,
    balance = EXCLUDED.balance
WHERE (existing.full_name, existing.email, existing.balance)
   IS DISTINCT FROM (EXCLUDED.full_name, EXCLUDED.email, EXCLUDED.balance);

COMMIT;

SELECT id, full_name, email, balance FROM public.customers ORDER BY id;
