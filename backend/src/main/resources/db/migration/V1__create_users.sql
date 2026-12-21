CREATE TABLE users (
  id UUID PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(320) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  hostel_name VARCHAR(160) NOT NULL,
  room_number VARCHAR(40),
  role VARCHAR(32) NOT NULL DEFAULT 'STUDENT',
  account_status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email),
  CONSTRAINT ck_users_email_normalized CHECK (email = lower(trim(email))),
  CONSTRAINT ck_users_role CHECK (role IN ('STUDENT','RESTAURANT_PARTNER','ADMIN')),
  CONSTRAINT ck_users_status CHECK (account_status IN ('ACTIVE','DISABLED'))
);
CREATE INDEX idx_users_status ON users(account_status);
