package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository;
import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository.EmbeddingUpdate;
import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository.PendingBook;
import com.nhnacademy.library.core.book.util.TextPreprocessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class BookEmbeddingService {

    private final BookEmbeddingJdbcRepository bookEmbeddingJdbcRepository;
    private final EmbeddingService embeddingService;
    private final int concurrency;
    private final int batchSize;
    private final int fetchSize;

    public BookEmbeddingService(
            BookEmbeddingJdbcRepository bookEmbeddingJdbcRepository,
            EmbeddingService embeddingService,
            @Value("${embedding.backfill.concurrency:4}") int concurrency,
            @Value("${embedding.backfill.batch-size:16}") int batchSize
    ) {
        Assert.isTrue(concurrency > 0, "embedding.backfill.concurrency는 1 이상이어야 합니다.");
        Assert.isTrue(batchSize > 0, "embedding.backfill.batch-size는 1 이상이어야 합니다.");
        this.bookEmbeddingJdbcRepository = bookEmbeddingJdbcRepository;
        this.embeddingService = embeddingService;
        this.concurrency = concurrency;
        this.batchSize = batchSize;
        this.fetchSize = Math.multiplyExact(concurrency, batchSize);
    }

    /**
     * embedding이 비어 있는 도서 묶음을 조회해 병렬 생성 후 books.embedding에 저장한다.
     */
    public EmbeddingBatchResult processNextBatch(long afterId, Executor executor) {
        List<PendingBook> books = bookEmbeddingJdbcRepository.findPendingAfter(
                afterId,
                fetchSize
        );

        if (books.isEmpty()) {
            return EmbeddingBatchResult.empty(afterId);
        }

        List<CompletableFuture<List<EmbeddingUpdate>>> futures = new ArrayList<>();

        for (int start = 0; start < books.size(); start += batchSize) {
            int end = Math.min(start + batchSize, books.size());
            List<PendingBook> requestBooks = List.copyOf(books.subList(start, end));

            futures.add(CompletableFuture.supplyAsync(
                    () -> createEmbeddings(requestBooks),
                    executor
            ));
        }

        List<EmbeddingUpdate> updates = new ArrayList<>(books.size());
        try {
            for (CompletableFuture<List<EmbeddingUpdate>> future : futures) {
                updates.addAll(future.join());
            }
        } catch (CompletionException exception) {
            futures.forEach(future -> future.cancel(true));
            throw exception;
        }

        bookEmbeddingJdbcRepository.batchUpdateEmbeddings(updates);

        return new EmbeddingBatchResult(
                updates.size(),
                books.getLast().id(),
                futures.size()
        );
    }

    /**
     * Scheduler에서 호출하는 단일 embedding batch 처리 진입점이다.
     */
    public int generateEmbeddings() {
        try (ExecutorService executor = Executors.newFixedThreadPool(concurrency)) {
            return processNextBatch(Long.MIN_VALUE, executor).processedCount();
        }
    }

    /**
     * 도서 텍스트를 embedding API 요청으로 변환하고 DB update 객체로 매핑한다.
     */
    private List<EmbeddingUpdate> createEmbeddings(List<PendingBook> books) {
        List<String> texts = books.stream()
                .map(this::createCombinedText)
                .toList();

        if (texts.stream().anyMatch(String::isBlank)) {
            throw new IllegalStateException("임베딩할 텍스트가 빈 도서가 있습니다.");
        }

        List<float[]> embeddings = embeddingService.getEmbedding(texts);

        if (books.size() != embeddings.size()) {
            throw new IllegalStateException(
                    "임베딩 API 요청 수와 응답 수가 일치하지 않습니다."
            );
        }

        List<EmbeddingUpdate> updates = new ArrayList<>(books.size());
        for (int i = 0; i < books.size(); i++) {
            updates.add(new EmbeddingUpdate(books.get(i).id(), embeddings.get(i)));
        }
        return updates;
    }

    private String createCombinedText(PendingBook book) {
        StringBuilder text = new StringBuilder();
        appendField(text, "제목", book.title());
        appendField(text, "저자", book.authorName());
        appendField(text, "내용", book.bookContent());
        return text.toString();
    }

    private void appendField(StringBuilder text, String label, String value) {
        String preprocessed = TextPreprocessor.preprocess(value);
        if (!preprocessed.isBlank()) {
            text.append(label)
                    .append(": ")
                    .append(preprocessed)
                    .append('\n');
        }
    }

    public record EmbeddingBatchResult(
            int processedCount,
            long lastProcessedId,
            int apiRequestCount
    ) {
        static EmbeddingBatchResult empty(long lastProcessedId) {
            return new EmbeddingBatchResult(0, lastProcessedId, 0);
        }
    }
}
