# JetBlue Reference Data Application Architecture

This document shows how the JetBlue UI, Auth0, the Spring Boot API, and MySQL work together. The UI implementation is in `C:\Users\Lenovo\OneDrive\Desktop\JetBlueUI`; the API implementation is in this project.

The diagram reflects the code and configuration currently present. Local URLs are examples; production hosts and network topology must be supplied by the deployment environment.

The diagrams use Mermaid fenced blocks. Render them in a Markdown preview that supports Mermaid (for example, GitHub); previews without Mermaid support show the source text instead of a diagram.

## 1. UI-to-backend architecture blocks

```mermaid
flowchart LR
    subgraph Frontend["Frontend in the browser"]
        direction TB
        Pages["Next.js App Router pages"]
        Manager["ReferenceDataManager"]
        AuthSDK["Auth0 React SDK provider"]
        Adapter["referenceApi adapter"]
        Pages --> Manager
        Manager --> Adapter
        AuthSDK -. supplies access token .-> Adapter
    end

    Auth0["Auth0 tenant"]

    subgraph Backend["Backend in Spring Boot"]
        direction TB
        CORS["CORS configuration"]
        Security["Spring Security JWT validation and permissions"]
        Controller["ReferenceDataController"]
        Registry["ReferenceResourceRegistry"]
        AirportHandler["AirportReferenceResource"]
        AirportService["AirportService"]
        AirportRepo["AirportRepository"]
        CountryHandler["CountryReferenceResource"]
        CountryService["CountryService"]
        CountryRepo["CountryRepository"]
        Database[("MySQL reference database")]

        CORS --> Security --> Controller --> Registry
        Registry --> AirportHandler --> AirportService --> AirportRepo
        Registry --> CountryHandler --> CountryService --> CountryRepo
        AirportRepo --> Database
        CountryRepo --> Database
    end

    Adapter <-->|"HTTP API request and JSON response"| CORS
    AuthSDK <-->|"OIDC sign-in and token"| Auth0
    Security -.->|"issuer metadata and signing keys"| Auth0
```

### What each block does

| Block | Responsibility |
|---|---|
| JetBlue UI | Displays the Airports and Countries screens, validates forms in the browser, and manages loading/error states. |
| Auth0 React SDK | Runs in the browser, starts sign-in, processes the callback, and obtains access tokens for the configured API audience. |
| `referenceApi` | Builds the API URL, adds the bearer token and JSON headers, makes HTTP calls, and parses API responses/errors. |
| CORS (`WebConfig`) | Allows browser requests to `/api/**` from configured UI origins and methods. It is not authentication or authorization. |
| Spring Security | Validates the bearer JWT and authorizes requests by HTTP method and required permission. |
| Generic controller and registry | Routes `/api/v1/{resource}` to a registered resource handler; unknown names are not mapped to database tables. |
| Resource handlers and services | Apply resource-specific DTO validation, business rules, and operations. Airport and Country use separate handlers and services. |
| Spring Data JPA and MySQL | Persist reference data. The browser never connects to MySQL directly. |

### API request and routing flow

The browser calls the API directly. CORS handles browser-origin rules; Spring Security separately validates the access token and the required permission. Once authorized, the registry dispatches only to a registered handler.

```mermaid
flowchart TD
    Browser["Browser UI"]
    Auth0["Auth0 issues API access token"]
    CORS["CORS checks browser origin"]
    JWT["Spring Security validates JWT"]
    Permission["Check read or write permission"]
    Controller["ReferenceDataController"]
    Registry["ReferenceResourceRegistry"]
    Airport["AirportReferenceResource"]
    Country["CountryReferenceResource"]
    AirportService["AirportService"]
    CountryService["CountryService"]
    AirportRepo["AirportRepository"]
    CountryRepo["CountryRepository"]
    Database[("MySQL")]

    Auth0 -->|"Access token"| Browser
    Browser -->|"Direct API request"| CORS
    CORS --> JWT --> Permission --> Controller --> Registry
    Registry -->|"airports"| Airport
    Registry -->|"countries"| Country
    Airport --> AirportService --> AirportRepo
    Country --> CountryService --> CountryRepo
    AirportRepo --> Database
    CountryRepo --> Database
```

