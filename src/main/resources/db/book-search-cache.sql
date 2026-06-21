CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS book_search_cache (
    id BIGSERIAL PRIMARY KEY,
    query VARCHAR(500) NOT NULL,
    query_embedding vector(1024) NOT NULL,
    result TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    last_accessed_at TIMESTAMPTZ NOT NULL,
    access_count INTEGER NOT NULL DEFAULT 0,
    ttl_seconds INTEGER NOT NULL,
    CONSTRAINT chk_book_search_cache_ttl
        CHECK (ttl_seconds > 0)
);

CREATE INDEX IF NOT EXISTS idx_book_search_cache_embedding
    ON book_search_cache
    USING hnsw (query_embedding vector_cosine_ops);

CREATE INDEX IF NOT EXISTS idx_book_search_cache_created_at
    ON book_search_cache (created_at);
