-- Run each numbered section separately in the Oracle FREEPDB1 console as ORACLE.
-- After each commit run the PostgreSQL query at the bottom and check the result.

-- 1. Confirm that the demo ID is free and compare the starting rows.
SELECT id, full_name, balance FROM oracle.customers ORDER BY id;

-- 2. Insert. PostgreSQL should show 900001, CDC Demo, 25.50.
INSERT INTO oracle.customers (id, full_name, balance)
VALUES (900001, 'CDC Demo', 25.50);
COMMIT;

-- 3. Update. PostgreSQL should show 900001, CDC Demo Updated, 42.75.
UPDATE oracle.customers
SET full_name = 'CDC Demo Updated', balance = 42.75
WHERE id = 900001 AND full_name = 'CDC Demo';
COMMIT;

-- 4. Delete. PostgreSQL should have no row with ID 900001.
DELETE FROM oracle.customers
WHERE id = 900001 AND full_name = 'CDC Demo Updated';
COMMIT;

-- 5. Rerun the Oracle query in step 1 and compare it to this PostgreSQL query.
SELECT id, full_name, balance FROM public.customers ORDER BY id;
