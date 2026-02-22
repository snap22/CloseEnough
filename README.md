# CloseEnough

A city search application with fuzzy matching using Levenshtein distance.

## Tech Stack

- **Backend**: Spring Boot + Kotlin
- **Database**: [DuckDB](https://duckdb.org/) (embedded analytical database)
- **API**: GraphQL
- **Data**: [GeoNames](https://www.geonames.org/) geographical database

## Quick Start

```bash
./mvnw spring-boot:run
```

On first startup, the app automatically downloads:
- `allCountries.zip` (~400MB) from GeoNames
- `countryInfo.txt`

Open http://localhost:8080 for the web UI.

## Configuration

```yaml
geonames:
  data-dir: data          # where to store downloaded files
  full-reset: false       # set true to re-download and rebuild DB
```

## GraphQL

- **Endpoint**: `POST /graphql`
- **Schema**: [`src/main/resources/graphql/schema.graphqls`](src/main/resources/graphql/schema.graphqls)

Example query:

```graphql
query {
  getCities(filter: { 
    name: "Prais", 
    continents: ["EU"],
    maxLevenshteinDistance: 2 
  }) {
    content { name, countryName, latitude, longitude }
    totalElements
  }
}
```

## Data Source

City data from [GeoNames](https://download.geonames.org/export/dump/), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
