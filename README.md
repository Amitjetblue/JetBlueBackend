# Airport Reference API

Spring Boot REST API for Airport CRUD and Country lookups. The backend uses Spring Data JPA/Hibernate; it does not use Prisma.

## Requirements

- Java 17+
- Maven 3.9+
- MySQL 8+

## Database setup

1. Create the local database:

   ```sql
   SOURCE database/create_database.sql;
   ```

2. Flyway migration files are included, but Flyway is currently disabled in `application.yml`. For a new local database, apply `V1__create_country_and_airport_tables.sql` followed by `V2__seed_sample_countries.sql` from `src/main/resources/db/migration`. Do not rerun these scripts against a database that already has the schema or seed rows.

3. Set connection variables in the shell or your run configuration. Use a dedicated MySQL account with only the permissions the API needs; do not use `root`:

   ```text
   DB_URL=jdbc:mysql://localhost:3306/airport_ref?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   DB_USERNAME=airport_api
   DB_PASSWORD=<set outside source control>
   ```

   All three variables are required; the application has no credential defaults. If a database password was ever committed, rotate it and remove it from repository history.

4. Configure Auth0. Create an API with an identifier (audience), enable RBAC and “Add Permissions in the Access Token”, and add `read:reference-data` and `write:reference-data` permissions. Set:

   ```text
   AUTH0_ISSUER_URI=https://<your-auth0-domain>/
   AUTH0_AUDIENCE=<your-api-identifier>
   APP_CORS_ALLOWED_ORIGINS=http://localhost:3000
   ```

   Configure an Auth0 SPA application with `http://localhost:3000` as an allowed callback, logout, and web origin. Do not put an Auth0 client secret in the browser app.

5. Start the API with Maven installed:

   ```text
   mvn spring-boot:run
   ```

## Tests and coverage

Run the test suite and generate the JaCoCo report with:

```text
mvn verify
```

The HTML coverage report is generated at `target/site/jacoco/index.html`.

JPA validates the existing schema and does not create or alter tables. Before enabling Flyway for an existing deployment, establish a baseline/migration plan to avoid reapplying the initial schema and seed migration. The seed migration contains only sample countries; load the full authoritative country list before relying on it in production.

## Configuration

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | required | JDBC connection URL |
| `DB_USERNAME` | required | Least-privilege MySQL user |
| `DB_PASSWORD` | required | MySQL password, injected at runtime |
| `AUTH0_ISSUER_URI` | required | Auth0 tenant issuer URL, including trailing slash |
| `AUTH0_AUDIENCE` | required | Auth0 API identifier |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Comma-separated browser origins |

## Monitoring

Spring Boot Actuator and Micrometer expose application metrics in Prometheus format at `GET /actuator/prometheus`. HTTP request metrics and JVM metrics are collected automatically; Prometheus can scrape this endpoint using the API's host and port.

The endpoint is permitted without bearer authentication for Prometheus scrapers. Restrict access to it at the network or infrastructure layer (for example, allow only the Prometheus server); do not expose it publicly. Only the Prometheus actuator endpoint is enabled for HTTP access.

## Architecture

See [the full-stack application architecture](docs/application-architecture.md) for the UI, Auth0, API request, authorization, CORS, and database flow.

## Endpoints

- `GET /api/v1/health` (includes a database connectivity check)
- `GET /api/v1/countries` (requires `read:reference-data`)
- `POST /api/v1/countries`
- `GET /api/v1/countries/{id}`
- `PUT /api/v1/countries/{id}`
- `DELETE /api/v1/countries/{id}`
- `GET /api/v1/airports?search=JFK&countryCode=US&page=0&size=20` (requires `read:reference-data`)
- `POST /api/v1/airports`
- `GET /api/v1/airports/{id}`
- `PUT /api/v1/airports/{id}`
- `DELETE /api/v1/airports/{id}`

Create/update JSON uses `airportCode`, `iataAirportName`, `airportTypeCode`, `countryCode`, `stateProvinceCode`, `cityCode`, `activeIndicator`, `icaoAirportCode`, `latitude`, `longitude`, and `timezone`. Coordinates are optional but bounded to latitude `[-90, 90]` and longitude `[-180, 180]`. Airport code and name and country code are required; airport codes are trimmed, uppercased, and unique.

Airport and Country mutations require the Auth0 `write:reference-data` permission. All API requests other than the health endpoint must include a bearer access token minted for this API. MySQL stores reference data only; Auth0 owns user authentication.

Airport and Country routes are dispatched by a shared reference-data controller. New resources must be explicitly registered; this reuses routing, not entity-specific validation or persistence logic. Add the resource's entity, repository, DTOs, service/handler, and database migration as needed. Do not expose arbitrary database table names through the URL.

Country create/update JSON uses `countryCode` and `countryName`. Country responses include the database `id`, along with those fields.

Example request:

```json
{
  "airportCode": "JFK",
  "iataAirportName": "John F. Kennedy International Airport",
  "airportTypeCode": "INTERNATIONAL",
  "countryCode": "US",
  "stateProvinceCode": "NY",
  "cityCode": "NYC",
  "activeIndicator": true,
  "icaoAirportCode": "KJFK",
  "latitude": 40.6413,
  "longitude": -73.7781,
  "timezone": "America/New_York"
}
```

List requests return an `items` array and pagination metadata. Validation errors use HTTP `400`, duplicate/data conflicts use `409`, missing airport IDs use `404`, and successful deletes return `204`.
