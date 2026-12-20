package com.library.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form DTO for creating or editing a book in the admin panel.
 */
public class BookForm {

    @NotBlank(message = "Title is required.")
    @Size(max = 200, message = "Title must be at most 200 characters.")
    private String title;

    @NotBlank(message = "Author is required.")
    @Size(max = 150, message = "Author must be at most 150 characters.")
    private String author;

    @NotBlank(message = "ISBN is required.")
    @Size(max = 20, message = "ISBN must be at most 20 characters.")
    private String isbn;

    private Long categoryId;

    @Size(max = 80, message = "New category name must be at most 80 characters.")
    private String newCategoryName;

    @NotNull(message = "Total quantity is required.")
    @Min(value = 0, message = "Quantity must be 0 or greater.")
    private Integer totalQuantity = 1;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getNewCategoryName() { return newCategoryName; }
    public void setNewCategoryName(String newCategoryName) { this.newCategoryName = newCategoryName; }

    public Integer getTotalQuantity() { return totalQuantity; }
    public void setTotalQuantity(Integer totalQuantity) { this.totalQuantity = totalQuantity; }
}
