CREATE TABLE demo_restaurants (
 id UUID PRIMARY KEY, campus_id UUID NOT NULL, name VARCHAR(120) NOT NULL,
 provenance VARCHAR(24) NOT NULL CHECK (provenance='DEMO_DATA'), UNIQUE(campus_id,name)
);
CREATE TABLE demo_restaurant_items (
 id UUID PRIMARY KEY, restaurant_id UUID NOT NULL REFERENCES demo_restaurants(id), name VARCHAR(120) NOT NULL,
 price_inr NUMERIC(12,2) NOT NULL CHECK(price_inr>0), dietary_type VARCHAR(20) NOT NULL,
 UNIQUE(restaurant_id,name)
);
CREATE TABLE meal_feedback (
 user_id UUID NOT NULL, meal_id UUID NOT NULL REFERENCES menu_meals(id),
 signal VARCHAR(20) NOT NULL CHECK(signal IN ('LIKE','SKIP','NOT_INTERESTED')), meal_date DATE NOT NULL,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(user_id,meal_id,meal_date)
);
CREATE INDEX idx_meal_feedback_meal ON meal_feedback(meal_id);

CREATE TABLE group_orders (
 id UUID PRIMARY KEY, campus_id UUID NOT NULL, owner_id UUID NOT NULL,
 restaurant_id UUID NOT NULL REFERENCES demo_restaurants(id), name VARCHAR(120) NOT NULL, invite_code VARCHAR(12) NOT NULL UNIQUE,
 destination VARCHAR(160) NOT NULL, status VARCHAR(16) NOT NULL CHECK(status IN ('OPEN','CHECKED_OUT','CANCELLED')),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP, checked_out_at TIMESTAMP WITH TIME ZONE
);
CREATE TABLE group_members (
 group_id UUID NOT NULL REFERENCES group_orders(id), user_id UUID NOT NULL,
 PRIMARY KEY(group_id,user_id)
);
CREATE TABLE group_cart_items (
 group_id UUID NOT NULL, user_id UUID NOT NULL, item_id UUID NOT NULL REFERENCES demo_restaurant_items(id),
 quantity INTEGER NOT NULL CHECK(quantity BETWEEN 1 AND 20), unit_price_inr NUMERIC(12,2) NOT NULL CHECK(unit_price_inr>0),
 PRIMARY KEY(group_id,user_id,item_id), FOREIGN KEY(group_id,user_id) REFERENCES group_members(group_id,user_id)
);
CREATE TABLE food_transactions (
 id UUID PRIMARY KEY, user_id UUID NOT NULL, group_id UUID NOT NULL REFERENCES group_orders(id),
 amount_inr NUMERIC(12,2) NOT NULL CHECK(amount_inr>0), created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(user_id,group_id)
);
CREATE INDEX idx_food_transactions_user_date ON food_transactions(user_id,created_at);
CREATE TABLE monthly_food_budgets (
 user_id UUID NOT NULL, month_start DATE NOT NULL, amount_inr NUMERIC(12,2) NOT NULL CHECK(amount_inr>=0),
 PRIMARY KEY(user_id,month_start)
);
CREATE TABLE hostel_points (
 id UUID PRIMARY KEY, group_id UUID NOT NULL REFERENCES group_orders(id), user_id UUID NOT NULL,
 hostel_id UUID NOT NULL, points INTEGER NOT NULL CHECK(points>0),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(group_id,user_id)
);
CREATE INDEX idx_hostel_points_hostel ON hostel_points(hostel_id);
