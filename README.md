# BADA Airlines

Aplikacja webowa linii lotniczej (Spring Boot 4.2, Java 21, JPA, Spring Security, Thymeleaf, Bootstrap 5).

## Uruchomienie lokalne (H2)

```bash
./mvnw spring-boot:run
```

Aplikacja startuje pod `http://localhost:8080` na lokalnej bazie H2 (`./data/airlinedb.mv.db`, tryb `MODE=Oracle`).
Aby odtworzyć bazę z `schema.sql` i `data.sql`, usuń katalog `data/`.

## Uruchomienie z Oracle Database (np. przez Tailscale)

1. Jednorazowo wykonaj skrypt `src/main/resources/oracle-init.sql` na docelowej instancji Oracle.
2. Uruchom aplikację z profilem `oracle`:

```bash
ORACLE_HOST=100.x.y.z ORACLE_PORT=1521 ORACLE_SERVICE=FREEPDB1 \
ORACLE_USER=airline ORACLE_PASS=haslo \
./mvnw spring-boot:run -Dspring-boot.run.profiles=oracle
```

## Konta testowe (5 ról z Etapu 1)

| Rola | Login | Hasło |
|---|---|---|
| Dyrektor operacyjny (`ROLE_ADMIN`) | `admin` | `admin` |
| Obsługa klienta (`ROLE_STAFF`) | `staff` (lub `obsluga`) | `staff123` |
| Dział finansowy (`ROLE_FINANCE`) | `finanse` (lub `finance`) | `finanse123` |
| Członek załogi (`ROLE_CREW`) | `crew` / PESEL / nr licencji | `zaloga123` |
| Pasażer (`ROLE_PAX`) | `jan.kowalski@example.com` | `pasazer123` |

## Testy

```bash
./mvnw test
```
