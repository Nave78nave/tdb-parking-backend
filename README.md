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

## Test

```bash
./mvnw spotless:check verify
```
