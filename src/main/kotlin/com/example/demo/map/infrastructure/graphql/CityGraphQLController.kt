package com.example.demo.map.infrastructure.graphql

import com.example.demo.map.domain.City
import com.example.demo.map.domain.CityFilter
import com.example.demo.map.domain.CityId
import com.example.demo.map.domain.Page
import com.example.demo.map.port.CityRepository
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.QueryMapping
import org.springframework.stereotype.Controller

@Controller
class CityGraphQLController(
    private val cityRepository: CityRepository,
) {
    @QueryMapping
    fun getCities(@Argument filter: CityFilterInput?): CityPageResponse {
        val domainFilter = CityFilter(
            ids = filter?.ids?.map { CityId(it.toLong()) }?.toSet(),
            name = filter?.name,
            startsWith = filter?.startsWith,
            endsWith = filter?.endsWith,
            continents = filter?.continents?.toSet(),
            maxLevenshteinDistance = filter?.maxLevenshteinDistance ?: 3,
            page = filter?.page ?: 0,
            size = filter?.size ?: 20,
        )

        val page = cityRepository.findCitiesByFilter(domainFilter)

        return CityPageResponse(
            content = page.content,
            page = page.page,
            size = page.size,
            totalElements = page.totalElements,
            totalPages = page.totalPages,
            hasNext = page.hasNext,
            hasPrevious = page.hasPrevious,
        )
    }
}

data class CityFilterInput(
    val ids: List<String>? = null,
    val name: String? = null,
    val startsWith: String? = null,
    val endsWith: String? = null,
    val continents: List<String>? = null,
    val maxLevenshteinDistance: Int? = null,
    val page: Int? = null,
    val size: Int? = null,
)

data class CityPageResponse(
    val content: List<City>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean,
)
