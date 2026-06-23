package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookEmbeddingTransactionService {

    private final BookRepository bookRepository;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<BookEmbeddingTarget> findTargets(int batchSize) {
        return bookRepository.findAllByTitleIsNotNullAndBookContentIsNotNullAndEmbeddingIsNull(
                        PageRequest.of(0, batchSize)
                )
                .stream()
                .map(book -> new BookEmbeddingTarget(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthorName(),
                        book.getBookContent()
                ))
                .toList();
    }

    @Transactional
    public void saveEmbeddings(List<BookEmbeddingTarget> targets, List<float[]> embeddings) {
        for (int i = 0; i < targets.size(); i++) {
            Long bookId = targets.get(i).bookId();
            float[] embedding = embeddings.get(i);

            Book book = bookRepository.findById(bookId)
                    .orElseThrow(() -> new IllegalStateException(
                            "임베딩 저장 대상 도서를 찾을 수 없습니다. bookId=" + bookId
                    ));

            book.updateEmbedding(embedding);
        }

        bookRepository.flush();
        entityManager.clear();
    }
}