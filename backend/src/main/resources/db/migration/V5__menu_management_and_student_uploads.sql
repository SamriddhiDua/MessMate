CREATE TABLE dietary_tags (
    code VARCHAR(40) PRIMARY KEY,
    label VARCHAR(100) NOT NULL UNIQUE
);
INSERT INTO dietary_tags(code, label) VALUES
    ('VEGETARIAN', 'Vegetarian'),
    ('VEGAN', 'Vegan'),
    ('CONTAINS_DAIRY', 'Contains dairy'),
    ('CONTAINS_GLUTEN', 'Contains gluten'),
    ('CONTAINS_NUTS', 'Contains nuts');

CREATE TABLE weekly_menus (
    id UUID PRIMARY KEY,
    campus_id UUID NOT NULL REFERENCES campuses(id),
    hostel_id UUID REFERENCES hostels(id),
    week_start DATE NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    provenance VARCHAR(40) NOT NULL CHECK (provenance IN ('VERIFIED_PUBLIC_INFORMATION','USER_PROVIDED','ADMIN_ENTERED','STUDENT_UPLOAD','DEMO_DATA')),
    source_description VARCHAR(500) NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_weekly_menu_version ON weekly_menus(campus_id, COALESCE(hostel_id, '00000000-0000-0000-0000-000000000000'::uuid), week_start, version);
CREATE INDEX idx_weekly_menus_current ON weekly_menus(campus_id, hostel_id, status, week_start DESC);

CREATE TABLE menu_meals (
    id UUID PRIMARY KEY,
    weekly_menu_id UUID NOT NULL REFERENCES weekly_menus(id) ON DELETE CASCADE,
    day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    meal_type VARCHAR(20) NOT NULL CHECK (meal_type IN ('BREAKFAST','LUNCH','EVENING_SNACKS','DINNER')),
    starts_at TIME,
    ends_at TIME,
    CONSTRAINT uq_menu_meal UNIQUE(weekly_menu_id, day_of_week, meal_type),
    CONSTRAINT ck_menu_meal_time CHECK (starts_at IS NULL OR ends_at IS NULL OR ends_at > starts_at)
);
CREATE TABLE menu_items (
    id UUID PRIMARY KEY,
    meal_id UUID NOT NULL REFERENCES menu_meals(id) ON DELETE CASCADE,
    name VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    sort_order INTEGER NOT NULL DEFAULT 0 CHECK (sort_order >= 0)
);
CREATE INDEX idx_menu_items_meal_order ON menu_items(meal_id, sort_order);
CREATE TABLE menu_item_dietary_tags (
    menu_item_id UUID NOT NULL REFERENCES menu_items(id) ON DELETE CASCADE,
    dietary_tag_code VARCHAR(40) NOT NULL REFERENCES dietary_tags(code),
    PRIMARY KEY(menu_item_id, dietary_tag_code)
);

CREATE TABLE menu_uploads (
    id UUID PRIMARY KEY,
    uploader_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    campus_id UUID NOT NULL REFERENCES campuses(id),
    original_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(80) NOT NULL UNIQUE,
    content_type VARCHAR(80) NOT NULL CHECK (content_type IN ('application/pdf','image/jpeg','image/png')),
    file_size_bytes BIGINT NOT NULL CHECK (file_size_bytes > 0),
    source_classification VARCHAR(24) NOT NULL DEFAULT 'STUDENT_UPLOAD' CHECK (source_classification = 'STUDENT_UPLOAD'),
    processing_status VARCHAR(16) NOT NULL CHECK (processing_status IN ('PROCESSING','READY','FAILED','CONFIRMED','CANCELLED')),
    error_details VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_menu_uploads_owner_created ON menu_uploads(uploader_id, created_at DESC);
CREATE TABLE menu_extraction_results (
    upload_id UUID PRIMARY KEY REFERENCES menu_uploads(id) ON DELETE CASCADE,
    extracted_text TEXT NOT NULL,
    extraction_provider VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('SUCCEEDED','FAILED')),
    error_details VARCHAR(500),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE menu_extraction_entries (
    id UUID PRIMARY KEY,
    upload_id UUID NOT NULL REFERENCES menu_uploads(id) ON DELETE CASCADE,
    day_of_week SMALLINT CHECK (day_of_week BETWEEN 1 AND 7),
    menu_date DATE,
    meal_type VARCHAR(20) CHECK (meal_type IN ('BREAKFAST','LUNCH','EVENING_SNACKS','DINNER')),
    starts_at TIME,
    ends_at TIME,
    item_name VARCHAR(160) NOT NULL,
    uncertain BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0 CHECK (sort_order >= 0)
);
CREATE INDEX idx_menu_extraction_entries_upload ON menu_extraction_entries(upload_id, sort_order);
CREATE TABLE menu_extraction_entry_tags (
    entry_id UUID NOT NULL REFERENCES menu_extraction_entries(id) ON DELETE CASCADE,
    dietary_tag_code VARCHAR(40) NOT NULL REFERENCES dietary_tags(code),
    PRIMARY KEY(entry_id, dietary_tag_code)
);

-- Illustrative placeholders only. No official CGC menu was supplied.
INSERT INTO weekly_menus(id,campus_id,week_start,version,status,provenance,source_description,published_at)
VALUES ('00000000-0000-0000-0000-000000000005','00000000-0000-0000-0000-000000000001',
        date_trunc('week',CURRENT_DATE)::date,1,'PUBLISHED','DEMO_DATA',
        'Illustrative placeholders only. This is not an official CGC Landran menu.',CURRENT_TIMESTAMP);
INSERT INTO menu_meals(id,weekly_menu_id,day_of_week,meal_type)
SELECT md5('messmate-demo-meal-' || d || '-' || m)::uuid,
       '00000000-0000-0000-0000-000000000005',d,m
FROM generate_series(1,7) d CROSS JOIN (VALUES ('BREAKFAST'),('LUNCH'),('EVENING_SNACKS'),('DINNER')) AS meals(m);
INSERT INTO menu_items(id,meal_id,name,description,sort_order)
SELECT md5('messmate-demo-item-' || d || '-' || m)::uuid,
       md5('messmate-demo-meal-' || d || '-' || m)::uuid,
       'Demo ' || lower(replace(m,'_',' ')) || ' item','Illustrative placeholder',0
FROM generate_series(1,7) d CROSS JOIN (VALUES ('BREAKFAST'),('LUNCH'),('EVENING_SNACKS'),('DINNER')) AS meals(m);
