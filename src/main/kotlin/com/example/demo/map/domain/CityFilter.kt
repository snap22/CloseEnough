package com.example.demo.map.domain

data class CityFilter(
    val ids: Set<CityId>? = null,
    val name: String? = null,
    val maxLevenshteinDistance: Int = 3,
    val page: Int = 0,
    val size: Int = 20,
)
