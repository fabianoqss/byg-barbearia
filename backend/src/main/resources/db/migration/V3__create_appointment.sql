CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE appointment (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    barber_id BIGINT NOT NULL,
    offering_id BIGINT NOT NULL,
    offering_name VARCHAR(60) NOT NULL,
    price NUMERIC(8, 2) NOT NULL,
    start_at TIMESTAMP WITH TIME ZONE NOT NULL,
    end_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT fk_appointment_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_appointment_barber FOREIGN KEY (barber_id) REFERENCES barber (id),
    CONSTRAINT fk_appointment_offering FOREIGN KEY (offering_id) REFERENCES offering (id),
    CONSTRAINT ck_appointment_period CHECK (end_at > start_at),
    CONSTRAINT ck_appointment_price CHECK (price >= 0),
    CONSTRAINT ck_appointment_status CHECK (status IN ('SCHEDULED', 'CANCELLED')),
    CONSTRAINT ck_appointment_cancelled_at CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL)),
    CONSTRAINT ck_appointment_cancelled_after_created CHECK (cancelled_at >= created_at),
    CONSTRAINT ex_appointment_barber_overlap EXCLUDE USING gist (
        barber_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status = 'SCHEDULED'),
    CONSTRAINT ex_appointment_customer_overlap EXCLUDE USING gist (
        customer_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status = 'SCHEDULED')
);

CREATE INDEX ix_appointment_customer_start ON appointment (customer_id, start_at);
CREATE INDEX ix_appointment_barber_start ON appointment (barber_id, start_at);
CREATE INDEX ix_appointment_offering ON appointment (offering_id);
