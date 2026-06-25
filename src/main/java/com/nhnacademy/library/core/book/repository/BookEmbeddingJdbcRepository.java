package com.nhnacademy.library.core.book.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class BookEmbeddingJdbcRepository {

    private static final String FIND_PENDING_SQL = """
            SELECT id, title, author_name, book_content
            FROM books
            WHERE id > ?
              AND embedding IS NULL
              AND (
                  title IS NOT NULL
                  OR author_name IS NOT NULL
                  OR book_content IS NOT NULL
              )
            ORDER BY id
            LIMIT ?
            """;

    private static final String UPDATE_EMBEDDING_SQL = """
            UPDATE books
            SET embedding = ?, updated_at = ?
            WHERE id = ? AND embedding IS NULL
            """;

    private static final String COUNT_PENDING_SQL = """
            SELECT COUNT(*)
            FROM books
            WHERE embedding IS NULL
              AND (
                  title IS NOT NULL
                  OR author_name IS NOT NULL
                  OR book_content IS NOT NULL
              )
            """;

    private final JdbcTemplate jdbcTemplate;

    public List<PendingBook> findPendingAfter(long afterId, int limit) {
        return jdbcTemplate.query(
                FIND_PENDING_SQL,
                (resultSet, rowNumber) -> new PendingBook(
                        resultSet.getLong("id"),
                        resultSet.getString("title"),
                        resultSet.getString("author_name"),
                        resultSet.getString("book_content")
                ),
                afterId,
                limit
        );
    }

    public long countPending() {
        Long count = jdbcTemplate.queryForObject(COUNT_PENDING_SQL, Long.class);
        return count == null ? 0L : count;
    }

    @Transactional
    public void batchUpdateEmbeddings(List<EmbeddingUpdate> updates) {
        if (updates.isEmpty()) {
            return;
        }

        OffsetDateTime updatedAt = OffsetDateTime.now();
        jdbcTemplate.batchUpdate(
                UPDATE_EMBEDDING_SQL,
                updates,
                updates.size(),
                (statement, update) -> {
                    statement.setString(1, Arrays.toString(update.embedding()));
                    statement.setObject(2, updatedAt);
                    statement.setObject(3, update.bookId(), Types.BIGINT);
                }
        );
    }

    public record PendingBook(
            long id,
            String title,
            String authorName,
            String bookContent
    ) {
    }

    public record EmbeddingUpdate(long bookId, float[] embedding) {
    }
}
