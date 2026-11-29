CREATE TABLE item_note_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    note_id UUID NOT NULL,
    request_id UUID NOT NULL,
    author_id UUID REFERENCES users(id),
    action VARCHAR(20) NOT NULL
        CHECK (action IN ('CREATE', 'UPDATE', 'DELETE')),
    text VARCHAR(1000) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX ix_note_history_note
    ON item_note_history(note_id, created_at DESC);

CREATE INDEX ix_note_history_request
    ON item_note_history(request_id, created_at DESC);