An OPTIONS preflight is permitted before the browser sends a cross-origin API request. `GET /api/v1/health` is public and handled separately; unsupported routes and methods are denied. Prometheus access is also permitted without a bearer token, so it must be restricted by network policy.

### Runtime boundaries

This view shows communication boundaries, not a prescribed production hosting layout. In particular, the API calls Auth0 for issuer metadata and signing keys as needed, and production placement/network policy are deployment decisions.

```mermaid
flowchart LR
    subgraph Client["User device"]
        Browser["Browser and JetBlue UI"]
    end

    subgraph Identity["Identity provider"]
        Auth0["Auth0 tenant"]
    end

    subgraph Service["Backend service"]
        API["Spring Boot API"]
    end

    subgraph Data["Data and monitoring"]
        MySQL[("MySQL reference database")]
        Prometheus["Prometheus"]
    end

    Browser <-->|"OIDC login and access token"| Auth0
    Browser -->|"HTTPS API request with bearer token"| API
    API -.->|"Issuer metadata and signing keys"| Auth0
    API <-->|"JDBC"| MySQL
    Prometheus -->|"Scrape metrics endpoint"| API
```

### Reference-data relationship

The database has a one-to-many relationship: each Airport references one Country, while a Country may be referenced by many Airports. The foreign key uses `RESTRICT` on delete, so a referenced Country cannot be deleted.

```mermaid
erDiagram
    COUNTRY ||--o{ AIRPORT : contains
    COUNTRY {
        bigint id PK
        varchar country_code UK
        varchar country_name
    }
    AIRPORT {
        bigint id PK
        varchar airport_code UK
        varchar iata_airport_name
        bigint country_id FK
        decimal latitude
        decimal longitude
    }
```

## 2. Auth0 security blocks

There are two distinct Auth0 interactions:

1. **User authentication and token issuance:** the browser's Auth0 SDK redirects to the configured Auth0 tenant. Auth0 authenticates the user and issues an access token for the API audience.
2. **API token verification:** Spring Security verifies the token's signature, expiry, issuer, and audience. The API obtains issuer metadata and signing keys from Auth0 as needed. The API does not use a client secret or trust the UI's permission display.

The UI asks for these permissions in `src/components/auth/auth-provider.tsx`:

```text
openid profile email read:reference-data write:reference-data
```

The API maps the token's `scope` and Auth0 `permissions` claims to Spring authorities. Authorization is enforced by HTTP method:

| Request | Required API authority |
|---|---|
| `GET /api/v1/**` | `SCOPE_read:reference-data` |
| `POST /api/v1/**` | `SCOPE_write:reference-data` |
| `PUT /api/v1/**` | `SCOPE_write:reference-data` |
| `DELETE /api/v1/**` | `SCOPE_write:reference-data` |
| `GET /api/v1/health` | Public health check |
| `GET /actuator/prometheus` | Permitted without a bearer token; restrict access at the network/infrastructure layer |
| Other requests | Denied |

The UI also checks the token for `write:reference-data` before showing mutation controls. This improves the UI experience only; the API independently enforces write permission, even if a caller bypasses the UI.

```mermaid
flowchart LR
    User["User"]
    SPA["Browser SPA<br/>Auth0 React SDK<br/>no client secret"]
    Auth0["Auth0 tenant<br/>SPA application + API"]
    Token["Signed access token<br/>iss, aud, exp, scope / permissions"]
    Filter["Spring Security JWT resource server<br/>signature + expiry + issuer + audience"]
    Authorities["JWT authority converter<br/>scope or permissions -> SCOPE_*"]
    Rules["HTTP method authorization<br/>GET = read<br/>POST / PUT / DELETE = write"]
    Handler["Resource handler + service"]
    User --> SPA
    SPA -->|"OIDC Authorization Code + PKCE<br/>client ID, redirect URI, audience, scopes"| Auth0
    Auth0 -->|"Access token"| Token
    Token -->|"Authorization: Bearer"| Filter
    Filter -. "JWK signing keys / issuer metadata as needed" .-> Auth0
    Filter --> Authorities --> Rules --> Handler
```

