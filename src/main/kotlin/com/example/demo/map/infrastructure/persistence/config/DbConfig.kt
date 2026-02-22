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
                  geonameid,
                  name,
                  asciiname,
                  latitude,
                  longitude,
                  country_code AS countrycode,
                  population,
                  lower(regexp_replace(coalesce(asciiname, name), '[^A-Za-z0-9]+', '', 'g')) AS name_norm
                FROM read_csv(
                  'data/allCountries.txt',
                  delim = '\t',
                  header = false,
                  names = ['geonameid', 'name', 'asciiname', 'alternatenames', 'latitude', 'longitude', 'feature_class', 'feature_code', 'country_code', 'cc2', 'admin1_code', 'admin2_code', 'admin3_code', 'admin4_code', 'population', 'elevation', 'dem', 'timezone', 'modification_date'],
                  types = ['BIGINT', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'DOUBLE', 'DOUBLE', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'VARCHAR', 'BIGINT', 'INTEGER', 'INTEGER', 'VARCHAR', 'DATE']
                );
                """.trimIndent(),
            )
        }
}
