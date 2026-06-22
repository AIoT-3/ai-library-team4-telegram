package com.nhnacademy.library.core.book.dto;

import com.nhnacademy.library.core.book.domain.Book;
import com.querydsl.core.annotations.QueryProjection;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 키워드, 벡터, 하이브리드 검색에서 공통으로 사용하는 응답 DTO.
 */
@Getter
@NoArgsConstructor
public class BookSearchResponse {

    private Long id;
    private String isbn;
    private String title;
    private String volumeTitle;
    private String authorName;
    private String publisherName;
    private BigDecimal price;
    private LocalDate editionPublishDate;
    private String imageUrl;
    private String bookContent;
    private Double similarity;
    private Double rrfScore;
    private BigDecimal averageRating;
    private Long reviewCount;
    private String reviewSummary;

    @QueryProjection
    public BookSearchResponse(
            Long id,
            String isbn,
            String title,
            String volumeTitle,
            String authorName,
            String publisherName,
            BigDecimal price,
            LocalDate editionPublishDate,
            String imageUrl,
            String bookContent
    ) {
        this.id = id;
        this.isbn = isbn;
        this.title = title;
        this.volumeTitle = volumeTitle;
        this.authorName = authorName;
        this.publisherName = publisherName;
        this.price = price;
        this.editionPublishDate = editionPublishDate;
        this.imageUrl = imageUrl;
        this.bookContent = bookContent;
    }

    @QueryProjection
    public BookSearchResponse(
            Long id,
            String isbn,
            String title,
            String volumeTitle,
            String authorName,
            String publisherName,
            BigDecimal price,
            LocalDate editionPublishDate,
            String imageUrl,
            String bookContent,
            Double similarity
    ) {
        this(
                id,
                isbn,
                title,
                volumeTitle,
                authorName,
                publisherName,
                price,
                editionPublishDate,
                imageUrl,
                bookContent
        );
        this.similarity = similarity;
    }

    /**
     * 도서 기본 정보와 리뷰 통계 및 AI 리뷰 요약을 함께 생성합니다.
     */
    @QueryProjection
    public BookSearchResponse(
            Long id,
            String isbn,
            String title,
            String volumeTitle,
            String authorName,
            String publisherName,
            BigDecimal price,
            LocalDate editionPublishDate,
            String imageUrl,
            String bookContent,
            BigDecimal averageRating,
            Long reviewCount,
            String reviewSummary
    ) {
        this(
                id,
                isbn,
                title,
                volumeTitle,
                authorName,
                publisherName,
                price,
                editionPublishDate,
                imageUrl,
                bookContent
        );
        this.averageRating = averageRating;
        this.reviewCount = reviewCount;
        this.reviewSummary = reviewSummary;
    }

    /**
     * 벡터 유사도와 리뷰 정보를 포함한 검색 결과를 생성합니다.
     */
    @QueryProjection
    public BookSearchResponse(
            Long id,
            String isbn,
            String title,
            String volumeTitle,
            String authorName,
            String publisherName,
            BigDecimal price,
            LocalDate editionPublishDate,
            String imageUrl,
            String bookContent,
            Double similarity,
            BigDecimal averageRating,
            Long reviewCount,
            String reviewSummary
    ) {
        this(
                id,
                isbn,
                title,
                volumeTitle,
                authorName,
                publisherName,
                price,
                editionPublishDate,
                imageUrl,
                bookContent,
                averageRating,
                reviewCount,
                reviewSummary
        );
        this.similarity = similarity;
    }

    public static BookSearchResponse from(Book book) {
        return new BookSearchResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getVolumeTitle(),
                book.getAuthorName(),
                book.getPublisherName(),
                book.getPrice(),
                book.getEditionPublishDate(),
                book.getImageUrl(),
                book.getBookContent()
        );
    }

    public void updateRrfScore(double rrfScore) {
        this.rrfScore = rrfScore;
    }

    public void updateSimilarity(double similarity) {
        this.similarity = similarity;
    }
}
