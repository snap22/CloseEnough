package com.example.demo.map.infrastructure.persistence.config

import com.example.demo.common.logger
import org.jooq.DSLContext
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import java.io.FileOutputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipInputStream

@Configuration
@EnableConfigurationProperties(GeonamesProperties::class)
class GeonamesDataLoader(
    private val properties: GeonamesProperties,
) {
    companion object {
        private val LOG by logger()
        private const val ALL_COUNTRIES_FILE = "allCountries.txt"
        private const val COUNTRY_INFO_FILE = "countryInfo.txt"
    }

    @Bean
    @Order(1)
    fun geonamesDownloader(dsl: DSLContext) = ApplicationRunner {
        val dataDir = Path.of(properties.dataDir)
        val allCountriesFile = dataDir.resolve(ALL_COUNTRIES_FILE)
        val countryInfoFile = dataDir.resolve(COUNTRY_INFO_FILE)

        val needsDownload = properties.fullReset ||
            !Files.exists(allCountriesFile) ||
            !Files.exists(countryInfoFile)

        if (!needsDownload) {
            LOG.info("Geonames data already exists, skipping download")
            return@ApplicationRunner
        }

        if (properties.fullReset) {
            LOG.info("Full reset requested, clearing existing data...")
            clearDatabase(dsl)
            deleteDataFiles(dataDir)
        }

        Files.createDirectories(dataDir)

        downloadAndExtractAllCountries(allCountriesFile)
        downloadCountryInfo(countryInfoFile)

        LOG.info("Geonames data download complete")
    }

    private fun clearDatabase(dsl: DSLContext) {
        try {
            dsl.execute("DROP TABLE IF EXISTS geoname;")
            LOG.info("Dropped existing geoname table")
        } catch (e: Exception) {
            LOG.warn("Could not drop geoname table: {}", e.message)
        }
    }

    private fun deleteDataFiles(dataDir: Path) {
        listOf(ALL_COUNTRIES_FILE, COUNTRY_INFO_FILE).forEach { filename ->
            val file = dataDir.resolve(filename)
            if (Files.exists(file)) {
                Files.delete(file)
                LOG.info("Deleted {}", file)
            }
        }
    }

    private fun downloadAndExtractAllCountries(targetFile: Path) {
        LOG.info("Downloading allCountries.zip from {}...", properties.allCountriesUrl)
        val startTime = System.currentTimeMillis()

        URI(properties.allCountriesUrl).toURL().openStream().use { input ->
            ZipInputStream(input).use { zipStream ->
                var entry = zipStream.nextEntry
                while (entry != null) {
                    if (entry.name == ALL_COUNTRIES_FILE) {
                        LOG.info("Extracting {}...", entry.name)
                        FileOutputStream(targetFile.toFile()).use { output ->
                            zipStream.copyTo(output, bufferSize = 8192)
                        }
                        break
                    }
                    entry = zipStream.nextEntry
                }
            }
        }

        val duration = (System.currentTimeMillis() - startTime) / 1000
        val sizeMb = Files.size(targetFile) / (1024 * 1024)
        LOG.info("Downloaded and extracted allCountries.txt ({}MB) in {}s", sizeMb, duration)
    }

    private fun downloadCountryInfo(targetFile: Path) {
        LOG.info("Downloading countryInfo.txt from {}...", properties.countryInfoUrl)
        val startTime = System.currentTimeMillis()

        URI(properties.countryInfoUrl).toURL().openStream().use { input ->
            FileOutputStream(targetFile.toFile()).use { output ->
                input.copyTo(output)
            }
        }

        val duration = System.currentTimeMillis() - startTime
        LOG.info("Downloaded countryInfo.txt in {}ms", duration)
    }
}
