package com.library.repository;

import com.library.domain.Book;
import com.library.domain.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
class BookRepositoryTest {

    @Autowired private BookRepository bookRepository;
    @Autowired private CategoryRepository categoryRepository;

    @Test
    void searchesByTitleAuthorAndCategoryCaseInsensitively() {
        Category cs = categoryRepository.save(new Category("Test CS"));
        Category fiction = categoryRepository.save(new Category("Test Fiction"));

        bookRepository.save(new Book("Clean Architecture", "Robert Martin", "9780134494166", cs, 2, 2, Instant.now()));
        bookRepository.save(new Book("Dune", "Frank Herbert", "9780441172719", fiction, 3, 3, Instant.now()));

        Page<Book> byTitle = bookRepository.searchBooks(null, "clean", PageRequest.of(0, 10));
        assertEquals(1, byTitle.getTotalElements());

        Page<Book> byAuthorAndCat = bookRepository.searchBooks(fiction.getId(), "herbert", PageRequest.of(0, 10));
        assertEquals(1, byAuthorAndCat.getTotalElements());
        assertEquals("Dune", byAuthorAndCat.getContent().get(0).getTitle());
    }
}
