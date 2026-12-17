CREATE TABLE public.customers (
    id INTEGER PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    balance NUMERIC(12,2) NOT NULL
);

CREATE PUBLICATION csv_customers_publication FOR TABLE public.customers;
