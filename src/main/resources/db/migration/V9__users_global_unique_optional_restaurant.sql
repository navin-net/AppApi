-- Customers who register themselves do not belong to a restaurant, so restaurant_id becomes optional.
-- V7 removed this column, so restore it as nullable for schemas that already applied V7.
ALTER TABLE sma_users
    ADD COLUMN IF NOT EXISTS restaurant_id BIGINT REFERENCES sma_restaurants(id);

ALTER TABLE sma_users ALTER COLUMN restaurant_id DROP NOT NULL;

-- Login looks users up globally, so username/email must be unique globally (case-insensitive),
-- not only per restaurant.
ALTER TABLE sma_users DROP CONSTRAINT IF EXISTS uq_users_restaurant_username;
ALTER TABLE sma_users DROP CONSTRAINT IF EXISTS uq_users_restaurant_email;

CREATE UNIQUE INDEX uq_users_username_ci ON sma_users (lower(username));
CREATE UNIQUE INDEX uq_users_email_ci    ON sma_users (lower(email)) WHERE email IS NOT NULL;
