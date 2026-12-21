# City Info Aggregator

A set of microservices that, given a city name, return consolidated information:
city details, current weather with a 24h forecast, nearby attractions from Wikipedia
and exchange rates for the local currency. `gateway-service` is the only public entry point.

**Stack:** Java 17, Spring Boot 3.5, Spring Cloud OpenFeign, Resilience4j, Caffeine,
Micrometer Tracing (Brave), Springdoc OpenAPI, JUnit 5 + WireMock, Docker Compose.

---

## Architecture

```mermaid
flowchart LR
    C[Client] -->|GET /api/cities/city| GW[gateway-service :8080]
    GW -->|1. /internal/city| CITY[city-service :8081]
    GW -->|2a. /internal/weather| WEATHER[weather-service :8082]
    GW -->|2b. /internal/info| INFO[info-service :8083]
    CITY --> NOM[(Nominatim)]
    WEATHER --> OM[(Open-Meteo)]
    INFO --> WIKI[(Wikipedia)]
    INFO --> FX[(Frankfurter)]
```

PlantUML diagram: [`docs/architecture.puml`](docs/architecture.puml).

| Service | Port | Responsibility | External API |
|---|---|---|---|
| gateway-service | 8080 | public endpoint, aggregation, circuit breaker, partial responses | – |
| city-service | 8081 | city lookup and normalization (name, country, coordinates) | Nominatim |
| weather-service | 8082 | current weather and 24h forecast | Open-Meteo |
| info-service | 8083 | 2–3 nearby attractions + local currency exchange rates | Wikipedia GeoSearch, Frankfurter |

**Request flow:**
1. The gateway calls `city-service` synchronously – without coordinates there is nothing else to look up.
2. It then calls `weather-service` and `info-service` **in parallel** (`CompletableFuture` on a dedicated thread pool).
3. Each of these two calls is wrapped in a circuit breaker. If either service fails,
   the gateway returns whatever it has with **206 Partial Content** and `meta.degraded=true`.

---

## Running

**Requirements:** Docker (Docker Desktop must be running). Java and Maven are **not** required –
the applications are built inside the containers.

```bash
git clone https://github.com/miszunXD/city-info-aggregator.git
cd city-info-aggregator
docker compose up --build
```

The first start takes a few minutes (Maven downloads dependencies). The system is ready when
all 4 services print `Started ...Application`.

```bash
curl localhost:8080/api/cities/Krakow
```

To stop: `Ctrl+C`, then `docker compose down`.

> Only the gateway (8080) is the public API. Ports 8081–8083 are exposed purely for convenience
> during review and debugging (health checks, Swagger UI of the internal services).

**API keys:** none needed – all external APIs used are free and require no registration
(a deliberate choice so that `docker compose up` works out of the box).

---

## External APIs

