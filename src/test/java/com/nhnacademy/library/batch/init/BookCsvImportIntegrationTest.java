package com.nhnacademy.library.batch.init;

import com.nhnacademy.library.batch.init.parser.CsvBookParser;
import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestExecutionListeners(
        listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS
)
@TestPropertySource(properties = {
        "spring.profiles.active=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.url=jdbc:h2:mem:book-import;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE DOMAIN IF NOT EXISTS vector AS VARCHAR",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.type=com.zaxxer.hikari.HikariDataSource",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:schema-h2.sql",
        "spring.ai.openai.api-key=test",
        "init.batch-size=1"
})
class BookCsvImportIntegrationTest {

    @Autowired
    private CsvBookParser csvBookParser;

    @Autowired
    private BookRepository bookRepository;

    @BeforeEach
    void clearBooks() {
        bookRepository.deleteAll();
    }

    @Test
    @DisplayName("CSV를 파싱해 이벤트를 발행하고 H2 DB에 도서를 저장한다")
    void importsBooksIntoH2() throws Exception {
        int parsedCount = csvBookParser.parse("batch-test.csv");

        List<Book> books = bookRepository.findAll();

        assertThat(parsedCount).isEqualTo(2);
        assertThat(books).hasSize(2);
        assertThat(books)
                .extracting(Book::getIsbn)
                .containsExactlyInAnyOrder("9791165930377", "9791162233968");

        Book javaBook = books.stream()
                .filter(book -> book.getIsbn().equals("9791165930377"))
                .findFirst()
                .orElseThrow();

        assertThat(javaBook.getTitle()).isEqualTo("Java의 정석");
        assertThat(javaBook.getAuthorName()).isEqualTo("남궁성");
        assertThat(javaBook.getSourceSequenceNo()).isEqualTo(1L);
        assertThat(javaBook.getVolumeTitle()).isEqualTo("1권");
        assertThat(javaBook.getFirstPublishDate()).isEqualTo(LocalDate.of(2010, 1, 1));
        assertThat(javaBook.getAdditionalSymbolName()).isEqualTo("93320");
        assertThat(javaBook.getPrice()).isEqualByComparingTo(new BigDecimal("35000"));
        assertThat(javaBook.getKdcName()).isEqualTo("005.13");
        assertThat(javaBook.getSubtitle()).isEqualTo("프로그래밍 입문서");
        assertThat(javaBook.getAuthorSubstanceName()).isEqualTo("남궁성 지은이");
        assertThat(javaBook.getEditionPublishDate()).isEqualTo(LocalDate.of(2022, 1, 1));
        assertThat(javaBook.getInternetBookstoreBookExists()).isEqualTo("Y");
        assertThat(javaBook.getPortalSiteBookExists()).isEqualTo("Y");
        assertThat(javaBook.getIsbnNo()).isEqualTo("1165930370");
    }
}
