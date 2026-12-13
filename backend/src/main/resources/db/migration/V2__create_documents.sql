CREATE TABLE documents (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_name  VARCHAR(500) NOT NULL,
    file_type  VARCHAR(50)  NOT NULL,
    file_path  VARCHAR(1000) NOT NULL,
    status     VARCHAR(50)  NOT NULL DEFAULT 'UPLOADED',
    file_size  BIGINT,
    page_count INT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_documents_user_id ON documents(user_id);
CREATE INDEX idx_documents_status  ON documents(status);
