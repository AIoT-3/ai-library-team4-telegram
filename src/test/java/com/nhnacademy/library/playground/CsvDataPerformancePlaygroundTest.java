package com.nhnacademy.library.playground;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 resources/data CSV를 전부 읽어서 메모리 적재와 순회 검색 비용을 확인하는 실습용 테스트입니다.
 *
 * <p>DB, Spring Context, 임베딩 API 없이 CSV 파일과 Java 컬렉션 성능만 봅니다.</p>
 */
class CsvDataPerformancePlaygroundTest {

    private static final List<Path> CSV_FILES = List.of(
            Path.of("src/main/resources/data/init/BOOK_DB_202112.csv"),
            Path.of("src/main/resources/data/init/BOOK_DB_202112_Ref.csv")
    );

    private static final Pattern SPACES = Pattern.compile("\\s+");

    @Test
    @DisplayName("실제 CSV 전체를 ArrayList로 읽고 키워드 검색 성능을 확인한다")
    void loadAllCsvIntoArrayListAndSearch() throws IOException {
        long usedMemoryBefore = usedMemory();
        long loadStart = System.nanoTime();

        List<BookRow> books = new ArrayList<>(170_000);
        for (Path csvFile : CSV_FILES) {
            books.addAll(readBooks(csvFile));
        }

        long loadElapsedMs = elapsedMs(loadStart);
        long usedMemoryAfterLoad = usedMemory();

        long searchStart = System.nanoTime();
        List<SearchResult> results = keywordSearch(books, "자바 프로그래밍 입문", 10);
        long searchElapsedMs = elapsedMs(searchStart);

        System.out.printf(
                "ArrayList load: count=%,d, elapsed=%dms, memoryDelta=%,dKB%n",
                books.size(),
                loadElapsedMs,
                (usedMemoryAfterLoad - usedMemoryBefore) / 1024
        );
        System.out.printf(
                "ArrayList keyword search: query='%s', elapsed=%dms, topK=%d%n",
                "자바 프로그래밍 입문",
                searchElapsedMs,
                results.size()
        );
        results.forEach(result -> System.out.printf(
                "rank title=%s, score=%.1f%n",
                result.book().title(),
                result.score()
        ));

        assertThat(books).hasSizeGreaterThan(100_000);
        assertThat(results).isNotEmpty();
    }

    @Test
    @DisplayName("ArrayList와 LinkedList의 전체 순회 비용을 실제 CSV 데이터로 비교한다")
    void compareArrayListAndLinkedListIteration() throws IOException {
        List<BookRow> arrayList = new ArrayList<>(170_000);
        for (Path csvFile : CSV_FILES) {
            arrayList.addAll(readBooks(csvFile));
        }

        long copyStart = System.nanoTime();
        List<BookRow> linkedList = new LinkedList<>(arrayList);
        long copyElapsedMs = elapsedMs(copyStart);

        long arrayIterationStart = System.nanoTime();
        long arrayMatched = countContains(arrayList, "자바");
        long arrayIterationElapsedMs = elapsedMs(arrayIterationStart);

        long linkedIterationStart = System.nanoTime();
        long linkedMatched = countContains(linkedList, "자바");
        long linkedIterationElapsedMs = elapsedMs(linkedIterationStart);

        System.out.printf("Loaded rows: %,d%n", arrayList.size());
        System.out.printf("LinkedList copy elapsed: %dms%n", copyElapsedMs);
        System.out.printf("ArrayList iteration: matched=%,d, elapsed=%dms%n", arrayMatched, arrayIterationElapsedMs);
        System.out.printf("LinkedList iteration: matched=%,d, elapsed=%dms%n", linkedMatched, linkedIterationElapsedMs);

        assertThat(arrayList).hasSameSizeAs(linkedList);
        assertThat(arrayMatched).isEqualTo(linkedMatched);
    }

    private List<BookRow> readBooks(Path csvFile) throws IOException {
        List<BookRow> books = new ArrayList<>();

        try (PushbackReader reader = new PushbackReader(
                Files.newBufferedReader(csvFile, StandardCharsets.UTF_8),
                1
        )) {
            readCsvRecord(reader); // header skip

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
        String isbn = record.get(1);
        String title = record.get(3);
        String author = record.get(4);
        String publisher = record.get(5);
        String content = record.get(10);
        String titleSubstance = record.get(12);

        if (title == null || title.isBlank()) {
            return null;
        }

        String searchText = normalize(String.join(" ", title, author, publisher, content, titleSubstance));
        return new BookRow(id, isbn, title, author, publisher, searchText);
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

    private String stripBom(String value) {
        if (!value.isEmpty() && value.charAt(0) == '\uFEFF') {
            return value.substring(1);
        }

        return value;
    }

    private List<SearchResult> keywordSearch(List<BookRow> books, String query, int limit) {
        List<String> queryTokens = List.of(normalize(query).split(" "));

        return books.stream()
                .map(book -> new SearchResult(book, keywordScore(book.searchText(), queryTokens)))
                .filter(result -> result.score() > 0)
                .sorted(Comparator.comparingDouble(SearchResult::score).reversed())
                .limit(limit)
                .toList();
    }

    private double keywordScore(String searchText, List<String> queryTokens) {
        double score = 0.0;

        for (String token : queryTokens) {
            if (!token.isBlank() && searchText.contains(token)) {
                score++;
            }
        }

        return score;
    }

    private long countContains(List<BookRow> books, String keyword) {
        String normalizedKeyword = normalize(keyword);
        long count = 0;

        for (BookRow book : books) {
            if (book.searchText().contains(normalizedKeyword)) {
                count++;
            }
        }

        return count;
    }

    private String normalize(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        String removedSpecialChars = lower.replaceAll("[^0-9a-z가-힣\\s]", " ");
        return SPACES.matcher(removedSpecialChars).replaceAll(" ").trim();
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

    private long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    private record BookRow(
            long id,
            String isbn,
            String title,
            String author,
            String publisher,
            String searchText
    ) {
    }

    private record SearchResult(BookRow book, double score) {
    }
}
