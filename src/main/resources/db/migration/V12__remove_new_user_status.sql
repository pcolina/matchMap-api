UPDATE user_account SET status = 'ACTIVE' WHERE status = 'NEW';
ALTER TABLE user_account DROP CONSTRAINT ck_user_account_status;
ALTER TABLE user_account ADD CONSTRAINT ck_user_account_status CHECK (status IN ('ACTIVE', 'INACTIVE'));
