SET search_path TO jm, public;

CREATE TABLE IF NOT EXISTS book_review (
    id BIGSERIAL PRIMARY KEY,
    book_id BIGINT NOT NULL,
    reviewer_id VARCHAR(100) NOT NULL,
    rating INTEGER NOT NULL,
    content VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_book_review_book
        FOREIGN KEY (book_id) REFERENCES books(id),
    CONSTRAINT uk_book_review_book_reviewer
        UNIQUE (book_id, reviewer_id),
    CONSTRAINT chk_book_review_rating
        CHECK (rating BETWEEN 1 AND 5)
);

CREATE INDEX IF NOT EXISTS idx_book_review_book_created_at
    ON book_review (book_id, created_at DESC);

CREATE TABLE IF NOT EXISTS book_review_summary (
    id BIGSERIAL PRIMARY KEY,
    book_id BIGINT NOT NULL,
    review_count BIGINT NOT NULL,
    average_rating NUMERIC(3, 2),
    rating_1_count BIGINT NOT NULL,
    rating_2_count BIGINT NOT NULL,
    rating_3_count BIGINT NOT NULL,
    rating_4_count BIGINT NOT NULL,
    rating_5_count BIGINT NOT NULL,
    review_summary TEXT,
    last_summarized_count BIGINT NOT NULL,
    summary_dirty BOOLEAN NOT NULL,
    generating BOOLEAN NOT NULL,
    last_reviewed_at TIMESTAMPTZ,
    last_summarized_at TIMESTAMPTZ,
    version BIGINT NOT NULL,
    CONSTRAINT fk_book_review_summary_book
        FOREIGN KEY (book_id) REFERENCES books(id),
    CONSTRAINT uk_book_review_summary_book
        UNIQUE (book_id)
);
