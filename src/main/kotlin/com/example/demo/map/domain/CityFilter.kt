package com.example.demo.map.domain

data class CityFilter(
    val ids: Set<CityId>? = null,
    val name: String? = null,
    val startsWith: String? = null,
    val endsWith: String? = null,
    val continents: Set<String>? = null,
    val maxLevenshteinDistance: Int = 3,
    val page: Int = 0,
    val size: Int = 20,
)
