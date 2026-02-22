package com.example.demo.map.infrastructure.persistence.config

import com.example.demo.common.logger
import org.jooq.DSLContext
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order

@Configuration
class DuckDbConfig(
    private val properties: GeonamesProperties,
) {
    companion object {
        private val LOG by logger()
    }

    @Bean
    @Order(2)
    fun initGeonames(dsl: DSLContext) =
        ApplicationRunner {
            LOG.info("Initializing geonames database...")
            val startTime = System.currentTimeMillis()

            val dataDir = properties.dataDir

            dsl.execute(
                """
                CREATE TABLE IF NOT EXISTS geoname AS
                SELECT
                  g.geonameid,
                  g.name,
                  g.asciiname,
                  g.latitude,
                  g.longitude,
                  g.country_code AS countrycode,
                  c.country AS countryname,
                  c.continent AS continentcode,
                  g.population,
                  lower(regexp_replace(coalesce(g.asciiname, g.name), '[^A-Za-z0-9]+', '', 'g')) AS name_norm
                FROM read_csv(
                  '$dataDir/allCountries.txt',
                  delim = '\t',
                  header = false,
                  names = ['geonameid', 'name', 'asciiname', 'alternatenames', 'latitude', 'longitude', 'feature_class', 'feature_code', 'country_code', 'cc2', 'admin1_code', 'admin2_code', 'admin3_code', 'admin4_code', 'population', 'elevation', 'dem', 'timezone', 'modification_date'],
                  types = ['BIGINT', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'DOUBLE', 'DOUBLE', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'BIGINT', 'INTEGER', 'INTEGER', 'VARCHAR', 'DATE']
                ) g
                LEFT JOIN read_csv(
                  '$dataDir/countryInfo.txt',
                  delim = '\t',
                  header = false,
                  skip = 51,
                  names = ['iso', 'iso3', 'iso_numeric', 'fips', 'country', 'capital', 'area', 'population', 'continent', 'tld', 'currency_code', 'currency_name', 'phone', 'postal_code_format', 'postal_code_regex', 'languages', 'geonameid', 'neighbours', 'equivalent_fips_code'],
                  types = ['VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'DOUBLE', 'BIGINT', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'BIGINT', 'VARCHAR', 'VARCHAR']
                ) c ON g.country_code = c.iso;
                """.trimIndent(),
            )

            LOG.info("Creating indexes...")
            dsl.execute("CREATE INDEX IF NOT EXISTS idx_geoname_name_norm ON geoname(name_norm);")
            dsl.execute("CREATE INDEX IF NOT EXISTS idx_geoname_continentcode ON geoname(continentcode);")

            val count = dsl.fetchOne("SELECT COUNT(*) FROM geoname")?.get(0, Long::class.java) ?: 0
            val duration = System.currentTimeMillis() - startTime
            LOG.info("Database initialized with {} geonames in {}ms", count, duration)
        }
}
