CREATE TABLE event_publication (
    id UUID PRIMARY KEY,
    publication_date TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    listener_id TEXT NOT NULL,
    serialized_event TEXT NOT NULL,
    event_type TEXT NOT NULL,
    completion_date TIMESTAMP(6) WITH TIME ZONE,
    last_resubmission_date TIMESTAMP(6) WITH TIME ZONE,
    completion_attempts INTEGER NOT NULL,
    status VARCHAR(20) CHECK (status IN ('PUBLISHED', 'PROCESSING', 'COMPLETED', 'FAILED', 'RESUBMITTED', 'ABANDONED'))
);

CREATE INDEX ix_event_publication_serialized_event_hash ON event_publication USING hash (serialized_event);
CREATE INDEX ix_event_publication_completion_date ON event_publication (completion_date);
