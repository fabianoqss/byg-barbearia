CREATE TABLE offering (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    duration_minutes INTEGER NOT NULL,
    price NUMERIC(8, 2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_offering_duration CHECK (duration_minutes BETWEEN 5 AND 480),
    CONSTRAINT ck_offering_price CHECK (price >= 0)
);

CREATE UNIQUE INDEX ux_offering_name_lower ON offering (lower(name));
