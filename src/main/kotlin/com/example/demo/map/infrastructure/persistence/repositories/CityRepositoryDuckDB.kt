package com.example.demo.map.infrastructure.persistence.repositories

import com.example.demo.map.domain.City
import com.example.demo.map.domain.CityFilter
import com.example.demo.map.domain.CityId
import com.example.demo.map.domain.Page
import com.example.demo.map.port.CityRepository
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.springframework.stereotype.Repository

@Repository
class CityRepositoryDuckDB(
    private val dsl: DSLContext,
) : CityRepository {
    override fun findCitiesByFilter(filter: CityFilter): Page<City> {
        val conditions: MutableList<Condition> = mutableListOf(DSL.trueCondition())

        if (!filter.ids.isNullOrEmpty()) {
            conditions.add(DSL.field("geonameid").`in`(filter.ids.map { it.value }))
        }

        val normalizedSearch = filter.name?.lowercase()?.replace(Regex("[^a-z0-9]+"), "")

        val hasNameFilter = !normalizedSearch.isNullOrBlank()

        if (hasNameFilter) {
            conditions.add(
                DSL.condition(
                    "levenshtein(name_norm, {0}) <= {1}",
                    DSL.inline(normalizedSearch),
                    DSL.inline(filter.maxLevenshteinDistance),
                ),
            )
        }

        val whereCondition = conditions.reduce { acc, condition -> acc.and(condition) }

        val countQuery =
            dsl
                .selectCount()
                .from(DSL.table("geoname"))
                .where(whereCondition)

        val totalElements = countQuery.fetchOne(0, Long::class.java) ?: 0L

        val selectFields =
            listOf(
                DSL.field("geonameid"),
                DSL.field("name"),
                DSL.field("latitude"),
                DSL.field("longitude"),
                DSL.field("countrycode"),
                if (hasNameFilter) {
                    DSL.field("levenshtein(name_norm, {0})", Int::class.java, DSL.inline(normalizedSearch)).`as`("distance")
                } else {
                    DSL.inline(0).`as`("distance")
                },
            )

        val query =
            dsl
                .select(selectFields)
                .from(DSL.table("geoname"))
                .where(whereCondition)
                .orderBy(
                    if (hasNameFilter) {
                        listOf(DSL.field("distance").asc(), DSL.field("name").asc())
                    } else {
                        listOf(DSL.field("name").asc())
                    },
                ).limit(filter.size)
                .offset(filter.page * filter.size)

        val cities =
            query.fetch { record ->
                City(
                    id = CityId(record.get("geonameid", Long::class.java)),
                    name = record.get("name", String::class.java),
                    latitude = record.get("latitude", Double::class.java),
                    longitude = record.get("longitude", Double::class.java),
                    countryName = record.get("countrycode", String::class.java) ?: "",
                    continentName = "",
                    difference = record.get("distance", Int::class.java) ?: 0,
                )
            }

        return Page(
            content = cities,
            page = filter.page,
            size = filter.size,
            totalElements = totalElements,
        )
    }
}
