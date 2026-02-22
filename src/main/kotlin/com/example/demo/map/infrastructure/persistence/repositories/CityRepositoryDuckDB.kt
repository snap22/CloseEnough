package com.example.demo.map.infrastructure.persistence.repositories

import com.example.demo.common.logger
import com.example.demo.map.domain.City
import com.example.demo.map.domain.CityFilter
import com.example.demo.map.domain.CityId
import com.example.demo.map.domain.Page
import com.example.demo.map.port.CityRepository
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.Field
import org.jooq.Record
import org.jooq.impl.DSL
import org.jooq.impl.SQLDataType
import org.springframework.stereotype.Repository

@Repository
class CityRepositoryDuckDB(
    private val dsl: DSLContext,
) : CityRepository {
    companion object {
        private val LOG by logger()
        private val GEONAME = DSL.table("geoname")
        private val GEONAMEID = DSL.field("geonameid", SQLDataType.BIGINT)
        private val NAME = DSL.field("name", SQLDataType.VARCHAR)
        private val NAME_NORM = DSL.field("name_norm", SQLDataType.VARCHAR)
        private val LATITUDE = DSL.field("latitude", SQLDataType.DOUBLE)
        private val LONGITUDE = DSL.field("longitude", SQLDataType.DOUBLE)
        private val COUNTRYNAME = DSL.field("countryname", SQLDataType.VARCHAR)
        private val CONTINENTCODE = DSL.field("continentcode", SQLDataType.VARCHAR)
        private val POPULATION = DSL.field("population", SQLDataType.BIGINT)

        private val REGEX_PATTERN = "[^a-z0-9]+"
    }

    override fun findCitiesByFilter(filter: CityFilter): Page<City> {
        val normalizedSearch = filter.name?.lowercase()?.replace(Regex(REGEX_PATTERN), "")
        val hasNameFilter = !normalizedSearch.isNullOrBlank()

        val conditions = buildConditions(filter, normalizedSearch, hasNameFilter)
        val distanceField = buildDistanceField(normalizedSearch, hasNameFilter)

        val totalElements = countTotal(conditions)
        val cities = fetchCities(conditions, distanceField, hasNameFilter, filter)

        return Page(
            content = cities,
            page = filter.page,
            size = filter.size,
            totalElements = totalElements,
        )
    }

    private fun buildConditions(
        filter: CityFilter,
        normalizedSearch: String?,
        hasNameFilter: Boolean,
    ): Condition {
        var condition: Condition = DSL.trueCondition()

        if (!filter.ids.isNullOrEmpty()) {
            condition = condition.and(GEONAMEID.`in`(filter.ids.map { it.value }))
        }

        if (hasNameFilter) {
            val levenshteinExpr =
                DSL.field(
                    "levenshtein({0}, {1})",
                    SQLDataType.INTEGER,
                    NAME_NORM,
                    DSL.inline(normalizedSearch),
                )
            condition = condition.and(levenshteinExpr.le(DSL.inline(filter.maxLevenshteinDistance)))
        }

        if (!filter.startsWith.isNullOrBlank()) {
            val normalized = filter.startsWith.lowercase().replace(Regex(REGEX_PATTERN), "")
            condition = condition.and(NAME_NORM.startsWith(DSL.inline(normalized)))
        }

        if (!filter.endsWith.isNullOrBlank()) {
            val normalized = filter.endsWith.lowercase().replace(Regex(REGEX_PATTERN), "")
            condition = condition.and(NAME_NORM.endsWith(DSL.inline(normalized)))
        }

        if (!filter.continents.isNullOrEmpty()) {
            condition = condition.and(CONTINENTCODE.`in`(filter.continents.map { DSL.inline(it) }))
        }

        return condition
    }

    private fun buildDistanceField(
        normalizedSearch: String?,
        hasNameFilter: Boolean,
    ): Field<Int> =
        if (hasNameFilter) {
            DSL
                .field(
                    "levenshtein({0}, {1})",
                    SQLDataType.INTEGER,
                    NAME_NORM,
                    DSL.inline(normalizedSearch),
                ).`as`("distance")
        } else {
            DSL.inline(0).`as`("distance")
        }

    private fun countTotal(conditions: Condition): Long =
        dsl
            .selectCount()
            .from(GEONAME)
            .where(conditions)
            .fetchSingle()
            .value1()
            .toLong()

    private fun fetchCities(
        conditions: Condition,
        distanceField: Field<Int>,
        hasNameFilter: Boolean,
        filter: CityFilter,
    ): List<City> {
        val orderFields =
            if (hasNameFilter) {
                listOf(DSL.field("distance").asc(), POPULATION.desc())
            } else {
                listOf(POPULATION.desc())
            }

        return dsl
            .select(GEONAMEID, NAME, LATITUDE, LONGITUDE, COUNTRYNAME, CONTINENTCODE, distanceField)
            .from(GEONAME)
            .where(conditions)
            .orderBy(orderFields)
            .limit(DSL.inline(filter.size))
            .offset(DSL.inline(filter.page * filter.size))
            .fetch()
            .map { record: Record ->
                City(
                    id = CityId(record.get(GEONAMEID)),
                    name = record.get(NAME),
                    latitude = record.get(LATITUDE),
                    longitude = record.get(LONGITUDE),
                    countryName = record.get(COUNTRYNAME) ?: "",
                    continentName = record.get(CONTINENTCODE) ?: "",
                    difference = record.get("distance", Int::class.java) ?: 0,
                )
            }
    }
}