The API is stateless (`SessionCreationPolicy.STATELESS`) and uses bearer-token authorization rather than an application login session. CSRF is disabled for this stateless API. Auth0 roles and API permissions must be assigned to users so the resulting token includes the needed permission; requesting a scope in the UI does not itself grant the user that permission. The Auth0 SPA uses public identifiers only—never place a client secret in the browser or a `NEXT_PUBLIC_` variable.

## 3. Sign-in and API request sequence

Example: a signed-in user opens Airports, searches for `JFK`, and reads the first page.

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Browser as Browser / JetBlue UI
    participant Auth0 as Auth0 tenant
    participant API as Spring Boot API
    participant DB as MySQL

    User->>Browser: Open /reference-data/airports
    Browser-->>User: Render application shell and sign-in/loading state
    Browser->>Auth0: OIDC authorize request (client ID, redirect URI, API audience, scopes)
    Auth0-->>Browser: Authenticate user and return authorization response
    Browser->>Auth0: Auth0 SDK completes code flow and obtains API access token
    Auth0-->>Browser: Access token for configured API audience
    Browser->>API: OPTIONS preflight when required (Origin, requested method/headers)
    API-->>Browser: CORS allows configured origin and requested API method/headers
    Browser->>API: GET /api/v1/airports?search=JFK&page=0&size=10<br/>Authorization: Bearer &lt;access token&gt;
    API->>API: Validate signature, exp, iss, and aud
    API->>API: Map scope/permissions and require read:reference-data
    API->>API: Route airports through registry to AirportReferenceResource
    API->>API: AirportService applies search, normalization, and paging rules
    API->>DB: JPA query for matching reference data
    DB-->>API: Airport records and total count
    API-->>Browser: 200 JSON page response
    Browser-->>User: Render rows and pagination
```

The browser sends the API request **directly to the API**. The Next.js app does not proxy API calls. The browser therefore needs a reachable API base URL, and the API must allow the exact UI origin through CORS.

### Mutation sequence

Create, update, and delete use the same path through CORS, Spring Security, the generic controller, the selected handler, and the service. They require `write:reference-data`.

```text
UI form / confirmation
  -> getAccessTokenSilently()
  -> POST /api/v1/countries          create
     PUT /api/v1/countries/{id}      update
     DELETE /api/v1/countries/{id}   delete
  -> Authorization: Bearer <access token>
  -> API validates JWT and write permission
  -> ReferenceDataController resolves "countries"
  -> CountryReferenceResource -> CountryService -> CountryRepository
  -> MySQL
  -> API returns 201 / 200 / 204, or a structured error
  -> UI displays result and refreshes its query cache
