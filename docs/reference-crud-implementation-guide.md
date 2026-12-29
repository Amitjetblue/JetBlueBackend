# Generic Reference CRUD Implementation Guide

The shared controller and Airport/Country resource handlers described here are implemented in the source tree. This guide documents their design and how to add subsequent resources. It does not enable Flyway.

## 1. Add the common reference package

Create:

```text
src/main/java/com/example/airportreference/common/reference/
    ReferenceDataController.java
    ReferenceDataResource.java
    ReferenceResourceRegistry.java
    ReferenceQuery.java
    ValidatedRequestMapper.java
    InvalidRequestPayloadException.java
    RequestValidationException.java
```

### `ReferenceDataResource`

Define a small handler contract. The exact return type can be made generic later; an `Object` return is a practical boundary because different resources currently have different response shapes.

```java
public interface ReferenceDataResource {
    String resourceName();

    boolean writable();

    Object list(ReferenceQuery query);

    Object get(long id);

    Object create(JsonNode body);

    Object update(long id, JsonNode body);

    void delete(long id);
}
```

If an operation is not supported, reject it with `405 Method Not Allowed`; do not implement a misleading no-op. `writable()` is a simple starting point. If resources later need different operation permissions, replace it with an explicit set of supported operations.

### `ReferenceQuery`

Use a typed common query object rather than passing unvalidated SQL or JPA expressions:

```java
public record ReferenceQuery(int page, int size, Map<String, String> filters) {
    public String filter(String name) {
        return filters.get(name);
    }
}
```

The controller should validate the reserved `page` and `size` parameters. Each resource handler must allowlist its own filter names. Airport supports `search` and `countryCode`; Country can retain its current no-filter list behavior initially.

Do not allow request parameters to select arbitrary entity properties for sorting or filtering.

### `ReferenceResourceRegistry`

Inject all `ReferenceDataResource` beans and build an immutable map from `resourceName()` to handler. Validate names and fail startup on duplicates. A `get(resourceName)` miss should throw a not-found exception so it uses the existing API error format.

Suggested resource names are lowercase plural slugs: `airports`, `countries`, and future names such as `airport-types`.

### `ValidatedRequestMapper`

Create a shared helper that:

1. Converts the request `JsonNode` to a supplied DTO class with Jackson.
2. Runs Jakarta `Validator` on the DTO.
3. Throws a request-validation exception containing a field-to-message map for invalid DTOs.
4. Converts malformed JSON/body shapes into a `400` response.

Add exception handling for these exceptions to `GlobalExceptionHandler`, using the existing `ApiError` response. Do not ignore Jackson or validation errors.

## 2. Add the generic controller

`ReferenceDataController` is mapped for:

```text
GET    /api/v1/{resource}
POST   /api/v1/{resource}
GET    /api/v1/{resource}/{id}
PUT    /api/v1/{resource}/{id}
DELETE /api/v1/{resource}/{id}
```

The controller should:

- Resolve the resource through `ReferenceResourceRegistry`.
- Build `ReferenceQuery` from validated paging parameters and remaining query parameters.
- Delegate to the selected handler.
- Return `201 Created` for successful create and `204 No Content` for delete.
- Validate IDs as positive values.
- Reject write operations for non-writable resources.

Use `@RequestBody JsonNode` at this boundary. The controller must not deserialize all resources into one DTO or know resource-specific fields.

Remove `@RequestMapping` controllers for Airport and Country after the new handlers cover their routes. Keep `/api/v1/health` in `HealthController`; add a test proving the generic path-variable route does not displace it.

## 3. Add Country CRUD

### Files to add or update

```text
src/main/java/com/example/airportreference/country/CountryRequest.java
src/main/java/com/example/airportreference/country/CountryService.java
src/main/java/com/example/airportreference/country/CountryReferenceResource.java
src/main/java/com/example/airportreference/country/Country.java
src/main/java/com/example/airportreference/country/CountryRepository.java
src/main/java/com/example/airportreference/country/CountryResponse.java
```

`CountryRequest` should validate the code and name, for example: nonblank code, maximum length 3, accepted code characters, nonblank name, maximum length 120. Normalize the code with `trim().toUpperCase(Locale.ROOT)` in the service, not only in the controller.

Update `CountryRepository` with duplicate checks:

