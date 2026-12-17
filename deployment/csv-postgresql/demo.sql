-- Run each change independently in the source database, csv_source.
UPDATE public.customers SET balance = 21.00 WHERE id = 2;

-- Run this after showing the update to bring the demo back to its starting state.
UPDATE public.customers SET balance = 15.75 WHERE id = 2;

-- Compare these queries in their respective databases.
-- Source:      SELECT id, full_name AS customer_name, email, balance FROM public.customers ORDER BY id;
-- Destination: SELECT id, customer_name, email, balance FROM public.customers ORDER BY id;
