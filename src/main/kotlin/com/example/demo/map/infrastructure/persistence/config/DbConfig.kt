package com.example.demo.map.infrastructure.persistence.config

import org.jooq.DSLContext
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class DbConfig {
    @Bean
    fun initGeonames(dsl: DSLContext) =
        ApplicationRunner {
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
                  'data/allCountries.txt',
                  delim = '\t',
                  header = false,
                  names = ['geonameid', 'name', 'asciiname', 'alternatenames', 'latitude', 'longitude', 'feature_class', 'feature_code', 'country_code', 'cc2', 'admin1_code', 'admin2_code', 'admin3_code', 'admin4_code', 'population', 'elevation', 'dem', 'timezone', 'modification_date'],
                  types = ['BIGINT', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'DOUBLE', 'DOUBLE', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'BIGINT', 'INTEGER', 'INTEGER', 'VARCHAR', 'DATE']
                ) g
                LEFT JOIN read_csv(
                  'data/countryinfo.txt',
                  delim = '\t',
                  header = false,
                  skip = 50,
                  names = ['iso', 'iso3', 'iso_numeric', 'fips', 'country', 'capital', 'area', 'population', 'continent', 'tld', 'currency_code', 'currency_name', 'phone', 'postal_code_format', 'postal_code_regex', 'languages', 'geonameid', 'neighbours', 'equivalent_fips_code'],
                  types = ['VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'DOUBLE', 'BIGINT', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'BIGINT', 'VARCHAR', 'VARCHAR']
                ) c ON g.country_code = c.iso;
                """.trimIndent(),
            )
        }
}
