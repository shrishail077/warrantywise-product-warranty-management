-- Align claim and repair status constraints with the WarrantyWise lifecycle:
-- SUBMITTED, APPROVED, REJECTED, ASSIGNED, IN_REPAIR, REPAIRED, CLOSED

ALTER TABLE warranty_claims DROP CONSTRAINT IF EXISTS chk_claims_status;
UPDATE warranty_claims SET status = 'CLOSED' WHERE status = 'COMPLETED';
UPDATE warranty_claims SET status = 'SUBMITTED' WHERE status = 'UNDER_REVIEW';
ALTER TABLE warranty_claims ADD CONSTRAINT chk_claims_status CHECK (status IN (
    'SUBMITTED', 'APPROVED', 'REJECTED', 'ASSIGNED', 'IN_REPAIR', 'REPAIRED', 'CLOSED'
));

ALTER TABLE repair_assignments DROP CONSTRAINT IF EXISTS chk_repairs_status;
UPDATE repair_assignments SET status = 'CLOSED' WHERE status = 'COMPLETED';
ALTER TABLE repair_assignments ADD CONSTRAINT chk_repairs_status CHECK (status IN (
    'ASSIGNED', 'IN_REPAIR', 'REPAIRED', 'CLOSED'
));
