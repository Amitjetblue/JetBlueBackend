# Generic Reference CRUD Architecture

## Purpose

Use one Spring MVC controller for the Airport, Country, and future reference-data routes. A new reference resource is registered with the application; it does not get its own controller.

The generic controller is responsible for HTTP routing and common request handling. It is **not** a generic database table editor. Resource-specific validation, mapping, relationships, and business rules remain in resource handlers and services.

## Implemented application structure

- `ReferenceDataController` owns the Airport and Country HTTP routes.
- `AirportReferenceResource` delegates to `AirportService`, which retains Airport-specific behavior: code normalization, uniqueness checks, Country lookup, and request-to-entity mapping.
- `CountryReferenceResource` delegates to `CountryService`, which provides Country CRUD.
- `CountryRepository` and the `country` table already exist.
- `SecurityConfig` grants read scopes to `GET /api/v1/**` and write scopes to `POST`, `PUT`, and `DELETE` under `/api/v1/**`.
- JPA uses `ddl-auto: validate`; Flyway is currently disabled in `application.yml`.

## Recommended routing

Use the existing URL shape:

```text
GET    /api/v1/airports?search=JFK&countryCode=US&page=0&size=20
POST   /api/v1/airports
GET    /api/v1/airports/{id}
PUT    /api/v1/airports/{id}
DELETE /api/v1/airports/{id}

GET    /api/v1/countries
POST   /api/v1/countries
GET    /api/v1/countries/{id}
PUT    /api/v1/countries/{id}
DELETE /api/v1/countries/{id}
```

`ReferenceDataController` can own these routes through `/api/v1/{resource}` and `/api/v1/{resource}/{id}`. The resource name is resolved through an explicit registry. The registry contains only approved resource handlers; an unknown name returns `404`.

The literal `/api/v1/health` mapping remains in `HealthController`. Spring selects a literal route over a path-variable route, but add a routing test to ensure the health mapping continues to win.

If a broader generic route is preferred instead, use `/api/v1/reference/{resource}`. That is less likely to overlap future top-level API routes, but it changes the URLs and requires compatibility mappings or an API migration.

## Request flow

```text
HTTP request
    -> ReferenceDataController
    -> ReferenceResourceRegistry (allowlisted resource name)
    -> AirportReferenceResource or CountryReferenceResource
    -> AirportService or CountryService
    -> Spring Data repository
```

For create and update, the selected handler converts the JSON body into its own request DTO and validates it. The controller does not know Airport or Country field names.

## Responsibilities

| Component | Responsibility |
|---|---|
| `ReferenceDataController` | Generic route mappings, common path/query validation, HTTP status codes, and delegation |
| `ReferenceResourceRegistry` | Allowlisted name-to-handler lookup; reject duplicate resource names at startup |
| `ReferenceDataResource` | Common operation contract implemented by each resource handler |
| `ReferenceQuery` | Page/size plus resource filter values, such as Airport `search` and `countryCode` |
| `ValidatedRequestMapper` | Convert `JsonNode` to a typed request DTO and run Jakarta Bean Validation |
| `AirportReferenceResource` | Adapt generic requests to the existing Airport service and preserve Airport-specific filters |
| `CountryReferenceResource` | Adapt generic requests to Country CRUD |
| `AirportService` | Keep Airport domain rules and transaction logic here |
| `CountryService` | Add Country normalization, uniqueness checks, CRUD, and transaction logic here |

## Airport and Country reuse

The generic controller can serve **both** resources. Airport's special behavior is not a reason to retain a separate controller: keep the behavior in `AirportService` and add a thin `AirportReferenceResource` adapter. Similarly, move Country list behavior into a Country service/resource adapter and add create, get-by-ID, update, and delete there.

`AirportController` and `CountryController` have been removed. Their URLs remain the same because the generic controller handles those paths. The services, repositories, entities, request DTOs, and response mapping remain resource-specific.

Country's list response remains an unpaged JSON array; Airport's list response is paginated. The Country response now includes its ID so clients can use IDs for item CRUD. This is an additive API response change and should be checked against clients that enforce strict JSON schemas.

## Resource registration is an allowlist

The registry should be populated from Spring beans implementing `ReferenceDataResource`, with a stable resource name such as `airports` or `countries`. Fail startup if two beans register the same name.

Do not:

- Use the URL's resource name directly as a SQL table name.
- Accept arbitrary entity class names or JPA property names from a request.
- Use unrestricted reflection to write entity fields.
- Allow arbitrary sort/filter properties to become database query expressions.

Handlers should accept only explicitly supported filters and operations. A resource should be read-only unless writes are deliberately implemented and enabled.

## What “dynamic” means here

This design provides dynamic **route dispatch**: one controller can serve any registered resource. It does not make an arbitrary new database table available without code or a migration.

Adding a normal typed JPA resource still requires a schema migration, entity, repository, request/response mapping, validation, service/handler, and tests. It does not require another controller. A truly configuration-only table editor would be a different design with a restricted metadata model and additional security and validation concerns; it is not recommended for Airport or relational/domain-rich resources.

## Security and errors

The current method-based rules in `SecurityConfig` already cover the generic `/api/v1/{resource}` routes. Keep read and write scopes separate, and enforce read-only resource operations in the handler/controller as well as at the security layer.

Use the existing exception conventions:

- Unknown registered resource or record: `404`.
- Invalid JSON or DTO validation: `400` with field errors.
- Duplicate unique code or a delete that violates a foreign key: `409`.
- Successful create: `201`.
- Successful delete: `204`.

The Country table is referenced by Airport. Deleting a Country still referenced by an Airport must not cascade-delete the Airport; return a conflict response.

## Schema and deployment

Adding CRUD for the existing Country table does not require a new table migration. A future reference table needs its own migration. Because Flyway is currently disabled and Hibernate validates rather than creates schema, coordinate the migration and deployment process before deploying new entities.

