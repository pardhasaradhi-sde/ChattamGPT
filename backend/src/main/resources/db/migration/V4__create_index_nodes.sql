CREATE TABLE index_nodes (
    id          BIGSERIAL PRIMARY KEY,
    document_id BIGINT NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    parent_id   BIGINT REFERENCES index_nodes(id) ON DELETE CASCADE,
    node_type   VARCHAR(50) NOT NULL,
    title       VARCHAR(1000),
    page_start  INT,
    page_end    INT,
    summary     TEXT,
    content     TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_index_nodes_document_id ON index_nodes(document_id);
CREATE INDEX idx_index_nodes_parent_id   ON index_nodes(parent_id);
CREATE INDEX idx_index_nodes_node_type   ON index_nodes(node_type);
