package com.nhnacademy.library.playground;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PushbackReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 CSV 데이터로 검색 파이프라인 흐름을 눈으로 보는 실습 테스트입니다.
 *
 * <p>실제 임베딩 모델 대신 토큰 cosine을 사용합니다.
 * 목적은 "검색 파이프라인이 어떤 결과를 만드는지"를 확인하는 것입니다.</p>
 */
class RealCsvSearchPipelinePlaygroundTest {

    private static final List<Path> CSV_FILES = List.of(
            Path.of("src/main/resources/data/init/BOOK_DB_202112.csv"),
            Path.of("src/main/resources/data/init/BOOK_DB_202112_Ref.csv")
    );

    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final int RRF_K = 60;

    @Test
    @DisplayName("실제 CSV 데이터로 keyword + vector-like + RRF 검색 결과를 확인한다")
    void searchRealCsvWithPipeline() throws IOException {
        String query = "자바 프로그래밍 입문";
        List<BookRow> books = loadBooks();

        long keywordStart = System.nanoTime();
        List<ScoredBook> keywordResults = keywordSearch(books, query, 20);
        long keywordMs = elapsedMs(keywordStart);

        long vectorStart = System.nanoTime();
        List<ScoredBook> vectorResults = vectorLikeSearch(books, query, 20);
        long vectorMs = elapsedMs(vectorStart);

        long rrfStart = System.nanoTime();
        List<ScoredBook> rrfResults = rrf(keywordResults, vectorResults, 10);
        long rrfMs = elapsedMs(rrfStart);

        System.out.println();
        System.out.println("==== Search Pipeline Practice ====");
        System.out.println("query       = " + query);
        System.out.println("normalized  = " + normalize(query));
        System.out.printf("loadedRows  = %,d%n", books.size());
        System.out.printf("keyword     = %,d results, %dms%n", keywordResults.size(), keywordMs);
        System.out.printf("vector-like = %,d results, %dms%n", vectorResults.size(), vectorMs);
        System.out.printf("rrf         = %,d results, %dms%n", rrfResults.size(), rrfMs);

        printResults("KEYWORD TOP 10", keywordResults, 10);
        printResults("VECTOR-LIKE TOP 10", vectorResults, 10);
        printResults("RRF FINAL TOP 10", rrfResults, 10);

        assertThat(books).hasSizeGreaterThan(100_000);
        assertThat(rrfResults).isNotEmpty();
    }

    private List<ScoredBook> keywordSearch(List<BookRow> books, String query, int limit) {
        List<String> queryTokens = tokenize(query);

        return books.stream()
                .map(book -> new ScoredBook(book, keywordScore(book, queryTokens)))
                .filter(result -> result.score() > 0)
                .sorted(Comparator.comparingDouble(ScoredBook::score).reversed())
                .limit(limit)
                .toList();
    }

    private double keywordScore(BookRow book, List<String> queryTokens) {
        double score = 0.0;

        for (String token : queryTokens) {
            if (book.searchText().contains(token)) {
                score++;
            }
        }

        return score;
    }

    private List<ScoredBook> vectorLikeSearch(List<BookRow> books, String query, int limit) {
        Set<String> queryTokenSet = new HashSet<>(tokenize(query));

        return books.stream()
                .map(book -> new ScoredBook(book, tokenCosine(queryTokenSet, book.tokenSet())))
                .filter(result -> result.score() > 0)
                .sorted(Comparator.comparingDouble(ScoredBook::score).reversed())
                .limit(limit)
                .toList();
    }

    private double tokenCosine(Set<String> queryTokens, Set<String> documentTokens) {
        if (queryTokens.isEmpty() || documentTokens.isEmpty()) {
            return 0.0;
        }

        int intersection = 0;
        for (String queryToken : queryTokens) {
            if (documentTokens.contains(queryToken)) {
                intersection++;
            }
        }

        return intersection / (Math.sqrt(queryTokens.size()) * Math.sqrt(documentTokens.size()));
    }

