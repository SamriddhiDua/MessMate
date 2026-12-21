-- Recurring campus-wide template. Printed dates and hostel category do not restrict visibility.
ALTER TABLE weekly_menus ADD COLUMN recurring BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE weekly_menus ADD COLUMN menu_name VARCHAR(160);
ALTER TABLE weekly_menus ALTER COLUMN week_start DROP NOT NULL;
ALTER TABLE weekly_menus ADD CONSTRAINT ck_weekly_menu_recurrence CHECK (
    (recurring AND week_start IS NULL AND menu_name IS NOT NULL AND length(trim(menu_name)) > 0)
    OR (NOT recurring AND week_start IS NOT NULL)
);
ALTER TABLE weekly_menus DROP CONSTRAINT weekly_menus_provenance_check;
ALTER TABLE weekly_menus ADD CONSTRAINT weekly_menus_provenance_check CHECK (
    provenance IN ('VERIFIED_PUBLIC_INFORMATION','USER_PROVIDED','USER_PROVIDED_INFORMATION','ADMIN_ENTERED','STUDENT_UPLOAD','DEMO_DATA')
);
CREATE UNIQUE INDEX uq_recurring_menu_version ON weekly_menus
    (campus_id, COALESCE(hostel_id, '00000000-0000-0000-0000-000000000000'::uuid), version) WHERE recurring;
CREATE UNIQUE INDEX uq_recurring_menu_published ON weekly_menus
    (campus_id, COALESCE(hostel_id, '00000000-0000-0000-0000-000000000000'::uuid)) WHERE recurring AND status='PUBLISHED';

-- A recurring meal has a distinct feedback occurrence each week.
ALTER TABLE meal_feedback ADD COLUMN meal_date DATE;
UPDATE meal_feedback f SET meal_date = wm.week_start + (mm.day_of_week - 1)
FROM menu_meals mm JOIN weekly_menus wm ON wm.id=mm.weekly_menu_id WHERE f.meal_id=mm.id;
ALTER TABLE meal_feedback ALTER COLUMN meal_date SET NOT NULL;
ALTER TABLE meal_feedback DROP CONSTRAINT meal_feedback_pkey;
ALTER TABLE meal_feedback ADD PRIMARY KEY(user_id,meal_id,meal_date);
CREATE INDEX idx_meal_feedback_occurrence ON meal_feedback(meal_id,meal_date);

