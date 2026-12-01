CREATE TABLE customer (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(11) NOT NULL,
    password VARCHAR(100) NOT NULL,
    CONSTRAINT uk_customer_phone UNIQUE (phone),
    CONSTRAINT ck_customer_phone CHECK (phone ~ '^[0-9]{10,11}$')
);

CREATE UNIQUE INDEX ux_customer_email_lower ON customer (lower(email));

CREATE TABLE barber (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(11) NOT NULL,
    password VARCHAR(100) NOT NULL,
    cpf VARCHAR(11) NOT NULL,
    birth_date DATE NOT NULL,
    CONSTRAINT uk_barber_phone UNIQUE (phone),
    CONSTRAINT uk_barber_cpf UNIQUE (cpf),
    CONSTRAINT ck_barber_phone CHECK (phone ~ '^[0-9]{10,11}$'),
    CONSTRAINT ck_barber_cpf CHECK (cpf ~ '^[0-9]{11}$')
);

CREATE UNIQUE INDEX ux_barber_email_lower ON barber (lower(email));
