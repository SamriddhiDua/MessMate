CREATE TABLE campuses (
 id UUID PRIMARY KEY,
 name VARCHAR(180) NOT NULL UNIQUE,
 address VARCHAR(320) NOT NULL,
 provenance VARCHAR(40) NOT NULL CHECK (provenance IN ('VERIFIED_PUBLIC_INFORMATION','USER_PROVIDED_INFORMATION','SIMULATED_DEMO_DATA')),
 source_description VARCHAR(500) NOT NULL,
 verified_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE hostels (
 id UUID PRIMARY KEY,
 campus_id UUID NOT NULL REFERENCES campuses(id),
 name VARCHAR(160) NOT NULL,
 category VARCHAR(16) NOT NULL CHECK (category IN ('BOYS','GIRLS','COED','OTHER')),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 provenance VARCHAR(40) NOT NULL CHECK (provenance IN ('VERIFIED_PUBLIC_INFORMATION','USER_PROVIDED_INFORMATION','SIMULATED_DEMO_DATA')),
 source_description VARCHAR(500) NOT NULL,
 verified_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT uq_hostel_campus_name UNIQUE(campus_id,name)
);
CREATE INDEX idx_hostels_campus_active ON hostels(campus_id,active);
CREATE TABLE dietary_preferences (
 code VARCHAR(32) PRIMARY KEY,
 label VARCHAR(80) NOT NULL UNIQUE,
 active BOOLEAN NOT NULL DEFAULT TRUE
);
INSERT INTO dietary_preferences(code,label) VALUES ('VEGETARIAN','Vegetarian'),('VEGAN','Vegan'),('EGGETARIAN','Eggetarian'),('OTHER','Other');
INSERT INTO campuses(id,name,address,provenance,source_description) VALUES ('00000000-0000-0000-0000-000000000001','CGC Landran','Sector 112, Landran, Mohali, Punjab 140307, India','USER_PROVIDED_INFORMATION','Campus name and address supplied in the MessMate project brief; not independently verified.');
ALTER TABLE users ADD COLUMN campus_id UUID REFERENCES campuses(id);
ALTER TABLE users ADD COLUMN hostel_id UUID REFERENCES hostels(id);
ALTER TABLE users ADD COLUMN monthly_food_budget_inr NUMERIC(12,2);
ALTER TABLE users ADD COLUMN dietary_preference VARCHAR(32) REFERENCES dietary_preferences(code);
ALTER TABLE users ADD COLUMN meal_notifications_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD CONSTRAINT ck_users_monthly_budget CHECK (monthly_food_budget_inr IS NULL OR monthly_food_budget_inr >= 0);
CREATE INDEX idx_users_campus_hostel ON users(campus_id,hostel_id);
CREATE TABLE student_food_preferences (
 id UUID PRIMARY KEY,
 user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 preference_kind VARCHAR(8) NOT NULL CHECK (preference_kind IN ('LIKE','DISLIKE')),
 food_name VARCHAR(120) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT uq_student_food_preference UNIQUE(user_id,preference_kind,food_name)
);
CREATE INDEX idx_student_food_preferences_user ON student_food_preferences(user_id,preference_kind);
