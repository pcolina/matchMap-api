CREATE TABLE password_reset_token (
  id uuid PRIMARY KEY,
  account_id uuid NOT NULL REFERENCES user_account (id),
  token_hash varchar(64) NOT NULL UNIQUE,
  created_at timestamp with time zone NOT NULL,
  expires_at timestamp with time zone NOT NULL,
  used_at timestamp with time zone
);
