CREATE TABLE IF NOT EXISTS public.customers (
    id INTEGER PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    balance NUMERIC(12,2) NOT NULL
);
