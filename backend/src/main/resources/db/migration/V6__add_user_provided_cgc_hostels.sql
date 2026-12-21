-- The supplied hostel names do not include categories.
ALTER TABLE hostels DROP CONSTRAINT hostels_category_check;
ALTER TABLE hostels ADD CONSTRAINT hostels_category_check
    CHECK (category IN ('BOYS','GIRLS','COED','OTHER','UNKNOWN'));

INSERT INTO hostels (id, campus_id, name, category, active, provenance, source_description)
SELECT seed.id::uuid, campus.id, seed.name, 'UNKNOWN', TRUE,
       'USER_PROVIDED_INFORMATION', 'Hostel name supplied by the user; category not provided.'
FROM campuses campus
CROSS JOIN (VALUES
    ('00000000-0000-0000-0000-000000000101', 'Kalpana Hostel'),
    ('00000000-0000-0000-0000-000000000102', 'Sukhdev Hostel'),
    ('00000000-0000-0000-0000-000000000103', 'Sukhmani Hostel'),
    ('00000000-0000-0000-0000-000000000104', 'Sukhsagar Hostel'),
    ('00000000-0000-0000-0000-000000000105', 'Basera Hostel')
) AS seed(id, name)
WHERE campus.id = '00000000-0000-0000-0000-000000000001'::uuid
ON CONFLICT (campus_id, name) DO NOTHING;
