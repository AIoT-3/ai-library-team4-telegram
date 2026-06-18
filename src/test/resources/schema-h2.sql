DROP TABLE IF EXISTS books;
DROP SEQUENCE IF EXISTS book_sequence;

CREATE SEQUENCE book_sequence START WITH 1 INCREMENT BY 1000;

CREATE TABLE books (
    id BIGINT PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL UNIQUE,
    source_sequence_no BIGINT,
    volume_title VARCHAR(255),
    title VARCHAR(500) NOT NULL,
    author_name VARCHAR(1000),
    publisher_name VARCHAR(255),
    first_publish_date DATE,
    additional_symbol_name VARCHAR(20),
    price NUMERIC(10, 2),
    image_url CLOB,
    book_content CLOB,
    kdc_name VARCHAR(32),
    subtitle VARCHAR(500),
    author_substance_name VARCHAR(1000),
    edition_publish_date DATE,
    internet_bookstore_book_exists VARCHAR(1),
    portal_site_book_exists VARCHAR(1),
    isbn_no VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    embedding VARCHAR
);
