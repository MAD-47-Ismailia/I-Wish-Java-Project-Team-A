-- Run once against an existing database whose Contributions table has this column.
-- Dropping the column preserves contribution rows and all other table columns/constraints.
ALTER TABLE Contributions
    DROP COLUMN contributed_at;
