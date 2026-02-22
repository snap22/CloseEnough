package com.example.demo.map.infrastructure.persistence.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "geonames")
data class GeonamesProperties(
    val dataDir: String = "data",
    val fullReset: Boolean = false,
    val allCountriesUrl: String = "https://download.geonames.org/export/dump/allCountries.zip",
    val countryInfoUrl: String = "https://download.geonames.org/export/dump/countryInfo.txt",
)
