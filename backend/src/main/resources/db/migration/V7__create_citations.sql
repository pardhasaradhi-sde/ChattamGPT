CREATE TABLE citations (
    id            BIGSERIAL PRIMARY KEY,
    message_id    BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    document_id   BIGINT NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    page_number   INT,
    section_title VARCHAR(500),
    quoted_text   TEXT
);

CREATE INDEX idx_citations_message_id ON citations(message_id);
