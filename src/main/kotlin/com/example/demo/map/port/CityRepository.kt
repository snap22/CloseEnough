package com.example.demo.map.port

import com.example.demo.map.domain.City
import com.example.demo.map.domain.CityFilter
import com.example.demo.map.domain.Page

interface CityRepository {
    fun findCitiesByFilter(filter: CityFilter): Page<City>
}
