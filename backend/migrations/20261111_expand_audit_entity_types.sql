BEGIN;

ALTER TABLE audit_logs
    DROP CONSTRAINT IF EXISTS audit_logs_entity_type_check;

ALTER TABLE audit_logs
    ADD CONSTRAINT audit_logs_entity_type_check
    CHECK (entity_type IN (
        'EMPLOYEE',
        'EMPLOYER_PROFILE',
        'PAYROLL_POLICY',
        'PAYROLL_RUN',
        'LEAVE_REQUEST'
    ));

COMMIT;
