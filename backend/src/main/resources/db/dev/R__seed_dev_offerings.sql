INSERT INTO offering (name, duration_minutes, price, active) VALUES
    ('Cabelo', 30, 40.00, TRUE),
    ('Barba', 30, 40.00, TRUE),
    ('Cabelo + Barba', 60, 80.00, TRUE)
ON CONFLICT ((lower(name))) DO UPDATE
    SET duration_minutes = EXCLUDED.duration_minutes,
        price = EXCLUDED.price,
        active = EXCLUDED.active;
