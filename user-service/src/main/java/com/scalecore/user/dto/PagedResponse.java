package com.scalecore.user.dto;

import java.util.List;

// PagedResponse.java — liste paginée générique
public record PagedResponse<T>(
        List<T> data,
        long    total,
        int     page,
        int     pageSize,
        int     totalPages
) {
    public static <T> PagedResponse<T> of(List<T> data, long total, int page, int pageSize) {
        int totalPages = (int) Math.ceil((double) total / pageSize);
        return new PagedResponse<>(data, total, page, pageSize, totalPages);
    }
}