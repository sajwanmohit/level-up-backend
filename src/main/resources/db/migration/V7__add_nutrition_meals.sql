CREATE TABLE nutrition_meal (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    meal_date DATE NOT NULL,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_nutrition_meal_user_date ON nutrition_meal(user_id, meal_date, created_at);

CREATE TABLE nutrition_food_entry (
    id UUID PRIMARY KEY,
    meal_id UUID NOT NULL REFERENCES nutrition_meal(id) ON DELETE CASCADE,
    food_order INTEGER NOT NULL CHECK (food_order >= 0),
    name VARCHAR(160) NOT NULL,
    serving_size VARCHAR(80),
    calories NUMERIC(9,2) NOT NULL CHECK (calories >= 0),
    protein NUMERIC(9,2) NOT NULL CHECK (protein >= 0),
    carbohydrates NUMERIC(9,2) NOT NULL CHECK (carbohydrates >= 0),
    fat NUMERIC(9,2) NOT NULL CHECK (fat >= 0),
    fibre NUMERIC(9,2) NOT NULL CHECK (fibre >= 0),
    CONSTRAINT uk_nutrition_food_order UNIQUE (meal_id, food_order)
);
CREATE INDEX idx_nutrition_food_meal ON nutrition_food_entry(meal_id, food_order);
