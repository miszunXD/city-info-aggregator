# City Info Aggregator

Zestaw mikroserwisów, które po podaniu nazwy miasta zwracają skonsolidowane informacje:
dane o mieście, pogodę z prognozą 24h, atrakcje z Wikipedii oraz kursy lokalnej waluty.
Jedynym publicznym punktem wejścia jest `gateway-service`.

**Stack:** Java 17, Spring Boot 3.5, Spring Cloud OpenFeign, Resilience4j, Caffeine,
Micrometer Tracing (Brave), Springdoc OpenAPI, JUnit 5 + WireMock, Docker Compose.

---

## Architektura

```mermaid
flowchart LR
    K[Klient] -->|GET /api/cities/city| GW[gateway-service :8080]
    GW -->|1. /internal/city| CITY[city-service :8081]
    GW -->|2a. /internal/weather| WEATHER[weather-service :8082]
    GW -->|2b. /internal/info| INFO[info-service :8083]
    CITY --> NOM[(Nominatim)]
    WEATHER --> OM[(Open-Meteo)]
    INFO --> WIKI[(Wikipedia)]
    INFO --> FX[(Frankfurter)]
```

Diagram w PlantUML: [`docs/architecture.puml`](docs/architecture.puml).

| Serwis | Port | Odpowiedzialność | Zewnętrzne API |
|---|---|---|---|
| gateway-service | 8080 | publiczny endpoint, agregacja, circuit breaker, odpowiedzi częściowe | – |
| city-service | 8081 | wyszukanie i normalizacja miasta (nazwa, kraj, współrzędne) | Nominatim |
| weather-service | 8082 | bieżąca pogoda i prognoza 24h | Open-Meteo |
| info-service | 8083 | 2–3 atrakcje w okolicy + kurs lokalnej waluty | Wikipedia GeoSearch, Frankfurter |

**Przepływ żądania:**
1. Gateway woła `city-service` synchronicznie – bez współrzędnych nie ma czego dalej szukać.
2. Następnie **równolegle** woła `weather-service` i `info-service` (`CompletableFuture` na własnym puli wątków).
3. Każde z tych dwóch wywołań jest owinięte circuit breakerem. Gdy któryś serwis zawiedzie,
   gateway zwraca to, co ma, z kodem **206 Partial Content** i `meta.degraded=true`.

---

## Uruchomienie

**Wymagania:** Docker (Docker Desktop musi być uruchomiony). Java i Maven **nie** są potrzebne –
aplikacje budują się w kontenerach.

```bash
git clone https://github.com/miszunXD/city-info-aggregator.git
cd city-info-aggregator
docker compose up --build
```

Pierwsze uruchomienie trwa kilka minut (pobieranie zależności Maven). Gotowe, gdy wszystkie
4 serwisy wypiszą `Started ...Application`.

```bash
curl localhost:8080/api/cities/Krakow
```

Zatrzymanie: `Ctrl+C`, a potem `docker compose down`.

> Publicznym API jest tylko gateway (8080). Porty 8081–8083 są wystawione wyłącznie dla wygody
> oceny i debugowania (health, Swagger serwisów wewnętrznych).

**Klucze API:** żadne nie są potrzebne – wszystkie użyte API są darmowe i bez rejestracji
(świadomy wybór, żeby `docker compose up` działał od razu).

---

## Użyte zewnętrzne API

