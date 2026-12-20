DROP TABLE IF EXISTS audit_logs CASCADE;

DELETE FROM role_permissions WHERE permission_code = 'AUDIT_LOG_VIEW';
DELETE FROM permissions WHERE code = 'AUDIT_LOG_VIEW';
