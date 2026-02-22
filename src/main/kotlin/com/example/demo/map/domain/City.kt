package com.example.demo.map.domain

@JvmInline
value class CityId(
    val value: Long,
)

data class City(
    val id: CityId,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryName: String,
    val continentName: String,
    val difference: Int,
)