| API | Used for | Key | Notes |
|---|---|---|---|
| [Nominatim (OpenStreetMap)](https://nominatim.org/release-docs/latest/api/Search/) | city geocoding | none | requires a `User-Agent` header, 1 req/s limit |
| [Open-Meteo](https://open-meteo.com/en/docs) | current weather + 24h forecast | none | |
| [Wikipedia GeoSearch](https://www.mediawiki.org/wiki/API:Geosearch) | attractions within 10 km | none | requires a `User-Agent` header, single request (generator) |
| [Frankfurter](https://frankfurter.dev/) | exchange rates (ECB data) | none | ~30 currencies |

---

## API

### Public (gateway)

`GET /api/cities/{city}?lang=pl&units=metric`

| Parameter | Default | Validation |
|---|---|---|
| `city` | – | 2–100 characters |
| `lang` | `pl` | `[a-z]{2}` – language of names and Wikipedia descriptions |
| `units` | `metric` | `metric` or `imperial` |

| Status | When |
|---|---|
| 200 | full aggregate |
| 206 | weather- or info-service unavailable – remaining data + `meta.degraded=true`, `meta.warnings` |
| 400 | invalid parameters |
| 404 | city not found |
| 502 | city-service or Nominatim unavailable |

Errors are returned as [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457)
(`application/problem+json`) with additional `errorCode` and `timestamp` fields.

### Internal

| Service | Endpoint |
|---|---|
| city | `GET /internal/city?query={q}&lang=pl` → `{ name, country, lat, lon }` |
| weather | `GET /internal/weather?lat={lat}&lon={lon}&units=metric` |
| info | `GET /internal/info?lat={lat}&lon={lon}&lang=pl&limit=3&country=PL` |

**Extensions to the minimal contracts from the assignment:**
- `city-service`: extra `lang` parameter – Nominatim returns the city name in the requested language.
- `info-service`: extra `country` parameter (country code from city-service) – needed to determine
  the local currency without an additional lookup.
- gateway, `meta` field: additional `degraded` and `warnings` – information about a partial response.

### OpenAPI

| Service | Swagger UI | File |
|---|---|---|
| gateway | http://localhost:8080/swagger-ui.html | [`docs/openapi/gateway-service.yaml`](docs/openapi/gateway-service.yaml) |
| city | http://localhost:8081/swagger-ui.html | [`docs/openapi/city-service.yaml`](docs/openapi/city-service.yaml) |
| weather | http://localhost:8082/swagger-ui.html | [`docs/openapi/weather-service.yaml`](docs/openapi/weather-service.yaml) |
| info | http://localhost:8083/swagger-ui.html | [`docs/openapi/info-service.yaml`](docs/openapi/info-service.yaml) |

The specifications are generated automatically by Springdoc (`/v3/api-docs`). The files in
`docs/openapi` are an export from the running system – regenerate them after any API change.

---

## Example requests

### 1. Full aggregate – 200

```bash
curl localhost:8080/api/cities/Krakow
```

```json
{
  "city": { "name": "Kraków", "country": "PL", "lat": 50.0619474, "lon": 19.9368564 },
  "weather": {
    "temp": 9.4,
    "feelsLike": 7.3,
    "condition": "Overcast",
    "forecastHours": [
      { "t": "2026-12-20T12:00Z", "temp": 9.2 },
      { "t": "2026-12-20T13:00Z", "temp": 9.9 }
    ]
  },
  "info": [
    {
      "title": "Sukiennice w Krakowie",
      "snippet": "Sukiennice – zabytkowy budynek sukiennic znajdujący się w Krakowie na Starym Mieście, pośrodku Rynku Głównego.",
      "url": "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie",
      "imageUrl": "https://upload.wikimedia.org/..."
    }
  ],
  "fx": {
    "localCurrency": "PLN",
    "rates": { "EUR": 0.22531, "USD": 0.24117 },
    "source": "Frankfurter"
  },
  "meta": {
    "requestedAt": "2026-12-20T12:18:07.324Z",
    "sources": ["Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter"],
    "degraded": false,
    "warnings": []
  }
}
```

*(forecast and attraction list shortened – the real response contains 24 forecast entries and 3 attractions)*

### 2. Different language and units

```bash
curl "localhost:8080/api/cities/Berlin?lang=de&units=imperial"
```

City name and descriptions from the German Wikipedia, temperature in °F, exchange rates based on EUR.

### 3. Partial response – 206

```bash
docker compose stop info-service
curl -i localhost:8080/api/cities/Krakow
docker compose start info-service
```

```
HTTP/1.1 206
```
```json
{
  "city": { "name": "Kraków", "country": "PL", "lat": 50.0619474, "lon": 19.9368564 },
  "weather": { "temp": 9.4, "feelsLike": 7.3, "condition": "Overcast", "forecastHours": [ ... ] },
  "info": null,
  "fx": null,
  "meta": {
    "requestedAt": "2026-12-20T12:20:00.000Z",
    "sources": ["Nominatim", "Open-Meteo"],
    "degraded": true,
    "warnings": ["info-service unavailable"]
  }
}
```

### 4. City not found – 404

```bash
curl -i localhost:8080/api/cities/Xyzabc
```

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "City not found",
  "instance": "/api/cities/Xyzabc",
  "errorCode": "CITY_NOT_FOUND",
  "timestamp": "2026-12-20T12:21:00.000Z"
}
```

### 5. Invalid parameters – 400

```bash
curl -i "localhost:8080/api/cities/Krakow?units=kelvin"
```

### 6. Health, readiness, circuit breakers, cache

```bash
curl localhost:8080/actuator/health
curl localhost:8080/actuator/health/readiness
curl localhost:8080/actuator/health/liveness
curl localhost:8080/actuator/circuitbreakers
curl "localhost:8081/actuator/metrics/cache.gets?tag=result:hit"
```

Health and readiness endpoints are available on every service (ports 8080–8083).

---

## Resilience

### Retry with backoff (city, weather, info)
Resilience4j, applied programmatically around the Feign clients.
- 3 attempts, 500 ms, exponential ×2 (0.5 s → 1 s),
- only transient errors are retried: `429`, `500`, `502`, `503`, `504` and network errors,
- `404` and `400` are not retried – retrying would not change the result.

### Circuit breaker + fallback (gateway)
Separate `weather` and `info` breakers: sliding window of 10 calls, minimum 5, 50% failure
threshold, 10 s in open state, 2 trial calls in half-open state. The fallback returns an empty
section and sets `meta.degraded=true` → **206**. A city-service failure has no fallback –
without a city there is nothing to aggregate (404 / 502).

### Timeout budget
Services: connect 1 s / read 3 s → worst case including retries ≈ 10.5 s.
Gateway: read 12 s – longer than the worst case of a service, so the gateway does not cut off
a service that is still retrying.

### Cache (Caffeine)
Responses from external APIs are cached (`@Cacheable` on the Feign clients):

| Cache | Service | TTL | Why |
|---|---|---|---|
| `nominatim` | city | 24 h | city coordinates don't change; strict Nominatim limit (1 req/s) |
| `open-meteo` | weather | 10 min | weather changes, but Open-Meteo updates its data every ~15 min |
| `wikipedia`, `frankfurter` | info | 1 h | attractions don't change, ECB rates are published once a day |

Errors are not cached. The gateway deliberately has no cache – it would store a partial
response (206) and keep serving it after the failed service has recovered.

---

## Observability

- **Health / readiness / liveness** – Actuator on every service.
- **Metrics** – `/actuator/metrics` (HTTP, Feign, cache statistics, among others).
- **Circuit breakers** – `/actuator/circuitbreakers` on the gateway, breaker state also included in health.
- **Tracing** – Micrometer Tracing (Brave). A single `traceId` flows through the gateway and all
  services (propagated in headers by Feign, including to the gateway's worker threads) and is
  visible in every log line:

```
gateway-service-1 | ... [6b27c245...-97aedc16...] Aggregating city: Krakow
city-service-1    | ... [6b27c245...-1f3a...    ] Looking up city: krakow
```

---

## Tests

```bash
cd weather-service && ./mvnw test
```
(same for the other modules; requires JDK 17+)

- **Unit** (JUnit 5 + AssertJ): weather code mapping, DTO mappers.
- **Integration** (`@SpringBootTest` + WireMock): every service has tests with stubbed
  external APIs, including:
  - city: city found / not found (404), `User-Agent` header,
  - info: no rate for a non-ECB currency → `fx: null`, attractions still returned,
  - gateway: full aggregate (200), info-service failure → **206 + `degraded`**, city not found → 404.
