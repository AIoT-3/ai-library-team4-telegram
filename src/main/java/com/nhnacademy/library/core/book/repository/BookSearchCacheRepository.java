package com.nhnacademy.library.core.book.repository;

import com.nhnacademy.library.core.book.domain.BookSearchCache;

import java.util.List;

public interface BookSearchCacheRepository {

    void save(BookSearchCache cache);

    List<BookSearchCache> findAll();

    void delete(BookSearchCache cache);

    void deleteAll();
}