```java
boolean existsByCountryCode(String countryCode);

boolean existsByCountryCodeAndIdNot(String countryCode, Long id);
```

Add domain methods to `Country` (a factory and update method) rather than exposing arbitrary public field setters. Implement a transactional `CountryService` with:

- `list`: preserve current country-name ordering and current response contract unless a response change is explicitly approved.
- `get(id)`: find or throw `ResourceNotFoundException`.
- `create(request)`: normalize code, check duplicate, create and persist.
- `update(id, request)`: find existing country, normalize code, check duplicates excluding that ID, update and persist.
- `delete(id)`: find then delete. Do not cascade to Airport.

Use `saveAndFlush` where appropriate so unique-key violations occur within the service call. Existing global handling already maps `DataIntegrityViolationException` to `409`, including a Country delete blocked by the Airport foreign key.

`CountryResponse` now includes the database ID so clients can use the item returned by create/list/get for subsequent item operations. This is additive to the existing JSON response; check clients that strictly validate the response shape.

`CountryReferenceResource` should report `countries`, delegate to `CountryService`, and use `ValidatedRequestMapper` with `CountryRequest` for create/update. It should not contain repository or transaction logic.

## 4. Adapt Airport to the generic controller

`AirportReferenceResource` adapts:

```text
src/main/java/com/example/airportreference/airport/AirportReferenceResource.java
```

It should implement `ReferenceDataResource` and delegate to the existing `AirportService`:

| Generic operation | Airport behavior to preserve |
|---|---|
| `list(query)` | Call `AirportService.list(search, countryCode, page, size)` |
| `get(id)` | Call `AirportService.get(id)` |
| `create(body)` | Convert and validate as `AirportRequest`, then call `AirportService.create` |
| `update(id, body)` | Convert and validate as `AirportRequest`, then call `AirportService.update` |
| `delete(id)` | Call `AirportService.delete(id)` |

Reject unknown Airport query filters instead of silently turning them into database criteria. Keep all Airport normalization, duplicate checks, Country lookup, and transaction logic in `AirportService`. Once this adapter is registered and tested, remove `AirportController`; do not remove the service or repository.

## 5. Register resources and check security

Make both `AirportReferenceResource` and `CountryReferenceResource` Spring beans, for example with `@Component`. The registry discovers them through dependency injection; there should be no endpoint-specific controller registration.

The current `SecurityConfig` applies `read:reference-data` to GET requests and `write:reference-data` to POST/PUT/DELETE under `/api/v1/**`, so the generic URLs are covered. Keep those rules and add tests for the generic routes. The resource operation check is still needed for intentionally read-only resources.

## 6. Tests to add or update

Add focused tests for:

- Registry lookup, unknown names, invalid names, and duplicate registration.
- Generic controller delegation and `201`/`204` statuses.
- Health endpoint routing with the new `/{resource}` mapping.
- Country list compatibility, create, get, update, and delete.
- Country code normalization and duplicate checks on create/update.
- `404` for missing Country IDs.
- `409` when deleting a Country referenced by an Airport.
- Malformed JSON, DTO field validation, and unsupported filters.
- Authenticated read/write permission behavior for generic routes.
- Airport adapter delegation, including `search`, `countryCode`, paging, and all mutation paths.

Replace the old `CountryControllerTest` with Country service/resource/controller tests. Keep the Airport service tests, since Airport business behavior remains in that service.

## 7. Recommended implementation order

1. Add the common resource contract, registry, query object, and request mapper.
2. Add the Country request/response DTO and transactional CRUD service.
3. Add the Country resource handler and tests.
4. Add the generic controller and verify Country CRUD plus health routing.
5. Add the Airport resource adapter and its delegation tests.
6. `CountryController` and `AirportController` have been removed; the generic controller owns their existing URLs.
7. `README.md` documents the generic route behavior and Country CRUD endpoints.
8. Add a migration for each future physical table and deploy it using the project’s chosen Flyway/database migration process.

## 8. Adding a future reference resource

For a new typed JPA table, add its migration, entity, repository, request/response DTOs, service, and one `ReferenceDataResource` bean. Registering the bean makes its slug routable through the existing generic controller. No new controller is needed.

This design is dynamic route dispatch over an explicit allowlist; it is not arbitrary schema discovery. Metadata-only CRUD for unknown tables would need a separate, restricted schema model and is not appropriate for resources with relationships or business invariants.
