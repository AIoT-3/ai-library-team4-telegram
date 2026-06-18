package com.nhnacademy.library.core.book.repository.impl;

import com.nhnacademy.library.core.book.domain.QBook;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.repository.BookRepositoryCustom;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberTemplate;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class BookRepositoryImpl implements BookRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    private final QBook book = QBook.book;

    @Override
    public Page<BookSearchResponse> search(
            Pageable pageable,
            BookSearchRequest request
    ) {
        BooleanBuilder condition = createSearchCondition(request);

        List<BookSearchResponse> content = queryFactory
                .select(Projections.constructor(
                        BookSearchResponse.class,
                        book.id,
                        book.isbn,
                        book.title,
                        book.volumeTitle,
                        book.authorName,
                        book.publisherName,
                        book.price,
                        book.editionPublishDate,
                        book.imageUrl,
                        book.bookContent
                ))
                .from(book)
                .where(condition)
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(book.count())
                .from(book)
                .where(condition)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    @Override
    public Page<BookSearchResponse> vectorSearch(
            Pageable pageable,
            BookSearchRequest request
    ) {
        if (request.vector() == null || request.vector().length == 0) {
            return Page.empty(pageable);
        }

        String vector = Arrays.toString(request.vector());
        NumberTemplate<Double> similarity = Expressions.numberTemplate(
                Double.class,
                "function('vector_cosine_similarity', {0})",
                vector
        );

        List<BookSearchResponse> content = queryFactory
                .select(Projections.constructor(
                        BookSearchResponse.class,
                        book.id,
                        book.isbn,
                        book.title,
                        book.volumeTitle,
                        book.authorName,
                        book.publisherName,
                        book.price,
                        book.editionPublishDate,
                        book.imageUrl,
                        book.bookContent,
                        similarity
                ))
                .from(book)
                .where(book.embedding.isNotNull())
                .orderBy(similarity.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(book.count())
                .from(book)
                .where(book.embedding.isNotNull())
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    private BooleanBuilder createSearchCondition(BookSearchRequest request) {
        BooleanBuilder condition = new BooleanBuilder();

        if (StringUtils.hasText(request.keyword())) {
            String keyword = request.keyword().trim();

            condition.and(
                    book.title.containsIgnoreCase(keyword)
                            .or(book.volumeTitle.containsIgnoreCase(keyword))
                            .or(book.subtitle.containsIgnoreCase(keyword))
                            .or(book.authorName.containsIgnoreCase(keyword))
                            .or(book.publisherName.containsIgnoreCase(keyword))
                            .or(book.bookContent.containsIgnoreCase(keyword))
            );
        }

        if (StringUtils.hasText(request.isbn())) {
            condition.and(book.isbn.eq(request.isbn().trim()));
        }

        return condition;
    }
}
