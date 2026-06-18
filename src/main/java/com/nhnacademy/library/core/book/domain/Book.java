package com.nhnacademy.library.core.book.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "books",
        indexes = {
            @Index(name = "idx_book_isbn", columnList = "isbn", unique = true)
        }
)

@Getter
@NoArgsConstructor
@ToString
public class Book {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "book_sequence_generator"
    )

    @SequenceGenerator(
            name = "book_sequence_generator",
            sequenceName = "book_sequence",
            allocationSize = 1000
    )
    @Column(name = "id")
    private Long id;

    @Column(name = "isbn", length = 20, unique = true, nullable = false)
    private String isbn;

    @Column(name = "source_sequence_no")
    private Long sourceSequenceNo;

    @Column(name = "volume_title", length = 255)
    private String volumeTitle;

    @Column(name = "title", length = 500, nullable = false)
    private String title;

    @Column(name = "author_name", length = 1000)
    private String authorName;

    @Column(name = "publisher_name", length = 255)
    private String publisherName;

    @Column(name = "first_publish_date")
    private LocalDate firstPublishDate;

    @Column(name = "additional_symbol_name", length = 20)
    private String additionalSymbolName;

    @Column(name = "price", precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @Column(name = "book_content", columnDefinition = "TEXT")
    private String bookContent;

    @Column(name = "kdc_name", length = 32)
    private String kdcName;

    @Column(name = "subtitle", length = 500)
    private String subtitle;

    @Column(name = "author_substance_name", length = 1000)
    private String authorSubstanceName;

    @Column(name = "edition_publish_date")
    private LocalDate editionPublishDate;

    @Column(name = "internet_bookstore_book_exists", length = 1)
    private String internetBookstoreBookExists;

    @Column(name = "portal_site_book_exists", length = 1)
    private String portalSiteBookExists;

    @Column(name = "isbn_no", length = 100)
    private String isbnNo;

    @Column(name="created_at",updatable = false,nullable = false)
    private OffsetDateTime createdAt;

    @Column(name="updated_at")
    private OffsetDateTime updatedAt;

    @Convert(converter = VectorConverter.class)
    @Column(name = "embedding", columnDefinition = "vector(1024)")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private float[] embedding;

    public void updateEmbedding(float[] embedding) {
        this.embedding = embedding;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    public Book(
            Long sourceSequenceNo,
            String isbn,
            String volumeTitle,
            String title,
            String authorName,
            String publisherName,
            LocalDate firstPublishDate,
            String additionalSymbolName,
            BigDecimal price,
            String imageUrl,
            String bookContent,
            String kdcName,
            String subtitle,
            String authorSubstanceName,
            LocalDate editionPublishDate,
            String internetBookstoreBookExists,
            String portalSiteBookExists,
            String isbnNo
    ) {
        this.sourceSequenceNo = sourceSequenceNo;
        this.isbn = isbn;
        this.volumeTitle = volumeTitle;
        this.title = title;
        this.authorName = authorName;
        this.publisherName = publisherName;
        this.firstPublishDate = firstPublishDate;
        this.additionalSymbolName = additionalSymbolName;
        this.price = price;
        this.imageUrl = imageUrl;
        this.bookContent = bookContent;
        this.kdcName = kdcName;
        this.subtitle = subtitle;
        this.authorSubstanceName = authorSubstanceName;
        this.editionPublishDate = editionPublishDate;
        this.internetBookstoreBookExists = internetBookstoreBookExists;
        this.portalSiteBookExists = portalSiteBookExists;
        this.isbnNo = isbnNo;
    }

}
