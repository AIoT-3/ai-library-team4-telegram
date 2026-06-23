SET search_path TO jm, public;

CREATE TABLE IF NOT EXISTS book_search_session (
    id BIGSERIAL PRIMARY KEY,
    chat_id BIGINT NOT NULL,
    query VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_book_search_session_query
        CHECK (length(trim(query)) > 0)
);

CREATE INDEX IF NOT EXISTS idx_book_search_session_chat_created_at
    ON book_search_session (chat_id, created_at DESC);

CREATE TABLE IF NOT EXISTS book_search_feedback (
    id BIGSERIAL PRIMARY KEY,
    search_session_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_book_search_feedback_session
        FOREIGN KEY (search_session_id)
        REFERENCES book_search_session(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_book_search_feedback_book
        FOREIGN KEY (book_id)
        REFERENCES books(id),
    CONSTRAINT uk_book_search_feedback_session_book
        UNIQUE (search_session_id, book_id),
    CONSTRAINT chk_book_search_feedback_type
        CHECK (type IN ('GOOD', 'BAD'))
);

CREATE INDEX IF NOT EXISTS idx_book_search_feedback_book_type
    ON book_search_feedback (book_id, type);

CREATE INDEX IF NOT EXISTS idx_book_search_feedback_created_at
    ON book_search_feedback (created_at DESC);
