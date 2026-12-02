INSERT INTO offering (name, duration_minutes, price, active) VALUES
    ('Cabelo', 30, 40.00, TRUE),
    ('Barba', 30, 30.00, TRUE),
    ('Cabelo + Barba', 60, 65.00, TRUE)
ON CONFLICT DO NOTHING;
