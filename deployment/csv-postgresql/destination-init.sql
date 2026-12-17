CREATE TABLE public.customers (
    id INTEGER PRIMARY KEY,
    customer_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    balance NUMERIC(12,2) NOT NULL
);