| API | Do czego | Klucz | Uwagi |
|---|---|---|---|
| [Nominatim (OpenStreetMap)](https://nominatim.org/release-docs/latest/api/Search/) | geokodowanie miasta | brak | wymaga nagłówka `User-Agent`, limit 1 req/s |
| [Open-Meteo](https://open-meteo.com/en/docs) | pogoda bieżąca + prognoza 24h | brak | |
| [Wikipedia GeoSearch](https://www.mediawiki.org/wiki/API:Geosearch) | atrakcje w promieniu 10 km | brak | wymaga nagłówka `User-Agent`, jedno zapytanie (generator) |
| [Frankfurter](https://frankfurter.dev/) | kursy walut (dane EBC) | brak | ~30 walut |

---

## API

### Publiczne (gateway)

`GET /api/cities/{city}?lang=pl&units=metric`

| Parametr | Domyślnie | Walidacja |
|---|---|---|
| `city` | – | 2–100 znaków |
| `lang` | `pl` | `[a-z]{2}` – język nazw i opisów z Wikipedii |
| `units` | `metric` | `metric` lub `imperial` |

| Status | Kiedy |
|---|---|
| 200 | pełny agregat |
| 206 | weather- lub info-service niedostępny – reszta danych + `meta.degraded=true`, `meta.warnings` |
| 400 | niepoprawne parametry |
| 404 | miasto nie istnieje |
| 502 | city-service lub Nominatim niedostępny |

Błędy zwracane są jako [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457)
(`application/problem+json`) z dodatkowymi polami `errorCode` i `timestamp`.

### Wewnętrzne

| Serwis | Endpoint |
|---|---|
| city | `GET /internal/city?query={q}&lang=pl` → `{ name, country, lat, lon }` |
| weather | `GET /internal/weather?lat={lat}&lon={lon}&units=metric` |
| info | `GET /internal/info?lat={lat}&lon={lon}&lang=pl&limit=3&country=PL` |

**Rozszerzenia minimalnych kontraktów z zadania:**
- `city-service`: dodatkowy parametr `lang` – Nominatim zwraca nazwę miasta w wybranym języku.
- `info-service`: dodatkowy parametr `country` (kod z city-service) – potrzebny do ustalenia
  lokalnej waluty bez dodatkowego zapytania.
- gateway, pole `meta`: dodatkowo `degraded` i `warnings` – informacja o odpowiedzi częściowej.

### OpenAPI

| Serwis | Swagger UI | Plik |
|---|---|---|
| gateway | http://localhost:8080/swagger-ui.html | [`docs/openapi/gateway-service.yaml`](docs/openapi/gateway-service.yaml) |
| city | http://localhost:8081/swagger-ui.html | [`docs/openapi/city-service.yaml`](docs/openapi/city-service.yaml) |
| weather | http://localhost:8082/swagger-ui.html | [`docs/openapi/weather-service.yaml`](docs/openapi/weather-service.yaml) |
| info | http://localhost:8083/swagger-ui.html | [`docs/openapi/info-service.yaml`](docs/openapi/info-service.yaml) |

Specyfikacje są generowane automatycznie przez Springdoc (`/v3/api-docs`). Pliki w `docs/openapi`
to eksport z działającego systemu – po zmianie API trzeba je wygenerować ponownie.

---

## Przykładowe zapytania

### 1. Pełny agregat – 200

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

*(prognoza i lista atrakcji skrócone – w rzeczywistości 24 wpisy prognozy i 3 atrakcje)*

### 2. Inny język i jednostki

```bash
curl "localhost:8080/api/cities/Berlin?lang=de&units=imperial"
```

Nazwa miasta i opisy z niemieckiej Wikipedii, temperatura w °F, kursy względem EUR.

### 3. Odpowiedź częściowa – 206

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

### 4. Miasto nie istnieje – 404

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

### 5. Niepoprawne parametry – 400

```bash
curl -i "localhost:8080/api/cities/Krakow?units=kelvin"
```

### 6. Health, readiness, circuit breakery, cache

```bash
curl localhost:8080/actuator/health
curl localhost:8080/actuator/health/readiness
curl localhost:8080/actuator/health/liveness
curl localhost:8080/actuator/circuitbreakers
curl "localhost:8081/actuator/metrics/cache.gets?tag=result:hit"
```

Health i readiness dostępne są na każdym serwisie (porty 8080–8083).

---

## Niezawodność

### Retry z backoffem (city, weather, info)
Resilience4j, wywoływany programowo wokół klientów Feign.
- 3 próby, 500 ms, wykładniczo ×2 (0,5 s → 1 s),
- ponawiane tylko błędy przejściowe: `429`, `500`, `502`, `503`, `504` i błędy sieci,
- `404` i `400` nie są ponawiane – ponowienie nic by nie zmieniło.

### Circuit breaker + fallback (gateway)
Osobne breakery `weather` i `info`: okno 10 wywołań, minimum 5, próg 50% błędów,
stan otwarty 10 s, w półotwartym 2 próbne wywołania. Fallback zwraca pustą sekcję i ustawia
`meta.degraded=true` → **206**. Awaria city-service nie ma fallbacku – bez miasta nie ma
czego agregować (404 / 502).

### Budżet timeoutów
Serwisy: connect 1 s / read 3 s → najgorszy przypadek z retry ≈ 10,5 s.
Gateway: read 12 s – większy niż najgorszy przypadek serwisu, więc gateway nie przerwie
serwisu, który jeszcze ponawia.

### Cache (Caffeine)
Cache'owane są odpowiedzi zewnętrznych API (adnotacja `@Cacheable` na klientach Feign):

| Cache | Serwis | TTL | Dlaczego |
|---|---|---|---|
| `nominatim` | city | 24 h | współrzędne miast się nie zmieniają; ostry limit Nominatim (1 req/s) |
| `open-meteo` | weather | 10 min | pogoda się zmienia, ale Open-Meteo aktualizuje dane co ~15 min |
| `wikipedia`, `frankfurter` | info | 1 h | atrakcje się nie zmieniają, kursy EBC – raz dziennie |

Błędy nie są cache'owane. Gateway celowo nie ma cache'a – zapamiętałby odpowiedź częściową (206)
i serwował ją także po powrocie serwisu.

---

## Obserwowalność

- **Health / readiness / liveness** – Actuator na każdym serwisie.
- **Metryki** – `/actuator/metrics` (m.in. HTTP, Feign, statystyki cache'a).
- **Circuit breakery** – `/actuator/circuitbreakers` w gatewayu, stan breakerów także w health.
- **Tracing** – Micrometer Tracing (Brave). Jedno `traceId` przechodzi przez gateway i wszystkie
  serwisy (propagowane w nagłówkach przez Feign, także do wątków puli w gatewayu), widoczne
  w każdej linii logów:

```
gateway-service-1 | ... [6b27c245...-97aedc16...] Aggregating city: Krakow
city-service-1    | ... [6b27c245...-1f3a...    ] Looking up city: Krakow
```

---

## Testy

```bash
cd weather-service && ./mvnw test
```
(analogicznie w pozostałych modułach; wymaga JDK 17+)

- **Jednostkowe** (JUnit 5 + AssertJ): mapowanie kodów pogody, mappery DTO.
- **Integracyjne** (`@SpringBootTest` + WireMock): każdy serwis ma testy z zestubowanymi
  zewnętrznymi API, m.in.:
    - city: miasto znalezione / nie znalezione (404), nagłówek `User-Agent`,
    - info: brak kursu dla waluty spoza EBC → `fx: null`, atrakcje dalej zwracane,
    - gateway: pełny agregat (200), awaria info-service → **206 + `degraded`**, miasto nie istnieje → 404.

---