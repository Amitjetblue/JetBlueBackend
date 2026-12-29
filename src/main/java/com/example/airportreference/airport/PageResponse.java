package com.example.airportreference.airport;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * API representation of a page of records and its pagination metadata.
 *
 * @param <T> type of each item in the page
 * @param items records in the current page
 * @param totalElements total number of matching records
 * @param totalPages number of pages for the query
 * @param page zero-based current page index
 * @param size requested page size
 */
public record PageResponse<T>(
        List<T> items,
        long totalElements,
        int totalPages,
        int page,
        int size
) {
    /**
     * Copies the content and pagination metadata from a Spring Data page.
     *
     * @param result Spring Data query result
     * @param <T> type of each entity or DTO in the result
     * @return API page response
     */
    public static <T> PageResponse<T> from(Page<T> result) {
        return new PageResponse<>(
                result.getContent(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize()
        );
    }
}