```

Airport mutations use the same route/controller path but delegate to `AirportReferenceResource` and the existing Airport service. The service validates the Country reference and airport-specific uniqueness/business rules.

## 4. Generic reference-resource routing

The backend has one controller with these route shapes:

```text
GET    /api/v1/{resource}
POST   /api/v1/{resource}
GET    /api/v1/{resource}/{id}
PUT    /api/v1/{resource}/{id}
DELETE /api/v1/{resource}/{id}
```

For `/api/v1/countries`, the controller looks up the allowlisted `countries` handler. For `/api/v1/airports`, it looks up the `airports` handler. Each handler retains its resource-specific validation and delegates to its own service. The health endpoint remains a separate literal route.

Adding a backend resource does not automatically add a UI page. A new table needs its database migration and typed persistence/validation/handler code; the UI also needs a corresponding entity entry in `JetBlueUI/src/lib/reference-data/config.ts` to provide its label, fields, endpoint, schema, columns, and filters. No new backend controller is needed.

## 5. Configuration map

Do not put secrets in `NEXT_PUBLIC_` variables. Values below are names and local examples, not production deployment values.

| Application | Setting | Purpose |
|---|---|---|
| UI (`.env.local`) | `NEXT_PUBLIC_AUTH0_DOMAIN` | Auth0 tenant domain used by the browser SDK |
| UI (`.env.local`) | `NEXT_PUBLIC_AUTH0_CLIENT_ID` | Public Auth0 SPA client identifier |
| UI (`.env.local`) | `NEXT_PUBLIC_AUTH0_AUDIENCE` | Auth0 API Identifier; must match the backend audience |
| UI (`.env.local`) | `NEXT_PUBLIC_REFERENCE_API_BASE_URL` | API base URL including `/api/v1`; local example: `http://localhost:8080/api/v1` |
| API runtime | `AUTH0_ISSUER_URI` | Auth0 tenant issuer URL, including trailing slash |
| API runtime | `AUTH0_AUDIENCE` | Same API Identifier configured in the UI |
| API runtime | `APP_CORS_ALLOWED_ORIGINS` | Comma-separated browser origins; local example: `http://localhost:3000` |
| API runtime | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | API-to-MySQL connection configuration; credentials remain server-side |

`APP_CORS_ALLOWED_ORIGINS` is an origin (scheme + host + port), not a page URL; do not include `/reference-data/airports`. For production, configure HTTPS origins and the actual reachable API URL in the deployment environment. The repositories do not establish production hostnames or hosting infrastructure.

## 6. Auth0 dashboard checklist

1. Create/select the Auth0 API. Its Identifier must exactly match UI `NEXT_PUBLIC_AUTH0_AUDIENCE` and backend `AUTH0_AUDIENCE`.
2. Enable RBAC and **Add Permissions in the Access Token**.
3. Define `read:reference-data` and `write:reference-data`.
4. Configure the Auth0 SPA application with the actual UI callback URL(s), logout URL(s), and web origin(s). The UI uses the current page URL as its redirect URI.
5. Assign users roles/permissions in Auth0. Signing in alone does not grant API permissions.
6. Configure the API's `AUTH0_ISSUER_URI` for the same Auth0 tenant and `APP_CORS_ALLOWED_ORIGINS` for the actual UI origin.

Auth0 API CORS settings (if configured) and Spring API CORS settings are distinct from API authorization. CORS controls which browser origins may make/read cross-origin requests; bearer-token validation and permission checks control access to reference data.

## 7. Source locations

### Backend (this project)

- `src/main/java/com/example/airportreference/config/SecurityConfig.java` — JWT resource-server validation and permission rules.
- `src/main/java/com/example/airportreference/config/WebConfig.java` — CORS origins, methods, and headers.
- `src/main/resources/application.yml` — issuer, audience, CORS, database, and server settings.
- `src/main/java/com/example/airportreference/common/reference/ReferenceDataController.java` — generic route mappings.
- `src/main/java/com/example/airportreference/common/reference/ReferenceResourceRegistry.java` — allowlisted handler lookup.
- `src/main/java/com/example/airportreference/airport/AirportReferenceResource.java` — generic Airport adapter.
- `src/main/java/com/example/airportreference/country/CountryReferenceResource.java` — generic Country adapter.

### UI (`C:\Users\Lenovo\OneDrive\Desktop\JetBlueUI`)

- `src/app/layout.tsx` — Auth0 and React Query providers.
- `src/app/page.tsx` — root redirect to Airports.
- `src/app/reference-data/[entity]/page.tsx` — configured dynamic entity page.
- `src/components/auth/auth-provider.tsx` — Auth0 browser SDK setup and requested scopes.
- `src/components/reference-data/reference-data-manager.tsx` — authentication, permission-based controls, list and mutations.
- `src/lib/reference-data/api-adapter.ts` — direct HTTP calls and bearer header.
- `src/lib/reference-data/config.ts` — UI resource definitions.
- `.env.example` — public environment-variable names and local API URL example.

