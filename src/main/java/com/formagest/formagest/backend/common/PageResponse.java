package com.formagest.formagest.backend.common;

import org.springframework.data.domain.Page;
import java.util.List;

/**
 * Wrapper pagination générique pour toutes les listes paginées.
 * Évite de dépendre directement de Page<T> de Spring dans les réponses JSON.
 */
public record PageResponse<T>(
        List<T>  content,
        int      page,
        int      size,
        long     totalElements,
        int      totalPages,
        boolean  first,
        boolean  last
) {
    /**
     * Construit un PageResponse depuis un Page Spring Data.
     * Usage : PageResponse.from(repository.findAll(pageable).map(mapper::toResponse))
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
