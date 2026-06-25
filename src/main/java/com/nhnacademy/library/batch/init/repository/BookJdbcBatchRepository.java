package com.nhnacademy.library.batch.init.repository;

import com.nhnacademy.library.core.book.domain.Book;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class BookJdbcBatchRepository {

    private static final String INSERT_SQL = """
            INSERT INTO books (
                id,
                isbn,
                source_sequence_no,
                volume_title,
                title,
                author_name,
                publisher_name,
                first_publish_date,
                additional_symbol_name,
                price,
                image_url,
                book_content,
                kdc_name,
                subtitle,
                author_substance_name,
                edition_publish_date,
                internet_bookstore_book_exists,
                portal_site_book_exists,
                isbn_no,
                created_at
            ) VALUES (
                nextval('book_sequence'),
                ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            """;

    private final JdbcTemplate jdbcTemplate;

    public void batchInsert(List<Book> books) {
        if (books == null || books.isEmpty()) {
            return;
        }

        OffsetDateTime createdAt = OffsetDateTime.now();

        jdbcTemplate.batchUpdate(
                INSERT_SQL,
                books,
                books.size(),
                (statement, book) -> bind(statement, book, createdAt)
        );
    }

    private void bind(
            PreparedStatement statement,
            Book book,
            OffsetDateTime createdAt
    ) throws SQLException {
        statement.setString(1, book.getIsbn());
        statement.setObject(2, book.getSourceSequenceNo(), Types.BIGINT);
        statement.setString(3, book.getVolumeTitle());
        statement.setString(4, book.getTitle());
        statement.setString(5, book.getAuthorName());
        statement.setString(6, book.getPublisherName());
        statement.setObject(7, book.getFirstPublishDate(), Types.DATE);
        statement.setString(8, book.getAdditionalSymbolName());
        statement.setBigDecimal(9, book.getPrice());
        statement.setString(10, book.getImageUrl());
        statement.setString(11, book.getBookContent());
        statement.setString(12, book.getKdcName());
        statement.setString(13, book.getSubtitle());
        statement.setString(14, book.getAuthorSubstanceName());
        statement.setObject(15, book.getEditionPublishDate(), Types.DATE);
        statement.setString(16, book.getInternetBookstoreBookExists());
        statement.setString(17, book.getPortalSiteBookExists());
        statement.setString(18, book.getIsbnNo());
        statement.setObject(19, createdAt);
    }
}
