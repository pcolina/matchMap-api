ALTER TABLE user_account ADD COLUMN status varchar(10) NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE user_account ADD CONSTRAINT ck_user_account_status CHECK (status IN ('NEW', 'ACTIVE', 'INACTIVE'));
