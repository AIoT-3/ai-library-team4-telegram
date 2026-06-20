package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SearchStrategy {

    SearchType supports();

    Page<BookSearchResponse> search(
            Pageable pageable,
            BookSearchRequest request
    );
}
