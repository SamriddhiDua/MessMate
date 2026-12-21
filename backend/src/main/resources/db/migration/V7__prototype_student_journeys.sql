CREATE TABLE demo_restaurants (
 id UUID PRIMARY KEY, campus_id UUID NOT NULL REFERENCES campuses(id), name VARCHAR(120) NOT NULL,
 provenance VARCHAR(24) NOT NULL CHECK (provenance='DEMO_DATA'), UNIQUE(campus_id,name)
);
CREATE TABLE demo_restaurant_items (
 id UUID PRIMARY KEY, restaurant_id UUID NOT NULL REFERENCES demo_restaurants(id), name VARCHAR(120) NOT NULL,
 price_inr NUMERIC(12,2) NOT NULL CHECK(price_inr>0), dietary_type VARCHAR(20) NOT NULL,
 UNIQUE(restaurant_id,name)
);
INSERT INTO demo_restaurants VALUES ('00000000-0000-0000-0000-000000000201','00000000-0000-0000-0000-000000000001','Demo Campus Kitchen','DEMO_DATA');
INSERT INTO demo_restaurant_items VALUES
 ('00000000-0000-0000-0000-000000000211','00000000-0000-0000-0000-000000000201','Demo dal bowl',90.00,'VEGAN'),
 ('00000000-0000-0000-0000-000000000212','00000000-0000-0000-0000-000000000201','Demo paneer wrap',120.00,'VEGETARIAN'),
 ('00000000-0000-0000-0000-000000000213','00000000-0000-0000-0000-000000000201','Demo rice bowl',100.00,'VEGAN');

CREATE TABLE meal_feedback (
 user_id UUID NOT NULL REFERENCES users(id), meal_id UUID NOT NULL REFERENCES menu_meals(id),
 signal VARCHAR(20) NOT NULL CHECK(signal IN ('LIKE','SKIP','NOT_INTERESTED')),
 updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(user_id,meal_id)
);
CREATE INDEX idx_meal_feedback_meal ON meal_feedback(meal_id);

CREATE TABLE group_orders (
 id UUID PRIMARY KEY, campus_id UUID NOT NULL REFERENCES campuses(id), owner_id UUID NOT NULL REFERENCES users(id),
 restaurant_id UUID NOT NULL REFERENCES demo_restaurants(id), name VARCHAR(120) NOT NULL, invite_code VARCHAR(12) NOT NULL UNIQUE,
 destination VARCHAR(160) NOT NULL, status VARCHAR(16) NOT NULL CHECK(status IN ('OPEN','CHECKED_OUT','CANCELLED')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, checked_out_at TIMESTAMPTZ
);
CREATE TABLE group_members (
 group_id UUID NOT NULL REFERENCES group_orders(id), user_id UUID NOT NULL REFERENCES users(id),
 PRIMARY KEY(group_id,user_id)
);
CREATE TABLE group_cart_items (
 group_id UUID NOT NULL, user_id UUID NOT NULL, item_id UUID NOT NULL REFERENCES demo_restaurant_items(id),
 quantity INTEGER NOT NULL CHECK(quantity BETWEEN 1 AND 20), unit_price_inr NUMERIC(12,2) NOT NULL CHECK(unit_price_inr>0),
 PRIMARY KEY(group_id,user_id,item_id), FOREIGN KEY(group_id,user_id) REFERENCES group_members(group_id,user_id)
);
CREATE TABLE food_transactions (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id), group_id UUID NOT NULL REFERENCES group_orders(id),
 amount_inr NUMERIC(12,2) NOT NULL CHECK(amount_inr>0), created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(user_id,group_id)
);
CREATE INDEX idx_food_transactions_user_date ON food_transactions(user_id,created_at);
CREATE TABLE monthly_food_budgets (
 user_id UUID NOT NULL REFERENCES users(id), month_start DATE NOT NULL, amount_inr NUMERIC(12,2) NOT NULL CHECK(amount_inr>=0),
 PRIMARY KEY(user_id,month_start)
);
CREATE TABLE hostel_points (
 id UUID PRIMARY KEY, group_id UUID NOT NULL REFERENCES group_orders(id), user_id UUID NOT NULL REFERENCES users(id),
 hostel_id UUID NOT NULL REFERENCES hostels(id), points INTEGER NOT NULL CHECK(points>0),
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(group_id,user_id)
);
CREATE INDEX idx_hostel_points_hostel ON hostel_points(hostel_id);
