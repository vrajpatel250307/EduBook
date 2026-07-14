package com.edubook.edubook_backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class BookRequest {

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Author is required")
    private String author;

    @NotBlank(message = "Category is required (medical or engineering)")
    private String category;

    private String subcategory;

    private String description;

    @NotBlank(message = "Google Drive file ID is required")
    private String driveFileId;

    private String coverImageUrl;

    @NotNull(message = "Page count is required")
    @Positive(message = "Page count must be positive")
    private Integer pageCount;

    @Positive(message = "File size must be positive")
    private Double fileSizeMb;

    private String language = "en";

    private String accessLevel = "free";
}