    private List<ScoredBook> rrf(List<ScoredBook> keywordResults, List<ScoredBook> vectorResults, int limit) {
        Map<Long, Double> scores = new HashMap<>();
        Map<Long, BookRow> bookMap = new HashMap<>();

        addRrfScores(keywordResults, scores, bookMap);
        addRrfScores(vectorResults, scores, bookMap);

        return scores.entrySet().stream()
                .map(entry -> new ScoredBook(bookMap.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingDouble(ScoredBook::score).reversed())
                .limit(limit)
                .toList();
    }

    private void addRrfScores(List<ScoredBook> rankedResults, Map<Long, Double> scores, Map<Long, BookRow> bookMap) {
        for (int i = 0; i < rankedResults.size(); i++) {
            ScoredBook result = rankedResults.get(i);
            int rank = i + 1;

            scores.merge(result.book().id(), 1.0 / (RRF_K + rank), Double::sum);
            bookMap.putIfAbsent(result.book().id(), result.book());
        }
    }

    private void printResults(String title, List<ScoredBook> results, int limit) {
        System.out.println();
        System.out.println("[" + title + "]");

        for (int i = 0; i < Math.min(limit, results.size()); i++) {
            ScoredBook result = results.get(i);
            System.out.printf(
                    "%2d. score=%.6f | %s | %s%n",
                    i + 1,
                    result.score(),
                    result.book().title(),
                    result.book().author()
            );
        }
    }

    private List<BookRow> loadBooks() throws IOException {
        List<BookRow> books = new ArrayList<>(320_000);

        for (Path csvFile : CSV_FILES) {
            books.addAll(readBooks(csvFile));
        }

        return books;
    }

    private List<BookRow> readBooks(Path csvFile) throws IOException {
        List<BookRow> books = new ArrayList<>();

        try (PushbackReader reader = new PushbackReader(
                Files.newBufferedReader(csvFile, StandardCharsets.UTF_8),
                1
        )) {
            readCsvRecord(reader);

            List<String> record;
            while ((record = readCsvRecord(reader)) != null) {
                BookRow book = toBookRow(record);
                if (book != null) {
                    books.add(book);
                }
            }
        }

        return books;
    }

    private BookRow toBookRow(List<String> record) {
        if (record.size() < 13) {
            return null;
        }

        long id = parseLong(record.get(0));
        String title = record.get(3);
        String author = record.get(4);
        String publisher = record.get(5);
        String content = record.get(10);
        String titleSubstance = record.get(12);

        if (title == null || title.isBlank()) {
            return null;
        }

        String searchText = normalize(String.join(" ", title, author, publisher, content, titleSubstance));
        Set<String> tokenSet = new HashSet<>(tokenize(searchText));

        return new BookRow(id, title, author, publisher, searchText, tokenSet);
    }

    private List<String> readCsvRecord(PushbackReader reader) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean sawAnyChar = false;

        int ch;
        while ((ch = reader.read()) != -1) {
            sawAnyChar = true;

            if (inQuotes) {
                if (ch == '"') {
                    int next = reader.read();
                    if (next == '"') {
                        field.append('"');
                    } else {
                        inQuotes = false;
                        if (next != -1) {
                            reader.unread(next);
                        }
                    }
                } else {
                    field.append((char) ch);
                }
                continue;
            }

            if (ch == '"') {
                inQuotes = true;
            } else if (ch == ',') {
                fields.add(stripBom(field.toString().trim()));
                field.setLength(0);
            } else if (ch == '\n') {
                fields.add(stripBom(field.toString().trim()));
                return fields;
            } else if (ch == '\r') {
                int next = reader.read();
                if (next != '\n' && next != -1) {
                    reader.unread(next);
                }
                fields.add(stripBom(field.toString().trim()));
                return fields;
            } else {
                field.append((char) ch);
            }
        }

        if (!sawAnyChar && field.isEmpty() && fields.isEmpty()) {
            return null;
        }

        fields.add(stripBom(field.toString().trim()));
        return fields;
    }

    private List<String> tokenize(String text) {
        String normalized = normalize(text);
        if (normalized.isBlank()) {
            return List.of();
        }

        return List.of(normalized.split(" "));
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }

        String lower = text.toLowerCase(Locale.ROOT);
        String removedSpecialChars = lower.replaceAll("[^0-9a-z가-힣\\s]", " ");
        return SPACES.matcher(removedSpecialChars).replaceAll(" ").trim();
    }

    private String stripBom(String value) {
        if (!value.isEmpty() && value.charAt(0) == '\uFEFF') {
            return value.substring(1);
        }

        return value;
    }

    private long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return 0L;
        }

        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    private record BookRow(
            long id,
            String title,
            String author,
            String publisher,
            String searchText,
            Set<String> tokenSet
    ) {
    }

    private record ScoredBook(BookRow book, double score) {
    }
}
