package com.nhnacademy.library.core.book.repository;

import com.nhnacademy.library.core.book.domain.BookSearchCache;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class InMemoryBookSearchCacheRepository implements BookSearchCacheRepository {

    private final List<BookSearchCache> caches = new CopyOnWriteArrayList<>();

    @Override
    public void save(BookSearchCache cache) {
        caches.add(cache);
    }

    @Override
    public List<BookSearchCache> findAll() {
        return List.copyOf(caches);
    }

    @Override
    public void delete(BookSearchCache cache) {
        caches.remove(cache);
    }

    @Override
    public void deleteAll() {
        caches.clear();
    }
}