INSERT INTO weekly_menus(id,campus_id,hostel_id,week_start,version,status,provenance,source_description,recurring,menu_name,published_at)
VALUES ('00000000-0000-0000-0000-000000000008','00000000-0000-0000-0000-000000000001',NULL,NULL,1,'PUBLISHED',
        'USER_PROVIDED_INFORMATION','Recurring weekly menu based on the user-provided CGC Landran menu. Printed category: Girls Hostel; shared campus-wide by request.',
        TRUE,'CGC Landran — Regular Weekly Mess Menu',CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

INSERT INTO menu_meals(id,weekly_menu_id,day_of_week,meal_type)
SELECT md5('messmate-cgc-regular-meal-' || d || '-' || m)::uuid,
       '00000000-0000-0000-0000-000000000008'::uuid,d,m
FROM generate_series(1,7) d CROSS JOIN (VALUES ('BREAKFAST'),('LUNCH'),('EVENING_SNACKS'),('DINNER')) t(m)
ON CONFLICT (id) DO NOTHING;

WITH schedule(day_num,meal,items) AS (VALUES
    (1, 'BREAKFAST', ARRAY['Aloo Paratha', 'Curd/Butter', 'Pickle', 'Tea/Milk']),
    (1, 'LUNCH', ARRAY['Green Salad', 'Dal Makhni', 'Matar Nimona', 'Steamed Rice', 'Chapati', 'Onion Raita', 'Pickle']),
    (1, 'EVENING_SNACKS', ARRAY['Tea']),
    (1, 'DINNER', ARRAY['Green Salad', 'Moong Sabut Dal', 'Baingan Aloo', 'Jeera Rice', 'Chapati', 'Pickle', 'Dessert']),
    (2, 'BREAKFAST', ARRAY['Besan Chilla', 'Green Chutney', 'Bread/Butter/Jam', 'Cornflakes With Milk']),
    (2, 'LUNCH', ARRAY['Green Salad', 'Arhar Dal Tadka', 'Mix Veg.', 'Veg. Pulao', 'Chapati', 'Mix Veg. Raita', 'Pickle']),
    (2, 'EVENING_SNACKS', ARRAY['Tea']),
    (2, 'DINNER', ARRAY['Green Salad', 'Channa Masala', 'Saag Paita', 'Jeera Pulao', 'Chapati', 'Pickle', 'Dessert']),
    (3, 'BREAKFAST', ARRAY['Paneer Payaz Parantha', 'Curd/Butter', 'Pickle', 'Tea/Milk']),
    (3, 'LUNCH', ARRAY['Green Salad', 'Rajma Masala', 'Aloo Capsicum', 'Peas Pulao', 'Chapati', 'Jeera Raita', 'Pickle']),
    (3, 'EVENING_SNACKS', ARRAY['Tea']),
    (3, 'DINNER', ARRAY['Green Salad', 'Egg Curry', 'Kadai Paneer', 'Plain Rice', 'Chapati', 'Pickle', 'Dessert']),
    (4, 'BREAKFAST', ARRAY['Gobhi Parantha', 'Curd/Butter', 'Pickle', 'Cornflakes With Milk']),
    (4, 'LUNCH', ARRAY['Green Salad', 'Kadhi Pakoda', 'Aloo Matar', 'Plain Rice', 'Chapati', 'Papad', 'Pickle']),
    (4, 'EVENING_SNACKS', ARRAY['Tea']),
    (4, 'DINNER', ARRAY['Green Salad', 'Channa Dal Tadka', 'Mix Veg.', 'Peas Pulao', 'Chapati', 'Pickle', 'Dessert']),
    (5, 'BREAKFAST', ARRAY['Ajwaini Poori', 'Aloo Bhaji', 'Pickle', 'Tea/Milk']),
    (5, 'LUNCH', ARRAY['Green Salad', 'Black Channa', 'Gajar Methi Matar', 'Plain Rice', 'Chapati', 'Boondi Raita', 'Pickle']),
    (5, 'EVENING_SNACKS', ARRAY['Tea']),
    (5, 'DINNER', ARRAY['Green Salad', 'Kashmiri Rajma', 'Ghiya Channa', 'Plain Rice', 'Chapati', 'Pickle', 'Dessert']),
    (6, 'BREAKFAST', ARRAY['Poha', 'Banana', 'Bread/Butter/Jam', 'Cornflakes With Milk']),
    (6, 'LUNCH', ARRAY['Green Salad', 'Mix Dal Tadka', 'Gatta Curry', 'Veg. Pulao', 'Chapati', 'Masala Chhach', 'Pickle']),
    (6, 'EVENING_SNACKS', ARRAY['Tea']),
    (6, 'DINNER', ARRAY['Green Salad', 'Dal Makhni', 'Veg. Raita', 'Veg. Biryani', 'Chapati', 'Papad', 'Dessert']),
    (7, 'BREAKFAST', ARRAY['Veg. Toast', 'French Toast', 'Gud Daliya', 'Tea/Milk']),
    (7, 'LUNCH', ARRAY['Green Salad', 'Pindi Cholley', 'Jeera Aloo', 'Veg. Pulao', 'Bhature', 'Tadka Raita', 'Pickle']),
    (7, 'EVENING_SNACKS', ARRAY['Tea']),
    (7, 'DINNER', ARRAY['Green Salad', 'Dhaba Dal', 'Jamikand Matar', 'Veg. Pulao', 'Chapati', 'Pickle', 'Dessert'])
)
INSERT INTO menu_items(id,meal_id,name,sort_order)
SELECT md5('messmate-cgc-regular-item-' || s.day_num || '-' || s.meal || '-' || i.ordinality)::uuid,
       md5('messmate-cgc-regular-meal-' || s.day_num || '-' || s.meal)::uuid,
       i.name,i.ordinality-1
FROM schedule s CROSS JOIN LATERAL unnest(s.items) WITH ORDINALITY AS i(name,ordinality)
ON CONFLICT (id) DO NOTHING;

