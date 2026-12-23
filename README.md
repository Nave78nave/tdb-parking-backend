# TDB Parking Backend

Pilgrim vehicle parking booking service for the Travancore Devaswom Board base camps. The same
spaces are sold online and at the entry gates.

## Stack

Java 17, Spring Boot 3, Spring Data JPA, Flyway, H2.

## Run

```bash
export JAVA_HOME=/path/to/jdk-17
./mvnw spring-boot:run
```

The application listens on port 8080 (`SERVER_PORT` overrides it). Data is kept in `./data/`.

## Two instances on one database

```bash
./mvnw -DskipTests package
SERVER_PORT=8080 java -jar target/*.jar
SERVER_PORT=8081 java -jar target/*.jar   # second terminal, same folder
```

A window is never oversold: each sale is one conditional update in the database, backed by a CHECK
constraint. If the database is too busy the API answers `503` with `Retry-After`.

## Pull requests

1. [Parking booking API](https://github.com/Nave78nave/tdb-parking-backend/pull/1)
2. [No overbooking](https://github.com/Nave78nave/tdb-parking-backend/pull/2)
3. [Safe retries](https://github.com/Nave78nave/tdb-parking-backend/pull/3)
4. [Cancellation and tatkal](https://github.com/Nave78nave/tdb-parking-backend/pull/4)
5. [Receipt numbers](https://github.com/Nave78nave/tdb-parking-backend/pull/5)
6. [QR pass per vehicle](https://github.com/Nave78nave/tdb-parking-backend/pull/6) (beyond the brief)

## Not done yet

- Authentication: anyone can manage grounds, and anyone with a booking ID can read or cancel it.
- Testing on a production database; only H2 has been used.
- Cleanup of stored retry responses, which contain names and phone numbers.
- Gate check-in that scans and accepts a QR pass once.

## Test

```bash
./mvnw spotless:check verify
```

## Layout

Under `src/main/java/in/tdb/parking`:

```
config/      clock and OpenAPI beans
idempotency/ service, repository, model
common/      success envelope, request ID filter, entity base, input normalisers
exception/   error body, error codes, exception handler
ground/      controller, service, repository, model, contract
window/      controller, service, repository, model, contract
booking/     controller, service, repository, model, contract
receipt/     service, repository, model
pass/        controller, service, contract
```

Features depend one way only: `booking` uses `window`, `window` uses `ground`. A test enforces it.

## API

Times are IST. Success is `{payload, message}`; every error is
`{status, code, message, details, requestId, timestamp, path}`.

| Method | Path | Purpose |
|---|---|---|
| POST, GET | `/api/grounds` | Create or list parking grounds |
| GET, PATCH | `/api/grounds/{code}` | Read or update a ground |
| PATCH | `/api/grounds/{code}/status` | Activate or deactivate |
| POST | `/api/grounds/{code}/windows` | Create a window |
| GET | `/api/windows/{id}` | Window with remaining spaces |
| POST | `/api/windows/{id}/bookings` | Book spaces, one per vehicle |
| GET | `/api/bookings/{id}` | Read a booking |
| POST | `/api/bookings/{id}/cancel` | Cancel a booking |
| GET | `/api/windows/{id}/availability` | General and tatkal spaces left |
| POST | `/api/windows/{id}/tatkal-bookings` | Tatkal booking, one vehicle |

Swagger UI: `/swagger-ui.html`. Health: `/actuator/health`.

```bash
curl -X POST localhost:8080/api/grounds -H 'Content-Type: application/json' \
  -d '{"code":"NLK","name":"Nilakkal Ground 1","baseCamp":"Nilakkal","totalSpaces":500,"defaultWindowMinutes":120}'
curl -X POST localhost:8080/api/grounds/NLK/windows -H 'Content-Type: application/json' \
  -d '{"date":"YYYY-MM-DD","startTime":"06:00","capacity":10}'
curl -X POST localhost:8080/api/windows/WINDOW_ID/bookings -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: 6f1c2b2e-6a7e-4c1d-9b5e-0d6c4f2a9a11' \
  -d '{"pilgrimName":"Ravi Kumar","phone":"9847012345","vehicles":["KL 01 AB 1234"]}'
```

### Resending a booking

Every booking needs an `Idempotency-Key` header holding a UUID. Create one per booking attempt, save
it before sending, and reuse it when resending. A resend gets the original status and body, whether
the booking succeeded or was rejected. The same key with different details gets `422`. A `503` or
`500` is not stored, so resend with the same key.

### Receipt numbers

Every booking gets `{GROUND_CODE}/{FINANCIAL_YEAR}/{SEQUENCE}`, for example `NLK/2026-27/000312`.
The sequence is per ground and per April to March year, taken from the booking time in IST. A
rejected booking uses no number, and a cancelled booking keeps its number, so there are no gaps.
Bookings on one ground take turns at the counter.

### QR passes

`GET /api/bookings/{id}/passes` returns one pass per vehicle, numbered after the receipt
(`NLK/2026-27/000312-1`), and `GET /api/bookings/{id}/passes/{number}/qr.png` returns its QR image.
The QR holds the pass number, date, times and vehicle, signed with HMAC-SHA256; no name or phone.
Set the same `QR_SIGNING_KEY` on every instance; without it a temporary key is used.

### Cancellation

The whole booking is cancelled, at any time before the window starts; the spaces become available
again. Cancelling an already cancelled booking returns `200` and changes nothing.

### Tatkal

Off unless a window is created with `"tatkalEnabled": true`. On such a window, spaces cancelled in
the last 24 hours are sold only as tatkal (one vehicle, non-refundable). From 2 hours before the
start, unsold tatkal spaces are open to general booking again. The two periods are
`tatkal.release-window` and `tatkal.fallback-before-start`.

`ONE_ACTIVE_BOOKING=true` allows each phone and vehicle only one active booking at a time. It is
off by default, because the brief does not ask for it.
