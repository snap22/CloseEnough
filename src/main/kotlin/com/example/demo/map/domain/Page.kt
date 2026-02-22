package com.example.demo.map.domain

data class Page<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
) {
    val totalPages: Int
        get() = if (size > 0) ((totalElements + size - 1) / size).toInt() else 0

    val hasNext: Boolean
        get() = page < totalPages - 1

    val hasPrevious: Boolean
        get() = page > 0
}
